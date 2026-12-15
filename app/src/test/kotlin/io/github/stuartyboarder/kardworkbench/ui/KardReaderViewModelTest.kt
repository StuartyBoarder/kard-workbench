package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.api.ReaderOperations
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.emv.api.EmvApplicationSummary
import io.github.stuartyboarder.kardworkbench.emv.api.EmvCardSummary
import io.github.stuartyboarder.kardworkbench.emv.api.EmvOperations
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.Iso7816Operations
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadBinaryResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordsResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SelectResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SendApduResult
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoOperations
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.script.api.ScriptOperations
import io.github.stuartyboarder.kardworkbench.ui.storedapdu.ReadStoredApduListResult
import io.github.stuartyboarder.kardworkbench.ui.storedapdu.StoredApdu
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Test
import java.io.File

class KardReaderViewModelTest {
    private val storedApdus =
        listOf(
            StoredApdu(
                name = "SELECT MF",
                cla = "00",
                ins = "A4",
                p1 = "00",
                p2 = "00",
                data = "3F00",
                le = "00",
            ),
        )

    private fun viewModel(
        log: CardLog = CardLog(),
        mode: ReaderMode = ReaderMode.SIMULATED,
        readerOperations: ReaderOperations = ReaderOperations(log) { mode },
        iso7816Operations: Iso7816OperationsFake = Iso7816OperationsFake(),
        emvOperations: EmvOperations = EmvOperations(log) { mode },
        itsoOperations: ItsoOperations = ItsoOperations(log) { mode },
    ): KardReaderViewModel =
        KardReaderViewModel(
            log = log,
            mode = mode,
            readerOperations = readerOperations,
            iso7816Operations = iso7816Operations,
            itsoOperations = itsoOperations,
            emvOperations = emvOperations,
            storedApduResult = ReadStoredApduListResult.Success(storedApdus),
            scriptOperations = ScriptOperations(iso7816Operations, log),
            dispatcher = Dispatchers.Unconfined,
        )

    @Test
    fun `initial state exposes defaults and stored apdu names`() {
        val state = viewModel().uiState.value

        assertSoftly {
            state.apduState.storedApduNames shouldBe listOf("SELECT MF")
            state.readerState.mode shouldBe ReaderMode.SIMULATED
            state.readerState.selectedName shouldBe ""
            state.readerState.readers shouldBe emptyList()
            state.logMessages shouldBe emptyList()
            state.selectFileState.fid shouldBe "0006"
            state.readRecordState.record shouldBe "1"
            state.isBusy shouldBe false
            state.messages shouldBe emptyList()
        }
    }

    @Test
    fun `toggling the theme switches between dark and light`() {
        // given
        val model = viewModel()

        // when
        model.onIntent(KardReaderIntent.ToggleTheme)

        // then
        model.uiState.value.themeMode shouldBe ThemeMode.LIGHT

        // when
        model.onIntent(KardReaderIntent.ToggleTheme)

        // then
        model.uiState.value.themeMode shouldBe ThemeMode.DARK
    }

    @Test
    fun `a domain failure adds a user message`() {
        val operations = Iso7816OperationsFake(selectResult = SelectResult.FileNotFound)
        val model = viewModel(iso7816Operations = operations)

        model.onIntent(KardReaderIntent.SelectFile)

        val message =
            model.uiState.value.messages
                .single()
        assertSoftly(message) {
            id shouldBe MessageId.SELECT_FILE
            severity shouldBe MessageSeverity.WARNING
        }
    }

    @Test
    fun `an unexpected status word adds a warning`() {
        val operations =
            Iso7816OperationsFake(
                sendStatus = SendApduResult.Failure(StatusWord.Unknown(0x1234)),
            )
        val model = viewModel(iso7816Operations = operations)

        model.onIntent(KardReaderIntent.SendApdu)

        val message =
            model.uiState.value.messages
                .single()
        assertSoftly(message) {
            id shouldBe MessageId.SEND_APDU
            severity shouldBe MessageSeverity.ERROR
        }
    }

