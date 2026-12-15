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
import io.github.stuartyboarder.kardworkbench.script.api.LoadScriptResult
import io.github.stuartyboarder.kardworkbench.script.api.ScriptOperations
import io.github.stuartyboarder.kardworkbench.script.api.ScriptRunResult
import io.github.stuartyboarder.kardworkbench.ui.UserMessages.genericFailure
import io.github.stuartyboarder.kardworkbench.ui.UserMessages.messageContent
import io.github.stuartyboarder.kardworkbench.ui.storedapdu.ReadStoredApduListResult
import io.github.stuartyboarder.kardworkbench.ui.storedapdu.readStoredApduList
import io.github.stuartyboarder.kardworkbench.ui.storedapdu.resolveStoredApduFile
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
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
    storedApduResult: ReadStoredApduListResult? = null,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : LogSink {
    private val storedApduLoadResult = storedApduResult ?: loadStoredApdus()
    private val storedApduList = (storedApduLoadResult as? ReadStoredApduListResult.Success)?.apdus.orEmpty()
    private val initialMessages: PersistentList<UserMessage> =
        storedApduLoadResult
            .messageContent()
            ?.let { content ->
                persistentListOf(UserMessage(MessageId.STORED_APDUS, content.severity, content.message))
            }
            ?: persistentListOf()

    private val _uiState =
        MutableStateFlow(
            KardReaderUiState(
                readerState = ReaderState(mode),
                apduState = ApduState(storedApduList.map { it.name }),
                messages = initialMessages,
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
        (storedApduLoadResult as? ReadStoredApduListResult.Failure)?.let { failure ->
            log.log { line("Warning: stored APDUs could not be loaded: ${failure.error}") }
        }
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
            runAction(MessageId.REFRESH_READERS) {
                refreshReaders()
                ActionOutcome()
            }
        }
    }

    private fun handleAction(action: KardReaderIntent.Action) {
        when (action) {
            is KardReaderIntent.ScriptAction -> {
                handleScriptAction(action)
            }
            is KardReaderIntent.ReaderAction -> {
                handleReaderAction(action)
            }
            is KardReaderIntent.IsoAction -> {
                handleIso7816Action(action)
            }
            is KardReaderIntent.ItsoAction -> {
                handleItsoAction(action)
            }
            is KardReaderIntent.EmvAction -> {
                handleEmvAction(action)
            }
            KardReaderIntent.ClearLog -> {
                perform(MessageId.CLEAR_LOG) { ActionOutcome(ActionResult.LogCleared) }
            }
        }
    }

    private fun handleScriptAction(action: KardReaderIntent.ScriptAction) {
        when (action) {
            is KardReaderIntent.LoadScript -> {
                perform(MessageId.LOAD_SCRIPT) {
                    val result = scriptOperations.loadScript(action.path)
                    ActionOutcome(
                        if (result is LoadScriptResult.Success) {
                            ActionResult.ScriptLoaded(action.path, scriptOperations.currentLine)
                        } else {
                            ActionResult.None
                        },
                        result.messageContent(action.path),
                    )
                }
            }
            KardReaderIntent.RunScript -> {
                perform(MessageId.RUN_SCRIPT) {
                    val result = scriptOperations.executeScript()
                    ActionOutcome(
                        if (result is ScriptRunResult.Success) {
                            ActionResult.ScriptLineChanged(
                                scriptOperations.currentLine,
                            )
                        } else {
                            ActionResult.None
                        },
                        result.messageContent(),
                    )
                }
            }
            KardReaderIntent.StepScript -> {
                perform(MessageId.STEP_SCRIPT) {
                    val result = scriptOperations.stepScript()
                    ActionOutcome(
                        if (result is ScriptRunResult.Success) {
                            ActionResult.ScriptLineChanged(
                                scriptOperations.currentLine,
                            )
                        } else {
                            ActionResult.None
                        },
                        result.messageContent(),
                    )
                }
            }
        }
    }

    private fun handleReaderAction(action: KardReaderIntent.ReaderAction) {
        when (action) {
            KardReaderIntent.RefreshReaders -> {
                runAction(MessageId.REFRESH_READERS) {
                    refreshReaders()
                    ActionOutcome()
                }
            }
            KardReaderIntent.Connect -> {
                perform(MessageId.CONNECT_READER) {
                    val result = readerOperations.waitForCardInsert(it.readerState.selectedName, 5000L)
                    ActionOutcome(message = result.messageContent(it.readerState.selectedName))
                }
            }
        }
    }

    private fun handleIso7816Action(action: KardReaderIntent.IsoAction) {
        when (action) {
            KardReaderIntent.SendApdu -> {
                perform(MessageId.SEND_APDU) {
                    with(it.apduState) {
                        val result = iso7816Operations.sendApdu(cla, ins, p1, p2, data, le)
                        ActionOutcome(message = result.messageContent())
                    }
                }
            }
            KardReaderIntent.SelectFile -> {
                perform(MessageId.SELECT_FILE) {
                    val result = iso7816Operations.selectFile(it.selectFileState.fid)
                    ActionOutcome(
                        result =
                            if (result is SelectResult.Success) {
                                ActionResult.RecordNumberReset
                            } else {
                                ActionResult.None
                            },
                        message = result.messageContent(),
                    )
                }
            }
            KardReaderIntent.ReadBinary -> {
                perform(MessageId.READ_BINARY) {
                    with(it.readBinaryState) {
                        val result = iso7816Operations.readBinary(p1p2.hexToInt(), le.hexToInt())
                        ActionOutcome(message = result.messageContent())
                    }
                }
            }
            KardReaderIntent.ReadRecord -> {
                perform(MessageId.READ_RECORD) {
                    with(it.readRecordState) {
                        val result = iso7816Operations.readRecord(record.decimalToInt(), sfi.decimalToInt())
                        ActionOutcome(
                            result =
                                if (result is ReadRecordResult.Success) {
                                    ActionResult.RecordNumberIncremented
                                } else {
                                    ActionResult.None
                                },
                            message = result.messageContent(),
                        )
                    }
                }
            }
            KardReaderIntent.ReadBinaryFile -> {
                perform(MessageId.READ_BINARY_FILE) {
                    val result = iso7816Operations.readBinaryFile(it.readFileState.fileId)
                    ActionOutcome(message = result.messageContent())
                }
            }
            KardReaderIntent.ReadRecordFile -> {
                perform(MessageId.READ_RECORD_FILE) {
                    val result =
                        with(it.readFileState) {
                            if (fileId.isNotEmpty()) {
                                iso7816Operations.readAllRecords(fileId)
                            } else {
                                iso7816Operations.readAllRecords(sfi.decimalToInt())
                            }
                        }
                    ActionOutcome(message = result.messageContent())
                }
            }
        }
    }

    private fun handleItsoAction(action: KardReaderIntent.ItsoAction) {
        when (action) {
            KardReaderIntent.ReadShellCmd2 -> readItsoShell(itsoOperations::readShellCmd2)
            KardReaderIntent.ReadShellCmd7 -> readItsoShell(itsoOperations::readShellCmd7)
        }
    }

    private fun handleEmvAction(action: KardReaderIntent.EmvAction) {
        when (action) {
            KardReaderIntent.ReadEmvCard -> {
                perform(MessageId.READ_EMV_CARD) {
                    val result = emvOperations.readCard()
                    ActionOutcome(
                        result =
                            if (result is ReadEmvCardResult.Success) {
                                ActionResult.EmvCardResultLoaded(
                                    result,
                                )
                            } else {
                                ActionResult.None
                            },
                        message = result.messageContent(),
                    )
                }
            }
        }
    }

    private fun runAction(
        id: MessageId,
        block: () -> ActionOutcome,
    ) {
        setBusy(true)
        scope.launch {
            try {
                val outcome = block()
                _uiState.update { it.reduce(outcome.result).showMessage(id, outcome.message) }
            } catch (e: Exception) {
                logTechnicalFailure(id, e)
                _uiState.update { it.showMessage(id, id.genericFailure()) }
            } finally {
                setBusy(false)
            }
        }
    }

    private fun perform(
        id: MessageId,
        block: (KardReaderUiState) -> ActionOutcome,
    ) {
        runAction(id) { block(_uiState.value) }
    }

    private fun readItsoShell(read: () -> ReadItsoShellResult) {
        _uiState.update { it.copy(itsoShellResult = null, emvCardResult = null) }
        perform(MessageId.READ_ITSO_SHELL) {
            val result = read()
            ActionOutcome(
                result =
                    if (result is ReadItsoShellResult.Success) {
                        ActionResult.ItsoShellResultLoaded(
                            result,
                        )
                    } else {
                        ActionResult.None
                    },
                message = result.messageContent(),
            )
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

    private fun logTechnicalFailure(
        id: MessageId,
        e: Exception,
    ) {
        val detail = e.message?.takeIf { it.isNotBlank() } ?: e::class.simpleName.orEmpty()
        log.log { line("Error: could not ${id.description}: $detail") }
    }

    private data class ActionOutcome(
        val result: ActionResult = ActionResult.None,
        val message: MessageContent? = null,
    )
}

private fun loadStoredApdus(): ReadStoredApduListResult =
    resolveStoredApduFile()?.readStoredApduList() ?: ReadStoredApduListResult.Success(emptyList())
