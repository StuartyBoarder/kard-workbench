package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.internal.KardReaderLogFake
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp14
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23
import io.github.stuartyboarder.kardworkbench.itso.api.Isrn
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoOperations
import io.github.stuartyboarder.kardworkbench.itso.api.ParsedValueGroupExtension
import io.github.stuartyboarder.kardworkbench.itso.api.ParsedValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.itso.api.ShellEnvironmentDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.TransactionType
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketLog
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordDataGroup
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.api.simulatedReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFake
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFake.Companion.success
import io.github.stuartyboarder.kardworkbench.util.toHex
import io.github.stuartyboarder.kardworkbench.util.toPaddedHex
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import io.kotest.matchers.types.shouldNotBeTypeOf
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class ItsoOperationsTest {
    @ParameterizedTest(name = "{0} holds every supported IPE type")
    @ValueSource(strings = ["ITSO CMD2 Reader", "ITSO CMD7 Reader", "ITSO CMD12 Reader"])
    fun `reads every supported ipe type from the simulator`(reader: String) {
        // given
        val operations = ItsoOperations(CardLog(), simulatedReaderManager().apply { connect(reader) })

        // when
        val result = operations.readShell()

        // then
        val ipes = result.shouldBeTypeOf<ReadItsoShellResult.Success>().items.filterIsInstance<IpeData>()
        ipes.map { it::class } shouldContainExactly
            listOf(IpeTyp2::class, IpeTyp14::class, IpeTyp16::class, IpeTyp22::class, IpeTyp23::class)
        val valueGroups =
            ipes.flatMap {
                when (it) {
                    is IpeTyp2 -> it.valueRecordDataGroups.orEmpty()
                    is IpeTyp22 -> it.valueRecordDataGroups.orEmpty()
                    is IpeTyp23 -> it.valueRecordDataGroups.orEmpty()
                    else -> emptyList()
                }
            }
        valueGroups.size shouldBe 6
        val sequenceNumbers =
            valueGroups
                .filterIsInstance<ValueRecordDataGroup.Parsed>()
                .flatMap { it.valueRecords }
                .filterIsInstance<ParsedValueRecord>()
                .map { it.transactionSequenceNumber }
        sequenceNumbers.sorted() shouldBe (1..11).toList()
        val extensions = valueGroups.map { it.shouldBeTypeOf<ValueRecordDataGroup.Parsed>().extension }
        extensions.filterIsInstance<ParsedValueGroupExtension.ComplexCappingReduced>().size shouldBe 2
    }

    @Nested
    inner class Cmd7 {
        @Test
        fun `returns the sector data from the cmd7 shell`() {
            // given
            val operations = ItsoOperations(CardLog(), simulatedReaderManager().apply { connect("ITSO CMD7 Reader") })

            // when
            val result = operations.readShellCmd7()

            // then
            val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
            assertSoftly(success) {
                shellEnvironment.isrn shouldBe Isrn("633597", "0001", "0000001", "4")
                items.size shouldBe 6
            }
        }

        @Test
        fun `reads only the sectors reported by the processor`() {
            // given
            val (operations, reader) =
                itsoOperationsAndReader(
                    SELECT_CMD7 to success(),
                    readCmd7SectorCommand(0) to success(shellEnvironment(4)),
                    readCmd7SectorCommand(3) to success(DIRECTORY_WITHOUT_IPE_DATA),
                    readCmd7SectorCommand(1) to success(ipeBytes(32).toHex()),
                    ipeDataProcessor = fakeProcessor(1),
                )

            // when
            operations.readShellCmd7()

            // then
            reader.sentCommands
                .filter { it.startsWith("90BD") } shouldContainExactly
                listOf(
                    readCmd7SectorCommand(0),
                    readCmd7SectorCommand(3),
                    readCmd7SectorCommand(1),
                ).map { it.toHexString("") }
        }

        @Test
        fun `reads a cmd7 sector split across additional frames`() {
            // given
            val shell = shellEnvironment(4)
            val operations =
                itsoOperations(
                    SELECT_CMD7 to success(),
                    readCmd7SectorCommand(0) to additionalFrame(shell.substring(0, 20)),
                    ADDITIONAL_FRAME to additionalFrame(shell.substring(20, 36)),
                    ADDITIONAL_FRAME to success(shell.substring(36)),
                    readCmd7SectorCommand(3) to success(DIRECTORY_WITHOUT_IPE_DATA),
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
                    SELECT_CMD7 to success(),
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
                    SELECT_CMD7 to success(),
                    readCmd7SectorCommand(0) to success(shellEnvironment(4)),
                    readCmd7SectorCommand(3) to success(DIRECTORY_WITHOUT_IPE_DATA),
                    readCmd7SectorCommand(1) to ReaderManagerFake.error(StatusWord.SecurityStatusNotSatisfied),
                    ipeDataProcessor = fakeProcessor(1),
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
                    SELECT_CMD7 to success(),
                    readCmd7SectorCommand(0) to success("00"),
                )

            // when
            val result = operations.readShellCmd7()

            // then
            result shouldBe ReadItsoShellResult.InvalidShellEnvironment
        }

        @Test
        fun `reports a failed cmd7 directory parse`() {
            // given
            val operations =
                itsoOperations(
                    SELECT_CMD7 to success(),
                    readCmd7SectorCommand(0) to success(shellEnvironment(4)),
                    readCmd7SectorCommand(3) to success("00"),
                )

            // when
            val result = operations.readShellCmd7()

            // then
            result shouldBe ReadItsoShellResult.InvalidDirectory
        }

        @Test
        fun `keeps the other ipes when one sector chain is incomplete`() {
            // given
            val operations = cmd7WithTwoIpes(firstSector = ipeBytes(64).toHex().take(64))

            // when
            val result = operations.readShellCmd7()

            // then
            assertOnlyFirstIpeFailed(result, IpeFailureReason.IncompleteChain)
        }

        @Test
        fun `keeps the other ipes when one sector is empty`() {
            // given
            val operations = cmd7WithTwoIpes(firstSector = "")

            // when
            val result = operations.readShellCmd7()

            // then
            assertOnlyFirstIpeFailed(result, IpeFailureReason.MalformedData)
        }

        private fun cmd7WithTwoIpes(firstSector: String): ItsoOperations =
            itsoOperations(
                SELECT_CMD7 to success(),
                readCmd7SectorCommand(0) to success(SHELL_ENVIRONMENT_TWO_ENTRIES),
                readCmd7SectorCommand(5) to success(DIRECTORY_WITH_TWO_IPES),
                readCmd7SectorCommand(1) to success(firstSector),
                readCmd7SectorCommand(2) to success(ipeBytes(32).toHex()),
            )

        private fun assertOnlyFirstIpeFailed(
            result: ReadItsoShellResult,
            reason: IpeFailureReason,
        ) {
            val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
            success.items.map { it.entryIndex } shouldContainExactly listOf(0, 1)
            success.items[0].shouldBeTypeOf<IpeData.Failure>().reason shouldBe reason
            success.items[1].shouldNotBeTypeOf<IpeData.Failure>()
        }
    }

    @Nested
    inner class Cmd12 {
        @Test
        fun `reads the simulator card with its log`() {
            // given
            val operations = ItsoOperations(CardLog(), simulatedReaderManager().apply { connect("ITSO CMD12 Reader") })

            // when
            val result = operations.readShellCmd12()

            // then
            val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
            assertSoftly(success) {
                shellEnvironment.fvc.toInt(16) shouldBe 12
                items.size shouldBe 6
                ticketRecords().size shouldBe 2
            }
        }

        @Test
        fun `reads the file numbered like each sector and no parameter file`() {
            // given
            val (operations, reader) =
                itsoOperationsAndReader(
                    SELECT_CMD2 to success(cmd12Fci(4)),
                    readCmd12SectorCommand(3) to success(DIRECTORY_WITHOUT_IPE_DATA),
                    readCmd12SectorCommand(1) to success(ipeBytes(32).toHex()),
                    ipeDataProcessor = fakeProcessor(1),
                )

            // when
            val result = operations.readShellCmd12()

            // then
            result.shouldBeTypeOf<ReadItsoShellResult.Success>()
            reader.sentCommands shouldContainExactly
                listOf(SELECT_CMD2, readCmd12SectorCommand(3), readCmd12SectorCommand(1)).map { it.toHexString("") }
        }

        @Test
        fun `ignores an application whose shell has another fvc`() {
            // given
            val operations = ItsoOperations(CardLog(), simulatedReaderManager())

            // when
            val result = operations.readShellCmd12()

            // then
            result shouldBe ReadItsoShellResult.NoItsoApplication
        }

        @Test
        fun `reports a file that needs authentication`() {
            // given
            val status = StatusWord.fromInt(0x91AE)
            val operations =
                itsoOperations(
                    SELECT_CMD2 to success(cmd12Fci(4)),
                    readCmd12SectorCommand(3) to ReaderManagerFake.error(status),
                )

            // when
            val result = operations.readShellCmd12()

            // then
            result shouldBe ReadItsoShellResult.ReadSectorFailed(3, status)
        }
    }

    @Nested
    inner class CyclicLog {
        @Test
        fun `reads the cmd7 log newest first and skips unused slots`() {
            // given
            val operations = ItsoOperations(CardLog(), simulatedReaderManager().apply { connect("ITSO CMD7 Reader") })

            // when
            val result = operations.readShellCmd7().shouldBeTypeOf<ReadItsoShellResult.Success>()

            // then
            result
                .ticketRecords()
                .map { it.shouldBeTypeOf<TransientTicketRecord.Parsed>().transactionType }
                .shouldContainExactly(TransactionType.CheckOut, TransactionType.CheckIn)
        }

        @Test
        fun `reads a cmd2 log record from each sector of the log chain`() {
            // given
            val (operations, reader) =
                itsoOperationsAndReader(
                    SELECT_CMD2 to success(),
                    READ_PARAM_EF to success("C10403028182C2020040C30101C4014BC50101C702DF10"),
                    selectCmd2SectorCommand(0) to success(),
                    READ_BINARY to success(SHELL_ENVIRONMENT_TWO_ENTRIES),
                    selectCmd2SectorCommand(4) to success(),
                    READ_BINARY to success(DIRECTORY_WITH_LOG),
                    selectCmd2SectorCommand(5) to success(),
                    READ_BINARY to success(DIRECTORY_WITH_LOG),
                    selectCmd2SectorCommand(2) to success(),
                    READ_BINARY to success(logRecord("F00001")),
                    selectCmd2SectorCommand(3) to success(),
                    READ_BINARY to success(logRecord("F00002")),
                )

            // when
            val result = operations.readShellCmd2().shouldBeTypeOf<ReadItsoShellResult.Success>()

            // then
            result
                .ticketRecords()
                .map { it.shouldBeTypeOf<TransientTicketRecord.Parsed>().dateTimeStamp.rawBits }
                .shouldContainExactly(0xF00002, 0xF00001)
            reader.sentCommands shouldContain selectCmd2SectorCommand(3).toHexString("")
        }
    }

    @Nested
    inner class Cmd2 {
        @Test
        fun `returns the sector data from the cmd2 shell`() {
            // given
            val operations = ItsoOperations(CardLog(), simulatedReaderManager())

            // when
            val result = operations.readShellCmd2()

            // then
            val success = result.shouldBeTypeOf<ReadItsoShellResult.Success>()
            assertSoftly(success) {
                shellEnvironment.isrn shouldBe Isrn("633597", "0001", "0000001", "4")
                items.size shouldBe 5
            }
        }

        @Test
        fun `does not read a cmd2 data sector outside an ipe chain`() {
            // given
            val (operations, reader) = cmd2WithFakeChain()

            // when
            operations.readShellCmd2()

            // then
            reader.sentCommands shouldNotContain selectCmd2SectorCommand(2).toHexString("")
        }

        @Test
        fun `reads the cmd2 directory sectors before ipe data sectors`() {
            // given
            val (operations, reader) = cmd2WithFakeChain()

            // when
            operations.readShellCmd2()

            // then
            val directorySelect = selectCmd2SectorCommand(4).toHexString("")
            val ipeSelect = selectCmd2SectorCommand(1).toHexString("")
            reader.sentCommands.indexOf(directorySelect) shouldBeLessThan reader.sentCommands.indexOf(ipeSelect)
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
        fun `reports a failed cmd2 sector read`() {
            // given
            val (operations, reader) =
                cmd2WithFakeChain(
                    readSector1Response = ReaderManagerFake.error(StatusWord.SecurityStatusNotSatisfied),
                )

            // when
            val result = operations.readShellCmd2()

            // then
            result shouldBe ReadItsoShellResult.ReadSectorFailed(1, StatusWord.SecurityStatusNotSatisfied)
        }

        @Test
        fun `reports a failed cmd2 shell environment parse`() {
            // given
            val (operations, reader) =
                cmd2WithFakeChain(
                    readShellResponse = success("00"),
                )

            // when
            val result = operations.readShellCmd2()

            // then
            result shouldBe ReadItsoShellResult.InvalidShellEnvironment
        }

        @Test
        fun `reports a failed cmd2 directory parse`() {
            // given
            val (operations, reader) =
                cmd2WithFakeChain(
                    readDirAResponse = success("AABB"),
                    readDirBResponse = success("00"),
                )

            // when
            val result = operations.readShellCmd2()

            // then
            result shouldBe ReadItsoShellResult.InvalidDirectory
        }

        @Test
        fun `does not read sector 0 when FCI contains shell environment`() {
            // given
            val (operations, reader) =
                cmd2WithFakeChain(
                    selectAppResponseData = "C018" + shellEnvironment(6),
                )

            // when
            val result = operations.readShellCmd2()

            // then
            result.shouldBeTypeOf<ReadItsoShellResult.Success>()
            reader.sentCommands shouldNotContain selectCmd2SectorCommand(0).toHexString("")
        }

        @Test
        fun `does not read param EF when FCI contains param EF data`() {
            // given
            val (operations, reader) =
                cmd2WithFakeChain(
                    selectAppResponseData = "E017" + "C10403028182C2020040C30101C4014BC50101C702DF10",
                )

            // when
            val result = operations.readShellCmd2()

            // then
            result.shouldBeTypeOf<ReadItsoShellResult.Success>()
            reader.sentCommands shouldNotContain READ_PARAM_EF.toHexString("")
        }

        private fun cmd2WithFakeChain(
            selectAppResponseData: String = "",
            readShellResponse: SendCommandResult = success(shellEnvironment(6)),
            readDirAResponse: SendCommandResult = success(DIRECTORY_WITHOUT_IPE_DATA),
            readDirBResponse: SendCommandResult = success(DIRECTORY_WITHOUT_IPE_DATA),
            readSector1Response: SendCommandResult = success(ipeBytes(32).toHex()),
        ): Pair<ItsoOperations, ReaderManagerFake> =
            itsoOperationsAndReader(
                SELECT_CMD2 to success(selectAppResponseData),
                READ_PARAM_EF to success("C10403028182C2020040C30101C4014BC50101C702DF10"),
                selectCmd2SectorCommand(0) to success(),
                READ_BINARY to readShellResponse,
                selectCmd2SectorCommand(4) to success(),
                READ_BINARY to readDirAResponse,
                selectCmd2SectorCommand(5) to success(),
                READ_BINARY to readDirBResponse,
                selectCmd2SectorCommand(1) to success(),
                READ_BINARY to readSector1Response,
                ipeDataProcessor = fakeProcessor(1),
            )
    }

    companion object {
        private class IpeDataProcessorFake(
            private val sectorNumbers: List<Int>,
        ) : IpeDataProcessor {
            override fun ipeSectorChains(
                group: DirectoryDataGroup,
                shellEnvironment: ShellEnvironmentDataGroup,
            ): List<IpeSectorChain> = listOf(IpeSectorChain.Valid(0, ipeDirEntry(), sectorNumbers))

            override fun assembleIpeData(
                chains: List<IpeSectorChain>,
                sectors: Map<Int, ByteString>,
            ): List<IpeData> = emptyList()
        }

        private fun fakeProcessor(vararg sectorNumbers: Int) = IpeDataProcessorFake(sectorNumbers.toList())

        private val ITSO_AID =
            ByteString(0xA0.toByte(), 0x00, 0x00, 0x02, 0x16, 0x49, 0x54, 0x53, 0x4F, 0x2D, 0x31)
        private val SELECT_CMD2 = APDU.fromComponents(0x00, 0xA4, 0x04, 0x00, ITSO_AID, 0x00)
        private val READ_PARAM_EF = APDU.fromComponents(0x00, 0xB0, 0x8F, 0x00, le = 0x00)
        private val READ_BINARY = APDU.fromComponents(0x00, 0xB0, 0x81, 0x00, le = 0x00)
        private val SELECT_CMD7 =
            APDU.fromComponents(0x90, 0x5A, 0x00, 0x00, ByteString(0x16, 0x02, 0xA0.toByte()), 0x00)
        private val ADDITIONAL_FRAME = APDU.fromComponents(0x90, 0xAF, 0x00, 0x00, le = 0x00)

        private fun additionalFrame(dataHex: String) =
            SendCommandResult.Success(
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

        private fun readCmd12SectorCommand(sector: Int): APDU {
            val data = ByteString(sector.toByte(), 0x00, 0x00, 0x00, 0x00, 0x00, 0x00)
            return APDU.fromComponents(0x90, 0xBD, 0x00, 0x00, data, 0x00)
        }

        // An FCI template holding the shell in tag C0, with FVC 12.
        private fun cmd12Fci(sectorCount: Int): String =
            "6F1AC018" + shellEnvironment(sectorCount).replaceRange(22, 24, "0C")

        private fun shellEnvironment(sectorCount: Int): String =
            FULL_SHELL_ENVIRONMENT.replaceRange(34, 36, sectorCount.toPaddedHex(2))

        private const val FULL_SHELL_ENVIRONMENT = "1811633597000100000014020A031F3A2004010100001234"
        private const val DIRECTORY_WITHOUT_IPE_DATA =
            "0001" +
                "048C459F3A" +
                "002A53010203040011223344556677"

        // 6 sectors, 2 directory entries, 2 byte sector chain table
        private const val SHELL_ENVIRONMENT_TWO_ENTRIES = "1811633597000100000014020A031F3A2006020200001234"

        // entry n starts at sector n and links to itself, so each chain is one sector long
        private const val DIRECTORY_WITH_TWO_IPES =
            "0001" +
                "048C459F3A" +
                "048C459F3A" +
                "2800" +
                "2A53010203040011223344556677"

        // 6 sectors: an empty IPE entry, then the log in sectors 2 and 3
        private const val DIRECTORY_WITH_LOG =
            "0021" +
                "0000000000" +
                "88F0000200" +
                "0C00" +
                "2A53010203040011223344556677"

        private fun ReadItsoShellResult.Success.ticketRecords() =
            items.last().shouldBeTypeOf<TransientTicketLog>().records

        private fun logRecord(dateTimeStamp: String) =
            "0801" + "0001" + dateTimeStamp + "00" + "11".repeat(16) + "00".repeat(24)

        private fun itsoOperations(
            vararg responses: Pair<APDU, SendCommandResult>,
            log: CardLog = KardReaderLogFake(),
            ipeDataProcessor: IpeDataProcessor = IpeDataProcessorAdapter(),
        ): ItsoOperations = itsoOperationsAndReader(*responses, log = log, ipeDataProcessor = ipeDataProcessor).first

        private fun itsoOperationsAndReader(
            vararg responses: Pair<APDU, SendCommandResult>,
            log: CardLog = KardReaderLogFake(),
            ipeDataProcessor: IpeDataProcessor = IpeDataProcessorAdapter(),
        ): Pair<ItsoOperations, ReaderManagerFake> {
            val remaining =
                responses
                    .toList()
                    .groupBy(
                        { (apdu, _) -> apdu.toHexString("") },
                        { (_, response) -> response },
                    ).mapValues { it.value.toMutableList() }
            val fake = ReaderManagerFake()
            val readerManager =
                object : ReaderManager by fake {
                    override fun sendCommand(apdu: APDU): SendCommandResult {
                        val hex = apdu.toHexString("")
                        fake.sentCommands.add(hex)
                        return remaining[hex]?.removeFirstOrNull()
                            ?: ReaderManagerFake.error(StatusWord.FileNotFound)
                    }
                }
            return ItsoOperationsAdapter(log, readerManager, ipeDataProcessor) to fake
        }
    }
}