    @Test
    fun `a missing card adds a warning`() {
        val operations = ReaderOperationsFake()
        val model = viewModel(readerOperations = operations)

        model.onIntent(KardReaderIntent.Connect)

        val message =
            model.uiState.value.messages
                .single()
        assertSoftly(message) {
            id shouldBe MessageId.CONNECT_READER
            severity shouldBe MessageSeverity.WARNING
        }
    }

    @Test
    fun `a missing itso application adds a warning`() {
        val model = viewModel(itsoOperations = ItsoOperationsFake(ReadItsoShellResult.NoItsoApplication))

        model.onIntent(KardReaderIntent.ReadShellCmd2)

        val message =
            model.uiState.value.messages
                .single()
        assertSoftly(message) {
            id shouldBe MessageId.READ_ITSO_SHELL
            severity shouldBe MessageSeverity.WARNING
        }
    }

    @Test
    fun `dismissing a message removes it`() {
        // given
        val operations = Iso7816OperationsFake(selectResult = SelectResult.FileNotFound)
        val model = viewModel(iso7816Operations = operations)
        model.onIntent(KardReaderIntent.SelectFile)

        // when
        model.onIntent(KardReaderIntent.DismissMessage(0))

        // then
        model.uiState.value.messages shouldBe emptyList()
    }

    @Test
    fun `repeated failures from the same operation are kept as separate messages`() {
        val operations =
            Iso7816OperationsFake(
                selectResult = SelectResult.FileNotFound,
                readRecordResult = ReadRecordResult.Failure(StatusWord.RecordNotFound),
            )
        val model = viewModel(iso7816Operations = operations)

        model.onIntent(KardReaderIntent.SelectFile)
        model.onIntent(KardReaderIntent.ReadRecord)
        model.onIntent(KardReaderIntent.SelectFile)

        model.uiState.value.messages
            .map { it.id } shouldBe
            listOf(MessageId.SELECT_FILE, MessageId.READ_RECORD, MessageId.SELECT_FILE)
    }

    @Test
    fun `about intents show and hide the attribution dialog`() {
        val model = viewModel()

        val beforeOpen = model.uiState.value.isAboutVisible
        model.onIntent(KardReaderIntent.OpenAbout)
        val afterOpen = model.uiState.value.isAboutVisible
        model.onIntent(KardReaderIntent.DismissAbout)
        val afterDismiss = model.uiState.value.isAboutVisible

        assertSoftly {
            beforeOpen shouldBe false
            afterOpen shouldBe true
            afterDismiss shouldBe false
        }
    }

    @Test
    fun `apdu field intents update state`() {
        val model = viewModel()

        model.onIntent(KardReaderIntent.SetApduField(ApduField.CLA, "00"))
        model.onIntent(KardReaderIntent.SetApduField(ApduField.INS, "A4"))
        model.onIntent(KardReaderIntent.SetApduField(ApduField.P1, "00"))
        model.onIntent(KardReaderIntent.SetApduField(ApduField.P2, "00"))
        model.onIntent(KardReaderIntent.SetApduField(ApduField.DATA, "3F00"))
        model.onIntent(KardReaderIntent.SetApduField(ApduField.LE, "00"))

        val state = model.uiState.value.apduState

        assertSoftly {
            state.cla shouldBe "00"
            state.ins shouldBe "A4"
            state.p1 shouldBe "00"
            state.p2 shouldBe "00"
            state.data shouldBe "3F00"
            state.le shouldBe "00"
        }
    }

    @Test
    fun `quick field intents update state`() {
        val model = viewModel()

        model.onIntent(KardReaderIntent.SetQuickField(QuickFieldId.SELECT_FID, "2F00"))
        model.onIntent(KardReaderIntent.SetQuickField(QuickFieldId.BINARY_P1P2, "0102"))
        model.onIntent(KardReaderIntent.SetQuickField(QuickFieldId.BINARY_LE, "04"))
        model.onIntent(KardReaderIntent.SetQuickField(QuickFieldId.RECORD_NUM, "2"))
        model.onIntent(KardReaderIntent.SetQuickField(QuickFieldId.RECORD_SFI, "1"))
        model.onIntent(KardReaderIntent.SetQuickField(QuickFieldId.BINARY_FILE_ID, "2F01"))
        model.onIntent(KardReaderIntent.SetQuickField(QuickFieldId.READ_FILE_FID, "2F02"))
        model.onIntent(KardReaderIntent.SetQuickField(QuickFieldId.READ_FILE_SFI, "3"))

        val state = model.uiState.value

        assertSoftly {
            state.selectFileState.fid shouldBe "2F00"
            state.readBinaryState.p1p2 shouldBe "0102"
            state.readBinaryState.le shouldBe "04"
            state.readRecordState.record shouldBe "2"
            state.readRecordState.sfi shouldBe "1"
            state.readFileState.binaryFileId shouldBe "2F01"
            state.readFileState.fileId shouldBe "2F02"
            state.readFileState.sfi shouldBe "3"
        }
    }

