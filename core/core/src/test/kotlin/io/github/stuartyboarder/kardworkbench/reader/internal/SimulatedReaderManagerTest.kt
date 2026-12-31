package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderWithCardResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.internal.parseDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.internal.parseShellEnvironmentDataGroup
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.api.SendRawCommandResult
import io.github.stuartyboarder.kardworkbench.util.toHex
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.datetime.LocalDate
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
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

        response.shouldBeTypeOf<SendCommandResult.Success>()
        response.status shouldBe StatusWord.Success
        response.data shouldBe expectedData
    }

    @Test
    fun `returns shell data for the first cmd2 sector`() {
        // given
        val readerManager = SimulatedReaderManager()

        // when
        readerManager.sendCommand(selectCmd2Path("0100"))
        val response = readerManager.sendCommand(readBinary8100())

        // then
        response.shouldBeTypeOf<SendCommandResult.Success>()
        val shellEnvironment = response.data.parseShellEnvironmentDataGroup().shouldNotBeNull()
        shellEnvironment.sectorSize shouldBe 36
        shellEnvironment.sectorCount shouldBe 14
    }

    @ParameterizedTest(name = "returns cmd7 sector {0}")
    @MethodSource("cmd7Sectors")
    fun `returns data for a cmd7 sector read`(
        sector: Int,
        expectedData: ByteString,
    ) {
        // given
        val readerManager = simulatedReader("ITSO CMD7 Reader")

        // when
        readerManager.sendCommand(selectCmd7())
        val response = readerManager.sendCommand(readCmd7Sector(sector))

        // then
        response.shouldBeTypeOf<SendCommandResult.Success>()
        response.status shouldBe StatusWord.Success
        response.data shouldBe expectedData
    }

    @Test
    fun `returns shell data for the first cmd7 sector`() {
        // given
        val readerManager = simulatedReader("ITSO CMD7 Reader")

        // when
        readerManager.sendCommand(selectCmd7())
        val response = readerManager.sendCommand(readCmd7Sector(0))

        // then
        response.shouldBeTypeOf<SendCommandResult.Success>()
        val shellEnvironment = response.data.parseShellEnvironmentDataGroup().shouldNotBeNull()
        shellEnvironment.sectorSize shouldBe 36
        shellEnvironment.sectorCount shouldBe 14
    }

    @Test
    fun `simulated cmd2 directory contains every supported ipe type`() {
        val readerManager = SimulatedReaderManager()
        readerManager.sendCommand(selectCmd2Path("010C"))
        val response = readerManager.sendCommand(readBinary8100())

        response.shouldBeTypeOf<SendCommandResult.Success>()
        response.data
            .parseDirectoryDataGroup(simulatedShellEnvironment())
            .shouldNotBeNull()
            .entries
            .filterIsInstance<DirectoryEntry.Ipe>() shouldBe EXPECTED_IPE_ENTRIES
    }

    @Test
    fun `simulated cmd7 directory contains every supported ipe type`() {
        val readerManager = simulatedReader("ITSO CMD7 Reader")
        readerManager.sendCommand(selectCmd7())
        val response = readerManager.sendCommand(readCmd7Sector(13))

        response.shouldBeTypeOf<SendCommandResult.Success>()
        response.data
            .parseDirectoryDataGroup(CMD7_SHELL_ENVIRONMENT.parseShellEnvironmentDataGroup().shouldNotBeNull())
            .shouldNotBeNull()
            .entries
            .filterIsInstance<DirectoryEntry.Ipe>() shouldBe EXPECTED_IPE_ENTRIES
    }

    @Test
    fun `returns different data after selecting another cmd2 path`() {
        val readerManager = SimulatedReaderManager()
        readerManager.sendCommand(selectCmd2Path("0100"))
        val firstData = readerManager.sendCommand(readBinary8100())

        readerManager.sendCommand(selectCmd2Path("0101"))
        val secondData = readerManager.sendCommand(readBinary8100())

        firstData shouldNotBe secondData
    }

    @Test
    fun `rejects a cmd2 read before a path is selected`() {
        val response = SimulatedReaderManager().sendCommand(readBinary8100())

        response.shouldBeTypeOf<SendCommandResult.Failure>()
        response.status shouldBe StatusWord.FileNotFound
    }

    @Test
    fun `forgets the selected cmd2 path on reset`() {
        val readerManager = SimulatedReaderManager()
        readerManager.sendCommand(selectCmd2Path("0100"))
        readerManager.reset()

        val response = readerManager.sendCommand(readBinary8100())

        response.shouldBeTypeOf<SendCommandResult.Failure>()
        response.status shouldBe StatusWord.FileNotFound
    }

    @Test
    fun `lists a simulated reader for each card`() {
        val readerManager = SimulatedReaderManager()

        readerManager.getReaderList() shouldBe
            ReaderListResult.Success(
                listOf(
                    "ITSO CMD2 Reader",
                    "ITSO CMD7 Reader",
                    "ITSO CMD12 Reader",
                    "EMV Reader",
                    "ISO 7816 Reader",
                ),
            )
    }

    @Test
    fun `reports the connected reader as holding a card`() {
        val readerManager = SimulatedReaderManager()

        readerManager.connect("EMV Reader")

        readerManager.getReaderWithCard() shouldBe ReaderWithCardResult.Found("EMV Reader")
    }

    @Test
    fun `only answers for the connected card`() {
        val readerManager = simulatedReader("ITSO CMD7 Reader")

        val response = readerManager.sendCommand(selectCmd2Application())

        response.shouldBeTypeOf<SendCommandResult.Failure>()
    }

    @Test
    fun `reports no card for an unknown reader`() {
        val response = SimulatedReaderManager().connect("Missing Reader")

        response shouldBe CardConnectionResult.NoCardPresent("Missing Reader")
    }

    @Test
    fun `returns the simulated atr when connecting`() {
        val readerManager = SimulatedReaderManager()

        readerManager.connect("ITSO CMD2 Reader") shouldBe CardConnectionResult.Connected("3B00")
    }

    @Test
    fun `returns the simulated atr when waiting for a card`() {
        val readerManager = SimulatedReaderManager()

        readerManager.waitForCardInsert("ITSO CMD2 Reader", 1000L) shouldBe CardConnectionResult.Connected("3B00")
    }

    @Test
    fun `returns the simulated atr on reset`() {
        val readerManager = SimulatedReaderManager()

        readerManager.reset() shouldBe CardConnectionResult.Connected("3B00")
    }

    @Test
    fun `returns file not found for an unknown apdu command`() {
        val response = SimulatedReaderManager().sendCommand(APDU.buildReadBinaryCommand(0x0200, 0))

        response.shouldBeTypeOf<SendCommandResult.Failure>()
        response.status shouldBe StatusWord.FileNotFound
        response.data shouldBe ByteString()
    }

    @ParameterizedTest(name = "returns {1} for raw command {0}")
    @MethodSource("rawResponses")
    fun `returns scripted raw apdu responses`(
        commandHex: String,
        expectedHex: String,
    ) {
        val response = simulatedReader("EMV Reader").sendRawCommand(commandHex.hexToByteString())

        response.shouldBeTypeOf<SendRawCommandResult.Success>()
        response.response.toHex() shouldBe expectedHex
    }

    @Test
    fun `returns file not found for an unknown raw apdu command`() {
        val response = SimulatedReaderManager().sendRawCommand("00B0020000".hexToByteString())

        response.shouldBeTypeOf<SendRawCommandResult.Success>()
        response.response.toHex() shouldBe "6A82"
    }

    companion object {
        private fun simulatedReader(name: String) = SimulatedReaderManager().apply { connect(name) }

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
                Arguments.of("0100", CMD2_SHELL_ENVIRONMENT),
                Arguments.of("010C", DIRECTORY_A),
                Arguments.of("010D", DIRECTORY_B),
            )

        @JvmStatic
        fun cmd7Sectors(): Stream<Arguments> =
            Stream.of(
                Arguments.of(0, CMD7_SHELL_ENVIRONMENT),
                Arguments.of(13, CMD7_DIRECTORY),
            )

        private val EXPECTED_IPE_ENTRIES =
            listOf(
                ipeEntry(
                    typ = 2,
                    ptyp = 5,
                    oid = 0x123,
                    valueGroup = true,
                    expiry = ItsoDate.Valid(LocalDate(2031, 12, 31), rawBits = 0x31EE),
                ),
                ipeEntry(
                    typ = 14,
                    ptyp = 1,
                    oid = 0x234,
                    valueGroup = false,
                    expiry = ItsoDate.Valid(LocalDate(2031, 3, 31), rawBits = 0x30DB),
                ),
                ipeEntry(
                    typ = 16,
                    ptyp = 1,
                    oid = 0x345,
                    valueGroup = false,
                    expiry = ItsoDate.Valid(LocalDate(2031, 3, 31), rawBits = 0x30DB),
                ),
                ipeEntry(
                    typ = 22,
                    ptyp = 7,
                    oid = 0x456,
                    valueGroup = true,
                    expiry = ItsoDate.Valid(LocalDate(2027, 12, 31), rawBits = 0x2C39),
                ),
                ipeEntry(
                    typ = 23,
                    ptyp = 8,
                    oid = 0x567,
                    valueGroup = true,
                    expiry = ItsoDate.Valid(LocalDate(2027, 6, 30), rawBits = 0x2B81),
                ),
            )

        private val CMD2_SHELL_ENVIRONMENT =
            "1811633597000100000014020A0331EE240E050600001234".hexToByteString()
        private val CMD7_SHELL_ENVIRONMENT =
            "1811633597000100000014070A0331EE240E060600001234".hexToByteString()
        private const val DIRECTORY_BODY =
            "0001048c45b1ee08d1c130db0d160130db115ac7ac39159ee8ab816dd8a7d9dbd0"
        private val CMD7_DIRECTORY =
            (
                "0021048C45B1EE08D1C130DB0D160130DB115AC7AC39159EE8AB8194F08B2A00" +
                    "6DD8A7D9DBD0" +
                    "2953010203040011223344556677"
            ).hexToByteString()
        private val DIRECTORY_A = "${DIRECTORY_BODY}2953010203040011223344556677".hexToByteString()
        private val DIRECTORY_B = "${DIRECTORY_BODY}2a53010203040011223344556677".hexToByteString()

        private fun ipeEntry(
            typ: Int,
            ptyp: Int,
            oid: Int,
            valueGroup: Boolean,
            expiry: ItsoDate,
        ) = DirectoryEntry.Ipe(
            oidExtensionFlag = false,
            oid = oid,
            typ = typ,
            ptyp = ptyp,
            valueGroupPresent = valueGroup,
            iinInIpeDataset = false,
            expiryDate = expiry,
        )

        private fun simulatedShellEnvironment() =
            CMD2_SHELL_ENVIRONMENT.parseShellEnvironmentDataGroup().shouldNotBeNull()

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
