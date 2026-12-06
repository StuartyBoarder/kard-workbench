package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogSink
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.api.ReaderOperations
import io.github.stuartyboarder.kardworkbench.emv.api.EmvOperations
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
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
    mode: ReaderMode = ReaderMode.SIMULATED,
    readerOperations: ReaderOperations? = null,
    iso7816Operations: Iso7816Operations? = null,
    itsoOperations: ItsoOperations? = null,
    emvOperations: EmvOperations? = null,
    scriptOperations: ScriptOperations? = null,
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

    private val modeProvider: () -> ReaderMode = { _uiState.value.readerState.mode }
    private val readerOperations = readerOperations ?: ReaderOperations(log, modeProvider)
    private val iso7816Operations = iso7816Operations ?: Iso7816Operations(log, modeProvider)
    private val itsoOperations = itsoOperations ?: ItsoOperations(log, modeProvider)
    private val emvOperations = emvOperations ?: EmvOperations(log, modeProvider)
    private val scriptOperations = scriptOperations ?: ScriptOperations(this.iso7816Operations, log, modeProvider)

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
        val previousMode = _uiState.value.readerState.mode
        _uiState.update { it.reduce(update, storedApduList) }
        if (update is KardReaderIntent.SetReaderMode && update.mode != previousMode) {
            runWithBusyState("Could not obtain reader list") { refreshReaders() }
        }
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
                    _uiState.update { it.copy(itsoShellResult = null, emvCardResult = null) }
                    when (val result = emvOperations.readCard()) {
                        is ReadEmvCardResult.Success -> ActionResult.EmvCardResultLoaded(result)
                        else -> ActionResult.None
                    }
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
        _uiState.update { it.copy(itsoShellResult = null, emvCardResult = null) }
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
                            readerWithCard
                                ?: state.readerState.selectedName.takeIf { it in readers }
                                ?: readers.firstOrNull().orEmpty(),
                    ),
            )
        }
    }

    override fun log(message: String) {
        logAll(listOf(message))
    }

    override fun logAll(messages: List<String>) {
        _uiState.update { it.copy(logMessages = it.logMessages.addingAll(messages)) }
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
