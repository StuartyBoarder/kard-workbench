package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogSink
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.api.ReaderOperations
import io.github.stuartyboarder.kardworkbench.emv.api.EmvOperations
import io.github.stuartyboarder.kardworkbench.iso7816.api.Iso7816Operations
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SelectResult
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoOperations
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.script.api.ScriptOperations
import io.github.stuartyboarder.kardworkbench.ui.storedapdu.ReadStoredApduListResult
import io.github.stuartyboarder.kardworkbench.ui.storedapdu.StoredApdu
import io.github.stuartyboarder.kardworkbench.ui.storedapdu.readStoredApduList
import io.github.stuartyboarder.kardworkbench.ui.storedapdu.resolveStoredApduFile
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MAX_SCRIPT_LINE_LENGTH = 40

/**
 * MVI store: receives [KardReaderIntent]s, drives the domain model and exposes one
 * immutable [KardReaderUiState] stream for the view to render.
 */
class KardReaderViewModel(
    private val log: CardLog = CardLog(),
    private val mode: ReaderMode = ReaderMode.SIMULATED,
    private val readerOperations: ReaderOperations = ReaderOperations(log, mode),
    private val iso7816Operations: Iso7816Operations = Iso7816Operations(log, mode),
    private val itsoOperations: ItsoOperations = ItsoOperations(log, mode),
    private val emvOperations: EmvOperations = EmvOperations(log, mode),
    private val scriptOperations: ScriptOperations = ScriptOperations(iso7816Operations, log, mode),
    private val storedApduList: List<StoredApdu> =
        resolveStoredApduFile()?.let { file ->
            when (val result = file.readStoredApduList()) {
                is ReadStoredApduListResult.Success -> result.apdus
                is ReadStoredApduListResult.Failure -> emptyList()
            }
        } ?: emptyList(),
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : LogSink {
    private val _uiState =
        MutableStateFlow(
            KardReaderUiState(
                readerState = ReaderState(mode),
                apduState = ApduState(storedApduList.map { it.name }),
            ),
        )
    val uiState: StateFlow<KardReaderUiState> = _uiState.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    init {
        log.setSink(this)
        _uiState.value.logSettings.forEach { (item, enabled) -> log.setEnabled(item, enabled) }
    }

    fun onIntent(intent: KardReaderIntent) {
        when (intent) {
            KardReaderIntent.RefreshReaders -> {
                runWithBusyState("Could not obtain reader list") { refreshReaders() }
            }
            is KardReaderIntent.LoadScript -> {
                perform("Load Script") {
                    scriptOperations.loadScript(intent.path)
                    ActionResult.ScriptLoaded(intent.path, scriptOperations.currentLine)
                }
            }
            KardReaderIntent.Connect -> {
                perform("Connect") {
                    readerOperations.waitForCardInsert(it.readerState.selectedName, 5000L)
                    ActionResult.None
                }
            }
            is KardReaderIntent.SendApdu -> {
                perform("SendApdu") {
                    with(it.apduState) {
                        iso7816Operations.sendApdu(cla, ins, p1, p2, data, le)
                    }
                    ActionResult.None
                }
            }
            KardReaderIntent.RunScript -> {
                perform("RunScript") {
                    scriptOperations.executeScript()
                    ActionResult.ScriptLineChanged(scriptOperations.currentLine)
                }
            }
            KardReaderIntent.StepScript -> {
                perform("StepScript") {
                    scriptOperations.stepScript()
                    ActionResult.ScriptLineChanged(scriptOperations.currentLine)
                }
            }
            KardReaderIntent.ClearLog -> {
                perform("ClearLog") { ActionResult.LogCleared }
            }
            KardReaderIntent.SelectFile -> {
                perform("SelectFile") {
                    when (iso7816Operations.selectFile(it.selectFileState.fid)) {
                        SelectResult.Success -> ActionResult.RecordNumberReset
                        else -> ActionResult.None
                    }
                }
            }
            KardReaderIntent.ReadBinary -> {
                perform("ReadBinary") {
                    with(it.readBinaryState) {
                        iso7816Operations.readBinary(p1p2.hexToInt(), le.hexToInt())
                    }
                    ActionResult.None
                }
            }
            KardReaderIntent.ReadRecord -> {
                perform("ReadRecord") {
                    when (
                        with(
                            it.readRecordState,
                        ) { iso7816Operations.readRecord(record.decimalToInt(), sfi.decimalToInt()) }
                    ) {
                        is ReadRecordResult.Success -> ActionResult.RecordNumberIncremented
                        is ReadRecordResult.Failure -> ActionResult.None
                    }
                }
            }
            KardReaderIntent.ReadBinaryFile -> {
                perform("ReadBinaryFile") {
                    iso7816Operations.readBinaryFile(it.readFileState.binaryFileId)
                    ActionResult.None
                }
            }
            KardReaderIntent.ReadRecordFile -> {
                perform("ReadRecordFile") {
                    with(it.readFileState) {
                        if (recordFileId.isNotEmpty()) {
                            iso7816Operations.readAllRecords(recordFileId)
                        } else {
                            iso7816Operations.readAllRecords(recordFileSfi.decimalToInt())
                        }
                    }
                    ActionResult.None
                }
            }
            KardReaderIntent.ReadShellCmd2 -> {
                readItsoShell("ReadShellCmd2", itsoOperations::readShellCmd2)
            }
            KardReaderIntent.ReadShellCmd7 -> {
                readItsoShell("ReadShellCmd7", itsoOperations::readShellCmd7)
            }
            KardReaderIntent.ReadEmvCard -> {
                perform("ReadEmvCard") {
                    emvOperations.readCard()
                    ActionResult.None
                }
            }
            else -> {
                reduce(intent)
            }
        }
    }

    fun close() {
        scope.cancel()
    }

    private fun runWithBusyState(
        fallbackError: String,
        block: () -> Unit,
    ) {
        setBusy(true)
        scope.launch {
            try {
                block()
            } catch (e: Exception) {
                showError(e, fallbackError)
            } finally {
                setBusy(false)
            }
        }
    }

    private fun perform(
        label: String,
        block: (KardReaderUiState) -> ActionResult,
    ) {
        runWithBusyState("Action failed: $label") {
            reduce(block(_uiState.value))
        }
    }

    private fun readItsoShell(
        label: String,
        read: () -> ReadItsoShellResult,
    ) {
        _uiState.update { it.copy(itsoShellResult = null) }
        perform(label) {
            when (val result = read()) {
                is ReadItsoShellResult.Success -> ActionResult.ItsoShellResultLoaded(result)
                else -> ActionResult.None
            }
        }
    }

    private fun refreshReaders() {
        val readers = readerOperations.readerList
        val readerWithCard = readerOperations.readerWithCard
        _uiState.update { state ->
            state.copy(
                readerState =
                    state.readerState.copy(
                        readers = readers,
                        selectedName =
                            readerWithCard ?: readers.firstOrNull() ?: state.readerState.selectedName,
                    ),
            )
        }
    }

    private fun reduce(intent: KardReaderIntent) {
        when (intent) {
            is KardReaderIntent.SelectReader -> {
                _uiState.update { it.copy(readerState = it.readerState.copy(selectedName = intent.name)) }
            }
            is KardReaderIntent.SetApduField -> {
                _uiState.update { state ->
                    val apdu = state.apduState
                    state.copy(
                        apduState =
                            when (intent.field) {
                                ApduField.CLA -> apdu.copy(cla = intent.value)
                                ApduField.INS -> apdu.copy(ins = intent.value)
                                ApduField.P1 -> apdu.copy(p1 = intent.value)
                                ApduField.P2 -> apdu.copy(p2 = intent.value)
                                ApduField.DATA -> apdu.copy(data = intent.value)
                                ApduField.LE -> apdu.copy(le = intent.value)
                            },
                    )
                }
            }
            is KardReaderIntent.SetQuickField -> {
                _uiState.update { state ->
                    val value = intent.value
                    with(state) {
                        when (intent.field) {
                            QuickFieldId.FID_SELECT -> {
                                copy(selectFileState = selectFileState.copy(fid = value))
                            }
                            QuickFieldId.P1P2 -> {
                                copy(readBinaryState = readBinaryState.copy(p1p2 = value))
                            }
                            QuickFieldId.QUICK_LE -> {
                                copy(readBinaryState = readBinaryState.copy(le = value))
                            }
                            QuickFieldId.RECORD -> {
                                copy(readRecordState = readRecordState.copy(record = value))
                            }
                            QuickFieldId.SFI -> {
                                copy(readRecordState = readRecordState.copy(sfi = value))
                            }
                            QuickFieldId.BINARY_FILE_ID -> {
                                copy(
                                    readFileState = readFileState.copy(binaryFileId = value),
                                )
                            }
                            QuickFieldId.RECORD_FILE_ID -> {
                                copy(
                                    readFileState = readFileState.copy(recordFileId = value),
                                )
                            }
                            QuickFieldId.RECORD_FILE_SFI -> {
                                copy(
                                    readFileState = readFileState.copy(recordFileSfi = value),
                                )
                            }
                        }
                    }
                }
            }
            is KardReaderIntent.ApplyStoredApdu -> {
                _uiState.update { state ->
                    val stored = storedApduList.firstOrNull { it.name == intent.name } ?: return@update state
                    state.copy(
                        apduState =
                            state.apduState.copy(
                                selectedStoredApdu = stored.name,
                                cla = stored.cla,
                                ins = stored.ins,
                                p1 = stored.p1,
                                p2 = stored.p2,
                                data = stored.data.orEmpty(),
                                le = stored.le.orEmpty(),
                            ),
                    )
                }
            }
            is KardReaderIntent.SetLogSetting -> {
                log.setEnabled(intent.item, intent.enabled)
                _uiState.update {
                    it.copy(logSettings = it.logSettings + (intent.item to intent.enabled))
                }
            }
            KardReaderIntent.DismissError -> {
                _uiState.update { it.copy(errorMessage = null) }
            }
            KardReaderIntent.OpenAbout -> {
                _uiState.update { it.copy(isAboutVisible = true) }
            }
            KardReaderIntent.DismissAbout -> {
                _uiState.update { it.copy(isAboutVisible = false) }
            }
            else -> {
            }
        }
    }

    private fun reduce(result: ActionResult) {
        when (result) {
            ActionResult.None -> {
            }
            ActionResult.RecordNumberReset -> {
                _uiState.update { it.copy(readRecordState = it.readRecordState.copy(record = "1")) }
            }
            ActionResult.RecordNumberIncremented -> {
                _uiState.update {
                    val next = it.readRecordState.record.decimalToInt(default = 1) + 1
                    it.copy(readRecordState = it.readRecordState.copy(record = next.toString()))
                }
            }
            ActionResult.LogCleared -> {
                _uiState.update { it.copy(logMessages = emptyList()) }
            }
            is ActionResult.ScriptLoaded -> {
                _uiState.update {
                    it.copy(
                        scriptState =
                            it.scriptState.copy(
                                file = result.path,
                                line = result.line.take(MAX_SCRIPT_LINE_LENGTH),
                            ),
                    )
                }
            }
            is ActionResult.ScriptLineChanged -> {
                _uiState.update {
                    it.copy(
                        scriptState = it.scriptState.copy(line = result.line.take(MAX_SCRIPT_LINE_LENGTH)),
                    )
                }
            }
            is ActionResult.ItsoShellResultLoaded -> {
                _uiState.update { it.copy(itsoShellResult = result.result) }
            }
        }
    }

    override fun log(message: String) {
        _uiState.update { it.copy(logMessages = it.logMessages + message) }
    }

    private fun setBusy(busy: Boolean) {
        _uiState.update { it.copy(isBusy = busy) }
    }

    private fun showError(
        e: Exception,
        fallback: String,
    ) {
        _uiState.update {
            it.copy(errorMessage = e.message?.takeIf { message -> message.isNotBlank() } ?: fallback)
        }
    }
}

private fun String.hexToInt(default: Int = 0): Int = trim().takeIf { it.isNotEmpty() }?.toIntOrNull(16) ?: default

private fun String.decimalToInt(default: Int = 0): Int = trim().takeIf { it.isNotEmpty() }?.toIntOrNull() ?: default
