package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.internal.parseItsoDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.internal.parseItsoShellEnvironmentDataGroup
import io.github.stuartyboarder.kardworkbench.util.toHex
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.time.LocalDate
import java.util.stream.Stream

internal class SimulatedReaderManagerTest {
    @ParameterizedTest(name = "selects path {0}")
    @MethodSource("cmd2Sectors")
    fun `returns data for the previously selected cmd2 path`(
        path: String,
        expectedData: ByteString,
    ) {
        val readerManager = SimulatedReaderManager()
        readerManager.sendCommand(selectCmd2Path(path))

        val response = readerManager.sendCommand(readBinary8100())

        response.status shouldBe StatusWord.Success
        response.data shouldBe expectedData
    }

    @Test
    fun `returns shell data only for the first cmd2 sector`() {
        val readerManager = SimulatedReaderManager()
        readerManager.sendCommand(selectCmd2Path("0100"))
        val firstData = readerManager.sendCommand(readBinary8100()).data

        val shellEnvironment = parseItsoShellEnvironmentDataGroup(firstData).shouldNotBeNull()
        shellEnvironment.sectorSize shouldBe 36
        shellEnvironment.sectorCount shouldBe 8

        readerManager.sendCommand(selectCmd2Path("0101"))
        val ordinarySector = readerManager.sendCommand(readBinary8100()).data
        parseItsoShellEnvironmentDataGroup(ordinarySector).shouldBeNull()
        parseItsoDirectoryDataGroup(ordinarySector, shellEnvironment).shouldBeNull()

        readerManager.sendCommand(selectCmd2Path("0106"))
        val copyA = readerManager.sendCommand(readBinary8100()).data
        parseItsoDirectoryDataGroup(copyA, shellEnvironment).shouldNotBeNull().sequenceNumber shouldBe 41

        readerManager.sendCommand(selectCmd2Path("0107"))
        val copyB = readerManager.sendCommand(readBinary8100()).data
        parseItsoDirectoryDataGroup(copyB, shellEnvironment).shouldNotBeNull().sequenceNumber shouldBe 42
    }

    @ParameterizedTest(name = "returns cmd7 sector {0}")
    @MethodSource("cmd7Sectors")
    fun `returns data for a cmd7 sector read`(
        sector: Int,
        expectedData: ByteString,
    ) {
        val readerManager = SimulatedReaderManager()
        readerManager.sendCommand(selectCmd7()).status shouldBe StatusWord.Success

        val response = readerManager.sendCommand(readCmd7Sector(sector))

        response.status shouldBe StatusWord.Success
        response.data shouldBe expectedData
    }

    @Test
    fun `returns shell data only for the first cmd7 sector`() {
        val readerManager = SimulatedReaderManager()
        readerManager.sendCommand(selectCmd7())
        val firstData = readerManager.sendCommand(readCmd7Sector(0)).data

        val shellEnvironment = parseItsoShellEnvironmentDataGroup(firstData).shouldNotBeNull()
        shellEnvironment.sectorSize shouldBe 36
        shellEnvironment.sectorCount shouldBe 8

        val ordinarySector = readerManager.sendCommand(readCmd7Sector(1)).data
        parseItsoShellEnvironmentDataGroup(ordinarySector).shouldBeNull()
        parseItsoDirectoryDataGroup(ordinarySector, shellEnvironment).shouldBeNull()

        val penultimateSector = readerManager.sendCommand(readCmd7Sector(6)).data
        parseItsoShellEnvironmentDataGroup(penultimateSector).shouldBeNull()
        parseItsoDirectoryDataGroup(penultimateSector, shellEnvironment).shouldBeNull()

        val directory = readerManager.sendCommand(readCmd7Sector(7)).data
        parseItsoDirectoryDataGroup(directory, shellEnvironment).shouldNotBeNull().sequenceNumber shouldBe 42
    }

