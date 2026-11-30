package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.internal.KardReaderLogFake
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryInstanceId
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeData
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoOperations
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.reader.internal.APDU
import io.github.stuartyboarder.kardworkbench.reader.internal.APDUResponse
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFake
import io.github.stuartyboarder.kardworkbench.util.toPaddedHex
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ItsoOperationsTest {
    @Test
    fun `returns the sector data from the cmd7 shell`() {
        // given
        val firstSector = sectorZero(4)
        val operations =
            itsoOperations(
                SELECT_CMD7 to ReaderManagerFake.success(),
                readCmd7SectorCommand(0) to ReaderManagerFake.success(firstSector),
                readCmd7SectorCommand(1) to ReaderManagerFake.success("AABB"),
                readCmd7SectorCommand(2) to ReaderManagerFake.success("CCDD"),
                readCmd7SectorCommand(3) to ReaderManagerFake.success(DIRECTORY_B_HEX),
            )

        // when
        val result = operations.readShellCmd7()

        // then
        val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
        assertSoftly(success) {
            shellEnvironment.sectorCount shouldBe 4
            directory shouldBe expectedDirectory()
        }
    }

    @Test
    fun `reports a missing cmd7 application`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD7 to ReaderManagerFake.error(StatusWord.FileNotFound),
            )

        // when
        val result = operations.readShellCmd7()

        // then
        result shouldBe ReadItsoShellResult.NoItsoApplication
    }

    @Test
    fun `reports a failed cmd7 application selection`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD7 to ReaderManagerFake.error(StatusWord.SecurityStatusNotSatisfied),
            )

        // when
        val result = operations.readShellCmd7()

        // then
        result shouldBe ReadItsoShellResult.Failure
    }

    @Test
    fun `reports a failed cmd7 sector read`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD7 to ReaderManagerFake.success(),
                readCmd7SectorCommand(0) to ReaderManagerFake.success(sectorZero(4)),
                readCmd7SectorCommand(1) to
                    ReaderManagerFake.error(StatusWord.SecurityStatusNotSatisfied),
            )

        // when
        val result = operations.readShellCmd7()

        // then
        result shouldBe ReadItsoShellResult.Failure
    }

    @Test
    fun `reports a failed cmd7 shell environment parse`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD7 to ReaderManagerFake.success(),
                readCmd7SectorCommand(0) to ReaderManagerFake.success("00"),
            )

        // when
        val result = operations.readShellCmd7()

        // then
        result shouldBe ReadItsoShellResult.Failure
    }

    @Test
    fun `reads the cmd7 directory only from the last sector`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD7 to ReaderManagerFake.success(),
                readCmd7SectorCommand(0) to ReaderManagerFake.success(sectorZero(4)),
                readCmd7SectorCommand(1) to ReaderManagerFake.success("AABB"),
                readCmd7SectorCommand(2) to ReaderManagerFake.success(DIRECTORY_B_HEX),
                readCmd7SectorCommand(3) to ReaderManagerFake.success(DIRECTORY_A_HEX),
            )

        // when
        val result = operations.readShellCmd7()

        // then
        val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
        assertSoftly(success) {
            directory shouldBe expectedDirectory().copy(sequenceNumber = 41)
        }
    }

    @Test
    fun `reports a failed cmd7 directory parse from the last sector`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD7 to ReaderManagerFake.success(),
                readCmd7SectorCommand(0) to ReaderManagerFake.success(sectorZero(4)),
                readCmd7SectorCommand(1) to ReaderManagerFake.success("AABB"),
                readCmd7SectorCommand(2) to ReaderManagerFake.success(DIRECTORY_B_HEX),
                readCmd7SectorCommand(3) to ReaderManagerFake.success("00"),
            )

        // when
        val result = operations.readShellCmd7()

        // then
        result shouldBe ReadItsoShellResult.Failure
    }

    @Test
    fun `logs the parsed itso details from a successful cmd7 read`() {
        // given
        val firstSector = sectorZero(4)
        val log = KardReaderLogFake()
        val operations =
            itsoOperations(
                SELECT_CMD7 to ReaderManagerFake.success(),
                readCmd7SectorCommand(0) to ReaderManagerFake.success(firstSector),
                readCmd7SectorCommand(1) to ReaderManagerFake.success("AABB"),
                readCmd7SectorCommand(2) to ReaderManagerFake.success("CCDD"),
                readCmd7SectorCommand(3) to ReaderManagerFake.success(DIRECTORY_B_HEX),
                log = log,
            )

        // when
        operations.readShellCmd7()

        // then
        log.lines shouldBe expectedLogLines()
    }

    @Test
    fun `does not log itso details when a cmd7 sector read fails`() {
        // given
        val log = KardReaderLogFake()
        val operations =
            itsoOperations(
                SELECT_CMD7 to ReaderManagerFake.success(),
                readCmd7SectorCommand(0) to ReaderManagerFake.success(sectorZero(4)),
                readCmd7SectorCommand(1) to
                    ReaderManagerFake.error(StatusWord.SecurityStatusNotSatisfied),
                log = log,
            )

        // when
        operations.readShellCmd7()

        // then
        log.lines.shouldBeEmpty()
    }

    @Test
    fun `returns the sector data from the cmd2 shell`() {
        // given
        val firstSector = sectorZero(4)
        val operations =
            itsoOperations(
                SELECT_CMD2 to ReaderManagerFake.success(),
                selectCmd2SectorCommand(0) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(firstSector),
                selectCmd2SectorCommand(1) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success("AABB"),
                selectCmd2SectorCommand(2) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(DIRECTORY_A_HEX),
                selectCmd2SectorCommand(3) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(DIRECTORY_B_HEX),
            )

        // when
        val result = operations.readShellCmd2()

        // then
        val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
        assertSoftly(success) {
            shellEnvironment.sectorCount shouldBe 4
            directory shouldBe expectedDirectory()
        }
    }

    @Test
    fun `reads the cmd2 shell when the select response contains an FCI`() {
        // given
        val firstSector = sectorZero(4)
        val operations =
            itsoOperations(
                SELECT_CMD2 to ReaderManagerFake.success("6F0D840BA0000002164954534F2D31"),
                selectCmd2SectorCommand(0) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(firstSector),
                selectCmd2SectorCommand(1) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success("AABB"),
                selectCmd2SectorCommand(2) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(DIRECTORY_A_HEX),
                selectCmd2SectorCommand(3) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(DIRECTORY_B_HEX),
            )

        // when
        val result = operations.readShellCmd2()

        // then
        result.shouldBeTypeOf<ReadItsoShellResult.Success>()
    }

    @Test
    fun `reports a missing cmd2 application`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD2 to ReaderManagerFake.error(StatusWord.FileNotFound),
            )

        // when
        val result = operations.readShellCmd2()

        // then
        result shouldBe ReadItsoShellResult.NoItsoApplication
    }

    @Test
    fun `reports a failed cmd2 application selection`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD2 to ReaderManagerFake.error(StatusWord.SecurityStatusNotSatisfied),
            )

        // when
        val result = operations.readShellCmd2()

        // then
        result shouldBe ReadItsoShellResult.Failure
    }

    @Test
    fun `reports a failed cmd2 sector selection`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD2 to ReaderManagerFake.success(),
                selectCmd2SectorCommand(0) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(sectorZero(4)),
                selectCmd2SectorCommand(1) to
                    ReaderManagerFake.error(StatusWord.SecurityStatusNotSatisfied),
            )

        // when
        val result = operations.readShellCmd2()

        // then
        result shouldBe ReadItsoShellResult.Failure
    }

    @Test
    fun `reports a failed cmd2 sector read`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD2 to ReaderManagerFake.success(),
                selectCmd2SectorCommand(0) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(sectorZero(4)),
                selectCmd2SectorCommand(1) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.error(StatusWord.SecurityStatusNotSatisfied),
            )

        // when
        val result = operations.readShellCmd2()

        // then
        result shouldBe ReadItsoShellResult.Failure
    }

    @Test
    fun `reports a failed cmd2 shell environment parse`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD2 to ReaderManagerFake.success(),
                selectCmd2SectorCommand(0) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success("00"),
            )

        // when
        val result = operations.readShellCmd2()

        // then
        result shouldBe ReadItsoShellResult.Failure
    }

    @Test
    fun `selects the cmd2 directory copy with the higher sequence number`() {
        // given
        val firstSector = sectorZero(4)
        val operations =
            itsoOperations(
                SELECT_CMD2 to ReaderManagerFake.success(),
                selectCmd2SectorCommand(0) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(firstSector),
                selectCmd2SectorCommand(1) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success("AABB"),
                selectCmd2SectorCommand(2) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(DIRECTORY_B_HEX),
                selectCmd2SectorCommand(3) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(DIRECTORY_A_HEX),
            )

        // when
        val result = operations.readShellCmd2()

        // then
        val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
        assertSoftly(success) {
            directory shouldBe expectedDirectory()
        }
    }

    @Test
    fun `treats cmd2 sequence number 00 as latest after FF rollover`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD2 to ReaderManagerFake.success(),
                selectCmd2SectorCommand(0) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(sectorZero(4)),
                selectCmd2SectorCommand(1) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success("AABB"),
                selectCmd2SectorCommand(2) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(DIRECTORY_ROLLOVER_FF_HEX),
                selectCmd2SectorCommand(3) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(DIRECTORY_ROLLOVER_00_HEX),
            )

        // when
        val result = operations.readShellCmd2()

        // then
        val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
        assertSoftly(success) {
            directory shouldBe expectedDirectory().copy(sequenceNumber = 0)
        }
    }

    @Test
    fun `uses the valid cmd2 directory copy when the other copy is malformed`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD2 to ReaderManagerFake.success(),
                selectCmd2SectorCommand(0) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(sectorZero(4)),
                selectCmd2SectorCommand(1) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success("AABB"),
                selectCmd2SectorCommand(2) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success("00"),
                selectCmd2SectorCommand(3) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(DIRECTORY_B_HEX),
            )

        // when
        val result = operations.readShellCmd2()

        // then
        val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
        assertSoftly(success) {
            directory shouldBe expectedDirectory()
        }
    }

    @Test
    fun `reports a failed cmd2 directory parse`() {
        // given
        val operations =
            itsoOperations(
                SELECT_CMD2 to ReaderManagerFake.success(),
                selectCmd2SectorCommand(0) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(sectorZero(4)),
                selectCmd2SectorCommand(1) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success("AABB"),
                selectCmd2SectorCommand(2) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success("00"),
                selectCmd2SectorCommand(3) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success("00"),
            )

        // when
        val result = operations.readShellCmd2()

        // then
        result shouldBe ReadItsoShellResult.Failure
    }

    @Test
    fun `logs the parsed itso details from a successful cmd2 read`() {
        // given
        val firstSector = sectorZero(4)
        val log = KardReaderLogFake()
        val operations =
            itsoOperations(
                SELECT_CMD2 to ReaderManagerFake.success(),
                selectCmd2SectorCommand(0) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(firstSector),
                selectCmd2SectorCommand(1) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success("AABB"),
                selectCmd2SectorCommand(2) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(DIRECTORY_A_HEX),
                selectCmd2SectorCommand(3) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(DIRECTORY_B_HEX),
                log = log,
            )

        // when
        operations.readShellCmd2()

        // then
        log.lines shouldBe expectedLogLines()
    }

    @Test
    fun `does not log itso details when a cmd2 sector read fails`() {
        // given
        val log = KardReaderLogFake()
        val operations =
            itsoOperations(
                SELECT_CMD2 to ReaderManagerFake.success(),
                selectCmd2SectorCommand(0) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.success(sectorZero(4)),
                selectCmd2SectorCommand(1) to ReaderManagerFake.success(),
                READ_BINARY to ReaderManagerFake.error(StatusWord.SecurityStatusNotSatisfied),
                log = log,
            )

        // when
        operations.readShellCmd2()

        // then
        log.lines.shouldBeEmpty()
    }

    @Test
    fun `simulated cmd2 read assembles three ipe payloads`() {
        // given
        val operations = ItsoOperations(CardLog(), ReaderMode.SIMULATED)

        // when
        val result = operations.readShellCmd2()

        // then
        val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
        assertSoftly(success) {
            ipes shouldContainExactly simulatedIpes()
        }
    }

    @Test
    fun `simulated cmd7 read assembles three ipe payloads`() {
        // given
        val operations = ItsoOperations(CardLog(), ReaderMode.SIMULATED)

        // when
        val result = operations.readShellCmd7()

        // then
        val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
        assertSoftly(success) {
            ipes shouldContainExactly simulatedIpes()
        }
    }

    @Test
    fun `exposes the assembled ipe payload from a cmd2 read`() {
        // given
        val responses =
            buildList {
                add(SELECT_CMD2 to ReaderManagerFake.success())
                add(selectCmd2SectorCommand(0) to ReaderManagerFake.success())
                add(READ_BINARY to ReaderManagerFake.success(ipeShellHex()))
                for (sector in 1 until 8) {
                    add(selectCmd2SectorCommand(sector) to ReaderManagerFake.success())
                    add(READ_BINARY to ReaderManagerFake.success(ipeSectorData(sector)))
                }
            }
        val operations = itsoOperations(*responses.toTypedArray())

        // when
        val result = operations.readShellCmd2()

        // then
        val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
        assertSoftly(success) {
            ipes shouldContainExactly listOf(expectedIpe())
        }
    }

    @Test
    fun `exposes the assembled ipe payload from a cmd7 read`() {
        // given
        val responses =
            buildList {
                add(SELECT_CMD7 to ReaderManagerFake.success())
                for (sector in 0 until 8) {
                    add(readCmd7SectorCommand(sector) to ReaderManagerFake.success(ipeSectorData(sector)))
                }
            }
        val operations = itsoOperations(*responses.toTypedArray())

        // when
        val result = operations.readShellCmd7()

        // then
        val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
        assertSoftly(success) {
            ipes shouldContainExactly listOf(expectedIpe())
        }
    }

    companion object {
        private val ITSO_AID =
            ByteString(0xA0.toByte(), 0x00, 0x00, 0x02, 0x16, 0x49, 0x54, 0x53, 0x4F, 0x2D, 0x31)
        private val SELECT_CMD2 = APDU.fromComponents(0x00, 0xA4, 0x04, 0x00, ITSO_AID, 0x00)
        private val READ_BINARY = APDU.fromComponents(0x00, 0xB0, 0x81, 0x00, le = 0x00)
        private val SELECT_CMD7 =
            APDU.fromComponents(0x90, 0x5A, 0x00, 0x00, ByteString(0x16, 0x02, 0xA0.toByte()), 0x00)

        private fun selectCmd2SectorCommand(sector: Int): APDU =
            APDU.fromComponents(
                0x00,
                0xA4,
                0x08,
                0x00,
                ByteString(0xDF.toByte(), 0x10, 0x01, sector.toByte()),
                0x00,
            )

        private fun readCmd7SectorCommand(sector: Int): APDU {
            val sectorNumber = ((sector and 0x0F) xor 0x0F).toByte()
            val data = ByteString(sectorNumber, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00)
            return APDU.fromComponents(0x90, 0xBD, 0x00, 0x00, data, 0x00)
        }

        private fun sectorZero(sectorCount: Int): String =
            FULL_SHELL_ENVIRONMENT.replaceRange(34, 36, sectorCount.toPaddedHex(2))

        private fun ipeShellHex(): String =
            FULL_SHELL_ENVIRONMENT
                .replaceRange(32, 34, "08")
                .replaceRange(34, 36, "08")
                .replaceRange(36, 38, "03")
                .replaceRange(38, 40, "02")

        private fun ipeSectorData(sector: Int): String =
            when (sector) {
                0 -> ipeShellHex()
                1 -> "AABBCCDDEEFF0000"
                6, 7 -> IPE_DIRECTORY_HEX
                else -> "00".repeat(8)
            }

        private fun simulatedIpes() =
            listOf(
                ItsoIpeData.UnparsedIpeData(
                    entryIndex = 0,
                    entry = expectedIpeEntry(),
                    payload =
                        (
                            "404102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F20212223" +
                                "204122232425262728292A2B2C2D2E2F303132333435363738393A3B3C3D3E3F40414243"
                        ).hexToByteString(),
                    reason = ItsoIpeParseFailureReason.UnsupportedTyp,
                ),
                ItsoIpeData.UnparsedIpeData(
                    entryIndex = 1,
                    entry =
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
                    payload =
                        (
                            "404142434445464748494A4B4C4D4E4F505152535455565758595A5B5C5D5E5F60616263" +
                                "604162636465666768696A6B6C6D6E6F707172737475767778797A7B7C7D7E7F80818283"
                        ).hexToByteString(),
                    reason = ItsoIpeParseFailureReason.UnsupportedTyp,
                ),
                ItsoIpeData.UnparsedIpeData(
                    entryIndex = 2,
                    entry =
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
                    payload =
                        "204182838485868788898A8B8C8D8E8F909192939495969798999A9B9C9D9E9FA0A1A2A3"
                            .hexToByteString(),
                    reason = ItsoIpeParseFailureReason.UnsupportedTyp,
                ),
            )

        private fun expectedIpe() =
            ItsoIpeData.UnparsedIpeData(
                entryIndex = 0,
                entry = expectedIpeEntry(),
                payload = "AABBCCDDEEFF0000".hexToByteString(),
                reason = ItsoIpeParseFailureReason.UnsupportedTyp,
            )

        private fun expectedIpeEntry() =
            ItsoDirectoryEntry.Ipe(
                oidExtensionFlag = false,
                oid = 0x123,
                type = 2,
                subType = 5,
                valueGroupPresent = true,
                iinInIpeDataset = false,
                expiryDate =
                    ItsoDate.Valid(
                        date = LocalDate.of(2018, 11, 21),
                        rawBits = 0x1F3A,
                    ),
            )

        private fun shellSectors(
            firstSector: String,
            copyA: String = DIRECTORY_A_HEX,
            copyB: String = DIRECTORY_B_HEX,
        ) = listOf(firstSector, "AABB", copyA, copyB)

        private fun expectedLogLines() =
            listOf(
                "ISRN: 633597000100000014",
                "Shell EXP: 2018-11-21 (1F3A)",
                expectedDirectory().entries.single().toString(),
            )

        private fun expectedDirectory() =
            ItsoDirectoryDataGroup(
                directoryLength = 0,
                directoryBitMap = 0,
                shellBlocked = false,
                directoryFormatRevision = 1,
                entries =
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
                    ),
                sectorChainTable = listOf(2),
                sequenceNumber = 42,
                instanceId = DirectoryInstanceId(5, 3, "01020304"),
                seal = "0011223344556677",
            )

        private const val FULL_SHELL_ENVIRONMENT = "1811633597000100000014020A031F3A2004010100001234"
        private const val IPE_DIRECTORY_HEX =
            "0021048C459F3A00000000008C1122334A29CA2A53010203040011223344556677"
        private const val DIRECTORY_A_HEX = "0001048C459F3A802953010203040011223344556677"
        private const val DIRECTORY_B_HEX = "0001048C459F3A802A53010203040011223344556677"
        private const val DIRECTORY_ROLLOVER_FF_HEX = "0001048C459F3A80FF53010203040011223344556677"
        private const val DIRECTORY_ROLLOVER_00_HEX = "0001048C459F3A800053010203040011223344556677"

        private fun itsoOperations(
            vararg responses: Pair<APDU, APDUResponse>,
            log: CardLog = KardReaderLogFake(),
        ): ItsoOperations {
            val remaining =
                responses
                    .toList()
                    .groupBy(
                        { (apdu, _) -> apdu.toHexString("") },
                        { (_, response) -> response },
                    ).mapValues { it.value.toMutableList() }
            val readerManager =
                object : ReaderManager by ReaderManagerFake() {
                    override fun sendCommand(apdu: APDU): APDUResponse =
                        remaining[apdu.toHexString("")]?.removeFirstOrNull()
                            ?: error("Unexpected command: ${apdu.toHexString("")}")
                }
            return ItsoOperationsAdapter(log, readerManager)
        }
    }
}