    @Test
    fun `apply stored apdu intent fills the command fields`() {
        val model = viewModel()

        model.onIntent(KardReaderIntent.ApplyStoredApdu("SELECT MF"))

        val state = model.uiState.value.apduState

        assertSoftly {
            state.selectedStoredApdu shouldBe "SELECT MF"
            state.cla shouldBe "00"
            state.ins shouldBe "A4"
            state.p1 shouldBe "00"
            state.p2 shouldBe "00"
            state.data shouldBe "3F00"
            state.le shouldBe "00"
        }
    }

    @Test
    fun `applying a stored apdu preserves the stored apdu list`() {
        val model = viewModel()

        model.onIntent(KardReaderIntent.ApplyStoredApdu("SELECT MF"))

        model.uiState.value.apduState.storedApduNames shouldBe listOf("SELECT MF")
    }

    @Test
    fun `select reader intent changes the selected reader`() {
        val model = viewModel()

        model.onIntent(KardReaderIntent.SelectReader("Reader B"))

        model.uiState.value.readerState.selectedName shouldBe "Reader B"
    }

    @Test
    fun `refresh readers intent loads readers from the model`() {
        val model = viewModel()

        model.onIntent(KardReaderIntent.RefreshReaders)

        val reader = model.uiState.value.readerState
        assertSoftly {
            reader.readers shouldBe listOf("Virtual Reader 1", "Virtual Reader 2")
            reader.selectedName shouldBe "Virtual Reader 1"
        }
    }

    @Test
    fun `initial state reflects the requested reader mode`() {
        val model = viewModel(mode = ReaderMode.REAL)

        model.uiState.value.readerState.mode shouldBe ReaderMode.REAL
    }

    @Test
    fun `set reader mode intent updates the reader mode`() {
        val model = viewModel()

        model.onIntent(KardReaderIntent.SetReaderMode(ReaderMode.REAL))

        model.uiState.value.readerState.mode shouldBe ReaderMode.REAL
    }

    @Test
    fun `set reader mode refreshes the reader list`() {
        val operations = ReaderOperationsFake(readers = listOf("Physical Reader"))
        val model = viewModel(readerOperations = operations)

        model.onIntent(KardReaderIntent.SetReaderMode(ReaderMode.REAL))

        assertSoftly {
            model.uiState.value.readerState.readers shouldBe listOf("Physical Reader")
            model.uiState.value.readerState.selectedName shouldBe "Physical Reader"
            operations.readerListReads shouldBe 1
        }
    }

    @Test
    fun `set reader mode clears stale reader selection when no readers are available`() {
        val operations = ReaderOperationsFake(readers = emptyList())
        val model = viewModel(readerOperations = operations)
        model.onIntent(KardReaderIntent.SelectReader("Virtual Reader 1"))

        model.onIntent(KardReaderIntent.SetReaderMode(ReaderMode.REAL))

        assertSoftly {
            model.uiState.value.readerState.readers shouldBe emptyList()
            model.uiState.value.readerState.selectedName shouldBe ""
        }
    }

