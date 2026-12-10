package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.internal.KardReaderLogFake
import io.github.stuartyboarder.kardworkbench.itso.api.Isrn
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoOperations
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.reader.internal.APDU
import io.github.stuartyboarder.kardworkbench.reader.internal.APDUResponse
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFake
import io.github.stuartyboarder.kardworkbench.util.toPaddedHex
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class ItsoOperationsTest {
    @Nested
    inner class Cmd7 {
        @Test
        fun `returns the sector data from the cmd7 shell`() {
            // given
            val operations = ItsoOperations(CardLog()) { ReaderMode.SIMULATED }

            // when
            val result = operations.readShellCmd7()

            // then
            val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
            assertSoftly(success) {
                shellEnvironment.isrn shouldBe Isrn("633597", "0001", "0000001", "4")
                ipes.size shouldBe 3
            }
        }

        @Test
        fun `reads a cmd7 sector split across additional frames`() {
            // given
            val shell = sectorZero(4)
            val operations =
                itsoOperations(
                    SELECT_CMD7 to ReaderManagerFake.success(),
                    readCmd7SectorCommand(0) to additionalFrame(shell.substring(0, 20)),
                    ADDITIONAL_FRAME to additionalFrame(shell.substring(20, 36)),
                    ADDITIONAL_FRAME to ReaderManagerFake.success(shell.substring(36)),
                    readCmd7SectorCommand(1) to ReaderManagerFake.success("AABB"),
                    readCmd7SectorCommand(2) to ReaderManagerFake.success("00"),
                    readCmd7SectorCommand(3) to ReaderManagerFake.success(DIRECTORY_WITHOUT_IPE_DATA),
                )

            // when
            val result = operations.readShellCmd7()

            // then
            result.shouldBeTypeOf<ReadItsoShellResult.Success>().shellEnvironment.sectorCount shouldBe 4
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
            result shouldBe ReadItsoShellResult.NoItsoApplication
        }

        @ParameterizedTest
        @ValueSource(strings = ["91A0", "91F0", "919D", "91AE"])
        fun `reports no cmd7 application for a desfire selection failure`(hexSw: String) {
            // given
            val operations =
                itsoOperations(
                    SELECT_CMD7 to ReaderManagerFake.error(StatusWord.fromInt(hexSw.toInt(16))),
                )

            // when
            val result = operations.readShellCmd7()

            // then
            result shouldBe ReadItsoShellResult.NoItsoApplication
        }

        @ParameterizedTest
        @ValueSource(strings = ["91F0", "919D", "91AE"])
        fun `reports a failed cmd7 sector read for a desfire error`(hexSw: String) {
            // given
            val status = StatusWord.fromInt(hexSw.toInt(16))
            val operations =
                itsoOperations(
                    SELECT_CMD7 to ReaderManagerFake.success(),
                    readCmd7SectorCommand(0) to ReaderManagerFake.error(status),
                )

            // when
            val result = operations.readShellCmd7()

            // then
            result shouldBe ReadItsoShellResult.ReadSectorFailed(0, status)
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
            result shouldBe ReadItsoShellResult.ReadSectorFailed(1, StatusWord.SecurityStatusNotSatisfied)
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
            result shouldBe ReadItsoShellResult.InvalidShellEnvironment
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
            result shouldBe ReadItsoShellResult.InvalidDirectory
        }
    }

    @Nested
    inner class Cmd2 {
        @Test
        fun `returns the sector data from the cmd2 shell`() {
            // given
            val operations = ItsoOperations(CardLog()) { ReaderMode.SIMULATED }

            // when
            val result = operations.readShellCmd2()

            // then
            val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
            assertSoftly(success) {
                shellEnvironment.isrn shouldBe Isrn("633597", "0001", "0000001", "4")
                ipes.size shouldBe 3
            }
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
            result shouldBe ReadItsoShellResult.NoItsoApplication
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
            result shouldBe ReadItsoShellResult.ReadSectorFailed(1, StatusWord.SecurityStatusNotSatisfied)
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
            result shouldBe ReadItsoShellResult.ReadSectorFailed(1, StatusWord.SecurityStatusNotSatisfied)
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
            result shouldBe ReadItsoShellResult.InvalidShellEnvironment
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
            result shouldBe ReadItsoShellResult.InvalidDirectory
        }
    }

    companion object {
        private val ITSO_AID =
            ByteString(0xA0.toByte(), 0x00, 0x00, 0x02, 0x16, 0x49, 0x54, 0x53, 0x4F, 0x2D, 0x31)
        private val SELECT_CMD2 = APDU.fromComponents(0x00, 0xA4, 0x04, 0x00, ITSO_AID, 0x00)
        private val READ_BINARY = APDU.fromComponents(0x00, 0xB0, 0x81, 0x00, le = 0x00)
        private val SELECT_CMD7 =
            APDU.fromComponents(0x90, 0x5A, 0x00, 0x00, ByteString(0x16, 0x02, 0xA0.toByte()), 0x00)
        private val ADDITIONAL_FRAME = APDU.fromComponents(0x90, 0xAF, 0x00, 0x00, le = 0x00)

        private fun additionalFrame(dataHex: String) =
            APDUResponse(
                "91AF",
                StatusWord.fromInt(0x91AF),
                dataHex.hexToByteString(),
            )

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

        private const val FULL_SHELL_ENVIRONMENT = "1811633597000100000014020A031F3A2004010100001234"
        private const val DIRECTORY_B_HEX = "0001048C459F3A802A53010203040011223344556677"
        private const val DIRECTORY_WITHOUT_IPE_DATA = "0001048C459F3A002A53010203040011223344556677"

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