    @Test
    fun `simulated cmd2 directory contains three ipe entries`() {
        val readerManager = SimulatedReaderManager()
        readerManager.sendCommand(selectCmd2Path("0106"))
        val directoryData = readerManager.sendCommand(readBinary8100()).data

        parseItsoDirectoryDataGroup(directoryData, simulatedShellEnvironment())
            .shouldNotBeNull()
            .entries
            .filterIsInstance<ItsoDirectoryEntry.Ipe>() shouldBe EXPECTED_IPE_ENTRIES
    }

    @Test
    fun `simulated cmd7 directory contains three ipe entries`() {
        val readerManager = SimulatedReaderManager()
        readerManager.sendCommand(selectCmd7())
        val directoryData = readerManager.sendCommand(readCmd7Sector(7)).data

        parseItsoDirectoryDataGroup(directoryData, simulatedShellEnvironment())
            .shouldNotBeNull()
            .entries
            .filterIsInstance<ItsoDirectoryEntry.Ipe>() shouldBe EXPECTED_IPE_ENTRIES
    }

    @Test
    fun `returns different data after selecting another cmd2 path`() {
        val readerManager = SimulatedReaderManager()
        readerManager.sendCommand(selectCmd2Path("0100"))
        val firstData = readerManager.sendCommand(readBinary8100()).data

        readerManager.sendCommand(selectCmd2Path("0101"))
        val secondData = readerManager.sendCommand(readBinary8100()).data

        firstData shouldBe sectorData("01")
        secondData shouldBe sectorData("02")
    }

    @Test
    fun `rejects a cmd2 read before a path is selected`() {
        val response = SimulatedReaderManager().sendCommand(readBinary8100())

        response.status shouldBe StatusWord.FileNotFound
    }

    @Test
    fun `forgets the selected cmd2 path on reset`() {
        val readerManager = SimulatedReaderManager()
        readerManager.sendCommand(selectCmd2Path("0100"))
        readerManager.reset()

        val response = readerManager.sendCommand(readBinary8100())

        response.status shouldBe StatusWord.FileNotFound
    }

    @Test
    fun `lists the simulated readers`() {
        val readerManager = SimulatedReaderManager()

        readerManager.getReaderList() shouldBe listOf("Virtual Reader 1", "Virtual Reader 2")
    }

    @Test
    fun `reports the first simulated reader as holding a card`() {
        val readerManager = SimulatedReaderManager()

        readerManager.getReaderWithCard() shouldBe "Virtual Reader 1"
    }

    @Test
    fun `returns the simulated atr when connecting`() {
        val readerManager = SimulatedReaderManager()

        readerManager.connect("Virtual Reader 1") shouldBe CardConnectionResult.Connected("3B00")
    }

    @Test
    fun `returns the simulated atr when waiting for a card`() {
        val readerManager = SimulatedReaderManager()

        readerManager.waitForCardInsert("Virtual Reader 1", 1000L) shouldBe CardConnectionResult.Connected("3B00")
    }

    @Test
    fun `returns the simulated atr on reset`() {
        val readerManager = SimulatedReaderManager()

        readerManager.reset() shouldBe CardConnectionResult.Connected("3B00")
    }

    @ParameterizedTest(name = "returns {1} for {0}")
    @MethodSource("scriptedCommands")
    fun `returns scripted apdu responses`(
        description: String,
        command: APDU,
        expectedStatus: StatusWord,
        expectedData: ByteString,
    ) {
        val response = SimulatedReaderManager().sendCommand(command)

        response.status shouldBe expectedStatus
        response.data shouldBe expectedData
    }

    @Test
    fun `returns file not found for an unknown apdu command`() {
        val response = SimulatedReaderManager().sendCommand(APDU.buildReadBinaryCommand(0x0200, 0))

        response.status shouldBe StatusWord.FileNotFound
        response.data shouldBe ByteString()
    }

    @ParameterizedTest(name = "returns {1} for raw command {0}")
    @MethodSource("rawResponses")
    fun `returns scripted raw apdu responses`(
        commandHex: String,
        expectedHex: String,
    ) {
        val response = SimulatedReaderManager().sendRawCommand(commandHex.hexToByteString())

        response.toHex() shouldBe expectedHex
    }