    @Test
    fun `set reader mode keeps the session state`() {
        val log = CardLog()
        val model = viewModel(log = log)
        val script = scriptFile()
        try {
            model.onIntent(KardReaderIntent.SetApduField(ApduField.CLA, "00"))
            model.onIntent(KardReaderIntent.SetQuickField(QuickFieldId.SELECT_FID, "2F00"))
            model.onIntent(KardReaderIntent.SetLogSetting(LogItem.ATR, false))
            model.onIntent(KardReaderIntent.LoadScript(script.absolutePath))
            log.log { line("kept") }

            model.onIntent(KardReaderIntent.SetReaderMode(ReaderMode.REAL))

            assertSoftly(model.uiState.value) {
                apduState.cla shouldBe "00"
                selectFileState.fid shouldBe "2F00"
                logSettings[LogItem.ATR] shouldBe false
                logMessages shouldBe listOf("kept", "")
                scriptState.file shouldBe script.absolutePath
            }
        } finally {
            script.delete()
        }
    }

    @Test
    fun `model log output is reflected in the view state`() {
        val log = CardLog()
        val model = viewModel(log = log)

        log.log { line("model says hello") }

        model.uiState.value.logMessages shouldBe listOf("model says hello", "")
    }

    @Test
    fun `send apdu intent sends the apdu built from the current state`() {
        val operations = Iso7816OperationsFake()
        val model = viewModel(iso7816Operations = operations)
        listOf(
            ApduField.CLA to "00",
            ApduField.INS to "A4",
            ApduField.P1 to "00",
            ApduField.P2 to "00",
            ApduField.DATA to "3F00",
            ApduField.LE to "00",
        ).forEach { (field, value) -> model.onIntent(KardReaderIntent.SetApduField(field, value)) }

        model.onIntent(KardReaderIntent.SendApdu)

        assertSoftly {
            operations.sentApdus.single() shouldBe
                SentApdu(
                    cla = "00",
                    ins = "A4",
                    p1 = "00",
                    p2 = "00",
                    data = "3F00",
                    le = "00",
                )
            model.uiState.value.isBusy shouldBe false
        }
    }

    @Test
    fun `running the script before loading one is ignored`() {
        val operations = Iso7816OperationsFake()
        val model = viewModel(iso7816Operations = operations)

        model.onIntent(KardReaderIntent.RunScript)

        assertSoftly(model.uiState.value) {
            messages shouldBe emptyList()
            scriptState.file shouldBe ""
            scriptState.line shouldBe ""
            isBusy shouldBe false
        }
        operations.sentApdus shouldBe emptyList()
    }

    @Test
    fun `stepping the script before loading one is ignored`() {
        val operations = Iso7816OperationsFake()
        val model = viewModel(iso7816Operations = operations)

        model.onIntent(KardReaderIntent.StepScript)

        assertSoftly(model.uiState.value) {
            messages shouldBe emptyList()
            scriptState.file shouldBe ""
            scriptState.line shouldBe ""
            isBusy shouldBe false
        }
        operations.sentApdus shouldBe emptyList()
    }

