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
            is KardReaderIntent.Update -> handleUpdate(intent)
            is KardReaderIntent.Action -> handleAction(intent)
        }
    }

    fun close() {
        scope.cancel()
    }

    private fun handleUpdate(update: KardReaderIntent.Update) {
        if (update is KardReaderIntent.SetLogSetting) {
            log.setEnabled(update.item, update.enabled)
        }
        _uiState.update { it.reduce(update, storedApduList) }
    }

    private fun handleAction(action: KardReaderIntent.Action) {
        when (action) {
            KardReaderIntent.RefreshReaders -> {
                runWithBusyState("Could not obtain reader list") { refreshReaders() }
            }
            is KardReaderIntent.LoadScript -> {
                perform("Load Script") {
                    scriptOperations.loadScript(action.path)
                    ActionResult.ScriptLoaded(action.path, scriptOperations.currentLine)
                }
            }
            KardReaderIntent.Connect -> {
                perform("Connect") {
                    readerOperations.waitForCardInsert(it.readerState.selectedName, 5000L)
                    ActionResult.None
                }
            }
            KardReaderIntent.SendApdu -> {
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
        }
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
            val result = block(_uiState.value)
            _uiState.update { it.reduce(result) }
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