    @Test
    fun `returns file not found for an unknown raw apdu command`() {
        val response = SimulatedReaderManager().sendRawCommand("00B0020000".hexToByteString())

        response.toHex() shouldBe "6A82"
    }

    companion object {
        @JvmStatic
        fun scriptedCommands(): Stream<Arguments> =
            Stream.of(
                Arguments.of("select 0000", APDU.buildSelectCommand("0000"), StatusWord.Success, ByteString()),
                Arguments.of(
                    "read binary from 0000",
                    APDU.buildReadBinaryCommand(0x0000, 0),
                    StatusWord.Success,
                    "01".repeat(20).hexToByteString(),
                ),
                Arguments.of(
                    "read binary from 0100",
                    APDU.buildReadBinaryCommand(0x0100, 0),
                    StatusWord.Success,
                    "02".repeat(20).hexToByteString(),
                ),
                Arguments.of(
                    "read record 1",
                    APDU.buildReadRecordCommand(1, 0),
                    StatusWord.Success,
                    "01".repeat(5).hexToByteString(),
                ),
                Arguments.of(
                    "read record 2",
                    APDU.buildReadRecordCommand(2, 0),
                    StatusWord.Success,
                    "02".repeat(5).hexToByteString(),
                ),
                Arguments.of(
                    "read record 3",
                    APDU.buildReadRecordCommand(3, 0),
                    StatusWord.RecordNotFound,
                    ByteString(),
                ),
                Arguments.of("select cmd2 application", selectCmd2Application(), StatusWord.Success, ByteString()),
                Arguments.of("select cmd2 path 0100", selectCmd2Path("0100"), StatusWord.Success, ByteString()),
                Arguments.of("select cmd7 application", selectCmd7(), StatusWord.Success, ByteString()),
            )

        @JvmStatic
        fun rawResponses(): Stream<Arguments> =
            Stream.of(
                Arguments.of(
                    "00A404000E325041592E5359532E444446303100",
                    "6F23840E325041592E5359532E4444463031A511BF0C0E610C4F07A00000000310108701019000",
                ),
                Arguments.of(
                    "00A4040007A000000003101000",
                    "6F1E8407A0000000031010A513500B56495341204352454449549F38039F66029000",
                ),
                Arguments.of("80A80000048302278000", "770E82022000940808010100100102019000"),
                Arguments.of("00B2010C00", "701557134111111111111111D291220111438780899F1F9000"),
                Arguments.of(
                    "00B2011400",
                    "701B5F200F43415244484F4C4445522F544553545F24032912315F25032401019000",
                ),
            )

        @JvmStatic
        fun cmd2Sectors(): Stream<Arguments> =
            Stream.of(
                Arguments.of("0100", sectorData("01")),
                Arguments.of("0101", sectorData("02")),
                Arguments.of("0102", sectorData("03")),
                Arguments.of("0103", sectorData("04")),
                Arguments.of("0104", sectorData("05")),
                Arguments.of("0105", sectorData("06")),
                Arguments.of("0106", sectorData("07")),
                Arguments.of("0107", sectorData("08")),
            )

        @JvmStatic
        fun cmd7Sectors(): Stream<Arguments> =
            Stream.of(
                Arguments.of(0, CMD7_SHELL_ENVIRONMENT),
                Arguments.of(1, sectorData("02")),
                Arguments.of(2, sectorData("03")),
                Arguments.of(3, sectorData("04")),
                Arguments.of(4, sectorData("05")),
                Arguments.of(5, sectorData("06")),
                Arguments.of(6, EMPTY_ITSO_SECTOR),
                Arguments.of(7, DIRECTORY_B),
            )

        private val EXPECTED_IPE_ENTRIES =
            listOf(
                ItsoDirectoryEntry.Ipe(
                    oidExtensionFlag = false,
                    oid = 0x123,
                    type = 2,
                    subType = 5,
                    valueGroupPresent = true,
                    iinInIpeDataset = false,
                    expiryDate =
                        ItsoDate.Valid(date = LocalDate.of(2018, 11, 21), rawBits = 0x1F3A),
                ),
                ItsoDirectoryEntry.Ipe(
                    oidExtensionFlag = false,
                    oid = 0x234,
                    type = 3,
                    subType = 7,
                    valueGroupPresent = true,
                    iinInIpeDataset = false,
                    expiryDate =
                        ItsoDate.Valid(date = LocalDate.of(2027, 5, 8), rawBits = 0x2B4C),
                ),
                ItsoDirectoryEntry.Ipe(
                    oidExtensionFlag = false,
                    oid = 0x345,
                    type = 4,
                    subType = 8,
                    valueGroupPresent = true,
                    iinInIpeDataset = false,
                    expiryDate =
                        ItsoDate.Valid(date = LocalDate.of(2039, 4, 24), rawBits = 0x3C5D),
                ),
            )

        private val CMD2_SHELL_ENVIRONMENT =
            "1811633597000100000014020A031F3A2408030500001234".hexToByteString()
        private val CMD7_SHELL_ENVIRONMENT =
            "1811633597000100000014070A031F3A2408030500001234".hexToByteString()
        private val DIRECTORY_A =
            "0001048C459F3A08D067AB4C0D1488BC5D95EE0000002953010203040011223344556677"
                .hexToByteString()
        private val DIRECTORY_B =
            "0001048C459F3A08D067AB4C0D1488BC5D95EE0000002A53010203040011223344556677"
                .hexToByteString()
        private val EMPTY_ITSO_SECTOR = "00".repeat(36).hexToByteString()

        private fun simulatedShellEnvironment() =
            parseItsoShellEnvironmentDataGroup(CMD2_SHELL_ENVIRONMENT).shouldNotBeNull()

        private fun ipeSector(
            startByte: Int,
            lengthBlocks: Int? = null,
        ) = ByteString(
            ByteArray(36) { index ->
                when (index) {
                    0 -> lengthBlocks?.let { (it shl 2).toByte() } ?: startByte.toByte()
                    1 -> 0x41.toByte()
                    else -> (startByte + index).toByte()
                }
            },
        )

        private fun sectorData(byte: String) =
            when (byte) {
                "01" -> CMD2_SHELL_ENVIRONMENT
                "02" -> ipeSector(0x00, lengthBlocks = 16)
                "03" -> ipeSector(0x40, lengthBlocks = 16)
                "04" -> ipeSector(0x80, lengthBlocks = 8)
                "05" -> ipeSector(0x20)
                "06" -> ipeSector(0x60)
                "07" -> DIRECTORY_A
                "08" -> DIRECTORY_B
                else -> error("Unknown CMD2 sector: $byte")
            }

        private fun selectCmd2Application() =
            APDU.fromComponents(
                cla = 0x00,
                ins = 0xA4,
                p1 = 0x04,
                p2 = 0x00,
                data = "A0000002164954534F2D31".hexToByteString(),
                le = 0x00,
            )

        private fun selectCmd2Path(path: String) =
            APDU.fromComponents(
                cla = 0x00,
                ins = 0xA4,
                p1 = 0x08,
                p2 = 0x00,
                data = "DF10$path".hexToByteString(),
                le = 0x00,
            )

        private fun readBinary8100() =
            APDU.fromComponents(
                cla = 0x00,
                ins = 0xB0,
                p1 = 0x81,
                p2 = 0x00,
                le = 0x00,
            )

        private fun selectCmd7() =
            APDU.fromComponents(
                cla = 0x90,
                ins = 0x5A,
                p1 = 0x00,
                p2 = 0x00,
                data = ByteString(0x16, 0x02, 0xA0.toByte()),
                le = 0x00,
            )

        private fun readCmd7Sector(sector: Int) =
            APDU.fromComponents(
                cla = 0x90,
                ins = 0xBD,
                p1 = 0x00,
                p2 = 0x00,
                data =
                    ByteString(
                        ((sector and 0x0F) xor 0x0F).toByte(),
                        0x00,
                        0x00,
                        0x00,
                        0x00,
                        0x00,
                        0x00,
                    ),
                le = 0x00,
            )
    }
}