    @Test
    fun `load script intent records the path and current line`() {
        val file = scriptFile()
        val model = viewModel()
        try {
            model.onIntent(KardReaderIntent.LoadScript(file.absolutePath))

            val state = model.uiState.value
            assertSoftly {
                state.scriptState.file shouldBe file.absolutePath
                state.scriptState.line shouldBe "1: 00 A4 00 00 xx 3F00 00"
                state.isBusy shouldBe false
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun `an invalid script adds an error and logs the parse detail`() {
        val file = File.createTempFile("kardreader-test", ".json").apply { writeText("{ not json") }
        val model = viewModel()
        try {
            model.onIntent(KardReaderIntent.LoadScript(file.absolutePath))

            val state = model.uiState.value
            val message = state.messages.single()
            assertSoftly {
                message.id shouldBe MessageId.LOAD_SCRIPT
                message.severity shouldBe MessageSeverity.ERROR
                message.message shouldContain "Failed to load script file "
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun `log setting intent updates state and the log`() {
        val log = CardLog()
        val model = viewModel(log = log)

        model.onIntent(KardReaderIntent.SetLogSetting(LogItem.ATR, false))

        log.logIfNoBlank(LogItem.ATR) { line("hidden") }

        val state = model.uiState.value
        assertSoftly {
            state.logSettings[LogItem.ATR] shouldBe false
            state.logMessages shouldBe emptyList()
        }
    }

    @Test
    fun `clear log intent clears the messages through the reducer`() {
        val log = CardLog()
        val model = viewModel(log = log)
        log.log { line("first") }

        model.onIntent(KardReaderIntent.ClearLog)

        model.uiState.value.logMessages shouldBe emptyList()
    }

    @Test
    fun `select file intent resets the record number through the reducer`() {
        val model = viewModel()
        model.onIntent(KardReaderIntent.SetQuickField(QuickFieldId.RECORD_NUM, "8"))

        model.onIntent(KardReaderIntent.SelectFile)

        model.uiState.value.readRecordState.record shouldBe "1"
    }

    @Test
    fun `read record intent increments the record number through the reducer`() {
        val model = viewModel()
        model.onIntent(KardReaderIntent.SetQuickField(QuickFieldId.RECORD_NUM, "2"))

        model.onIntent(KardReaderIntent.ReadRecord)

        model.uiState.value.readRecordState.record shouldBe "3"
    }

    @Test
    fun `step script intent updates the script line through the reducer`() {
        val file = scriptFile()
        val model = viewModel()
        try {
            model.onIntent(KardReaderIntent.LoadScript(file.absolutePath))
            model.onIntent(KardReaderIntent.StepScript)

            model.uiState.value.scriptState.line shouldBe "2: 00 B0 00 00 00"
        } finally {
            file.delete()
        }
    }

    @Test
    fun `running a script that fails adds an error and stops at the failed step`() {
        val file = scriptFile()
        val operations =
            Iso7816OperationsFake(
                sendStatus = SendApduResult.Failure(StatusWord.SecurityStatusNotSatisfied),
            )
        val model = viewModel(iso7816Operations = operations)
        try {
            model.onIntent(KardReaderIntent.LoadScript(file.absolutePath))

            // when
            model.onIntent(KardReaderIntent.RunScript)

            // then
            val state = model.uiState.value
            val message = state.messages.single { it.id == MessageId.RUN_SCRIPT }
            assertSoftly {
                message.severity shouldBe MessageSeverity.ERROR
                message.message shouldContain "00 A4 00 00 xx 3F00 00"
                operations.sentApdus.size shouldBe 1
                state.scriptState.line shouldBe "1: 00 A4 00 00 xx 3F00 00"
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun `read cmd2 stores the core ITSO result`() {
        val read = successfulItsoRead()
        val model = viewModel(itsoOperations = ItsoOperationsFake(read))

        model.onIntent(KardReaderIntent.ReadShellCmd2)

        model.uiState.value.itsoShellResult shouldBe read
    }

    @Test
    fun `read cmd7 stores the core ITSO result`() {
        val read = successfulItsoRead()
        val model = viewModel(itsoOperations = ItsoOperationsFake(read))

        model.onIntent(KardReaderIntent.ReadShellCmd7)

        model.uiState.value.itsoShellResult shouldBe read
    }

    @Test
    fun `simulated itso read exposes three ipe entries in ui state`() {
        val log = CardLog()
        val model = viewModel(log = log, itsoOperations = ItsoOperations(log) { ReaderMode.SIMULATED })

        model.onIntent(KardReaderIntent.ReadShellCmd2)

        model.uiState.value.itsoShellResult
            ?.directory
            ?.entries
            ?.filterIsInstance<DirectoryEntry.Ipe>() shouldBe
            listOf(
                ipe(
                    0x123,
                    2,
                    5,
                    ItsoDate.Valid(date = LocalDate(2018, 11, 21), rawBits = 0x1F3A),
                ),
                ipe(
                    0x234,
                    3,
                    7,
                    ItsoDate.Valid(date = LocalDate(2027, 5, 8), rawBits = 0x2B4C),
                ),
                ipe(
                    0x345,
                    4,
                    8,
                    ItsoDate.Valid(date = LocalDate(2039, 4, 24), rawBits = 0x3C5D),
                ),
            )
    }

    @Test
    fun `unsuccessful itso read clears the stored result`() {
        val operations = ItsoOperationsFake(successfulItsoRead())
        val model = viewModel(itsoOperations = operations)
        model.onIntent(KardReaderIntent.ReadShellCmd2)
        operations.result = ReadItsoShellResult.NoItsoApplication

        model.onIntent(KardReaderIntent.ReadShellCmd7)

        model.uiState.value.itsoShellResult shouldBe null
    }

    @Test
    fun `clears the stored result before another itso read`() {
        val seenAtReadTime = mutableListOf<ReadItsoShellResult.Success?>()
        lateinit var model: KardReaderViewModel
        val operations =
            ItsoOperationsFake(successfulItsoRead()) {
                seenAtReadTime += model.uiState.value.itsoShellResult
            }
        model = viewModel(itsoOperations = operations)

        model.onIntent(KardReaderIntent.ReadShellCmd2)
        model.onIntent(KardReaderIntent.ReadShellCmd7)

        seenAtReadTime shouldBe listOf(null, null)
    }

    @Test
    fun `read emv card stores the card summary`() {
        val result =
            ReadEmvCardResult.Success(
                EmvCardSummary(
                    maskedPan = "411111******1111",
                    type = "VISA",
                    expiryDate = LocalDate(2029, 12, 31),
                    applications = listOf(EmvApplicationSummary("VISA DEBIT", "A0000000031010")),
                    readTimeMs = 12,
                ),
            )
        val model = viewModel(emvOperations = EmvOperationsFake(result))

        model.onIntent(KardReaderIntent.ReadEmvCard)

        model.uiState.value.emvCardResult shouldBe result
    }

    private fun scriptFile() =
        File.createTempFile("kardreader-test", ".json").apply {
            writeText(
                """
                [
                  {"type":"apdu","cla":"00","ins":"A4","p1":"00","p2":"00","data":"3F00","le":"00"},
                  {"type":"apdu","cla":"00","ins":"B0","p1":"00","p2":"00","le":"00"}
                ]
                """.trimIndent(),
            )
        }

    private data class SentApdu(
        val cla: String,
        val ins: String,
        val p1: String,
        val p2: String,
        val data: String?,
        val le: String?,
    )

    private class Iso7816OperationsFake(
        private val selectResult: SelectResult = SelectResult.Success,
        private val sendStatus: SendApduResult = SendApduResult.Success(StatusWord.Success, ""),
        private val readBinaryResult: ReadBinaryResult = ReadBinaryResult.Success(""),
        private val readRecordResult: ReadRecordResult = ReadRecordResult.Success(""),
        private val readRecordsResult: ReadRecordsResult = ReadRecordsResult.Success(emptyList()),
    ) : Iso7816Operations {
        val sentApdus = mutableListOf<SentApdu>()

        override fun sendApdu(
            cla: String,
            ins: String,
            p1: String,
            p2: String,
            data: String?,
            le: String?,
        ): SendApduResult {
            sentApdus += SentApdu(cla, ins, p1, p2, data, le)
            return sendStatus
        }

        override fun selectFile(fid: String): SelectResult = selectResult

        override fun readBinary(
            offset: Int,
            length: Int,
        ): ReadBinaryResult = readBinaryResult

        override fun readBinaryFile(fid: String): ReadBinaryResult = readBinaryResult

        override fun readRecord(
            record: Int,
            sfi: Int,
        ): ReadRecordResult = readRecordResult

        override fun readAllRecords(fid: String): ReadRecordsResult = readRecordsResult

        override fun readAllRecords(sfi: Int): ReadRecordsResult = readRecordsResult
    }

    private class ReaderOperationsFake(
        private val readers: List<String> = listOf("Physical Reader"),
    ) : ReaderOperations {
        var readerListReads = 0

        override val readerList: List<String>
            get() {
                readerListReads++
                return readers
            }

        override val readerWithCard: String? = null

        override fun waitForCardInsert(
            reader: String,
            timeout: Long,
        ): CardConnectionResult = CardConnectionResult.NoCardPresent(reader)
    }

    private class EmvOperationsFake(
        private val result: ReadEmvCardResult,
    ) : EmvOperations {
        override fun readCard(): ReadEmvCardResult = result
    }

    private class ItsoOperationsFake(
        var result: ReadItsoShellResult = ReadItsoShellResult.InvalidShellEnvironment,
        private val onRead: () -> Unit = {},
    ) : ItsoOperations {
        override fun readShellCmd2(): ReadItsoShellResult = result.also { onRead() }

        override fun readShellCmd7(): ReadItsoShellResult = result.also { onRead() }
    }
}
