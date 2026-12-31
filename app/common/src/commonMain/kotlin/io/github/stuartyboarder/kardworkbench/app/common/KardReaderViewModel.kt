package io.github.stuartyboarder.kardworkbench.app.common

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogSink
import io.github.stuartyboarder.kardworkbench.api.ReaderOperations
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderWithCardResult
import io.github.stuartyboarder.kardworkbench.app.common.UserMessages.genericFailure
import io.github.stuartyboarder.kardworkbench.app.common.UserMessages.messageContent
import io.github.stuartyboarder.kardworkbench.app.common.UserMessages.readCardFailure
import io.github.stuartyboarder.kardworkbench.app.common.storedapdu.ReadStoredApduListResult
import io.github.stuartyboarder.kardworkbench.app.common.storedapdu.readStoredApduList
import io.github.stuartyboarder.kardworkbench.emv.api.EmvOperations
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.Iso7816Operations
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SelectResult
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoOperations
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.simulatedReaderManager
import io.github.stuartyboarder.kardworkbench.script.api.LoadScriptResult
import io.github.stuartyboarder.kardworkbench.script.api.ScriptOperations
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * MVI store: receives [KardReaderIntent]s, drives the domain model and exposes one
 * immutable [KardReaderUiState] stream for the view to render.
 */
class KardReaderViewModel(
    private val log: CardLog = CardLog(),
    readerManager: ReaderManager,
    simulatorEnabled: Boolean = false,
    readerOperations: ReaderOperations? = null,
    iso7816Operations: Iso7816Operations? = null,
    itsoOperations: ItsoOperations? = null,
    emvOperations: EmvOperations? = null,
    scriptOperations: ScriptOperations? = null,
    storedApduResult: ReadStoredApduListResult? = null,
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
                readerState = ReaderState(isSimulator = simulatorEnabled),
                apduState = ApduState(storedApduList.map { it.name }),
                messages = initialMessages,
            ),
        )
    val uiState: StateFlow<KardReaderUiState> = _uiState.asStateFlow()

    private val activeReader =
        SwitchableReaderManager(
            platform = readerManager,
            simulator = simulatedReaderManager(),
            isSimulator = { _uiState.value.readerState.isSimulator },
        )
    private val readerOperations = readerOperations ?: ReaderOperations(log, activeReader)
    private val iso7816Operations = iso7816Operations ?: Iso7816Operations(log, activeReader)
    private val itsoOperations = itsoOperations ?: ItsoOperations(log, activeReader)
    private val emvOperations = emvOperations ?: EmvOperations(log, activeReader)
    private val scriptOperations =
        scriptOperations ?: ScriptOperations(this.iso7816Operations, log, activeReader)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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
        val wasSimulator = _uiState.value.readerState.isSimulator
        _uiState.update { it.reduce(update, storedApduList) }
        // Each simulated reader holds a different card, so picking one has to connect to it.
        if (update is KardReaderIntent.SelectReader && _uiState.value.readerState.isSimulator) {
            activeReader.connect(update.name)
        }
        if (update is KardReaderIntent.SetSimulator && update.enabled != wasSimulator) {
            runAction(MessageId.REFRESH_READERS) {
                refreshReaders()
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
            is KardReaderIntent.ReadCardAction -> {
                handleReadCardAction(action)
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
                        result = ActionResult.ScriptLineChanged(scriptOperations.currentLine),
                        message = result.messageContent(),
                    )
                }
            }
            KardReaderIntent.StepScript -> {
                perform(MessageId.STEP_SCRIPT) {
                    val result = scriptOperations.stepScript()
                    ActionOutcome(
                        result = ActionResult.ScriptLineChanged(scriptOperations.currentLine),
                        message = result.messageContent(),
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

    private fun handleReadCardAction(action: KardReaderIntent.ReadCardAction) {
        when (action) {
            KardReaderIntent.ReadShellCmd2 -> readItsoShell(itsoOperations::readShellCmd2)
            KardReaderIntent.ReadShellCmd7 -> readItsoShell(itsoOperations::readShellCmd7)
            KardReaderIntent.ReadShellCmd12 -> readItsoShell(itsoOperations::readShellCmd12)
            KardReaderIntent.ReadEmvCard -> readEmvCard()
            KardReaderIntent.ReadCard -> performCardRead(MessageId.READ_CARD) { readAnyCard() }
        }
    }

    private fun runAction(
        id: MessageId,
        block: () -> ActionOutcome,
    ) {
        // A reader session is not safe for concurrent use, so ignore anything that arrives mid-action.
        if (_uiState.getAndUpdate { it.copy(isBusy = true) }.isBusy) return
        scope.launch {
            try {
                val outcome = block()
                _uiState.update { it.reduce(outcome.result).showMessage(id, outcome.message) }
            } catch (e: Exception) {
                logTechnicalFailure(id, e)
                _uiState.update { it.showMessage(id, id.genericFailure()) }
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    private fun perform(
        id: MessageId,
        block: (KardReaderUiState) -> ActionOutcome,
    ) {
        runAction(id) { block(_uiState.value) }
    }

    private fun performCardRead(
        id: MessageId,
        read: () -> ActionOutcome,
    ) {
        runAction(id) {
            _uiState.update { it.copy(itsoShellResult = null, emvCardResult = null) }
            read()
        }
    }

    private fun readItsoShell(read: () -> ReadItsoShellResult) {
        performCardRead(MessageId.READ_ITSO_SHELL) {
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

    private fun readAnyCard(): ActionOutcome {
        val itsoResult = itsoOperations.readShell()
        if (itsoResult is ReadItsoShellResult.Success) {
            return ActionOutcome(
                result = ActionResult.ItsoShellResultLoaded(itsoResult),
                message = itsoResult.messageContent(),
            )
        }

        val emvResult = emvOperations.readCard()
        return if (emvResult is ReadEmvCardResult.Success) {
            ActionOutcome(
                result = ActionResult.EmvCardResultLoaded(emvResult),
                message = emvResult.messageContent(),
            )
        } else {
            val itsoError = itsoResult.takeIf { it != ReadItsoShellResult.NoItsoApplication }
            ActionOutcome(
                result = ActionResult.None,
                message = itsoError?.messageContent() ?: readCardFailure(),
            )
        }
    }

    private fun readEmvCard() {
        performCardRead(MessageId.READ_EMV_CARD) {
            val result = emvOperations.readCard()
            ActionOutcome(
                result =
                    if (result is ReadEmvCardResult.Success) {
                        ActionResult.EmvCardResultLoaded(result)
                    } else {
                        ActionResult.None
                    },
                message = result.messageContent(),
            )
        }
    }

    private fun refreshReaders(): ActionOutcome {
        val listResult = readerOperations.readerList
        val cardResult = readerOperations.readerWithCard
        val readers = (listResult as? ReaderListResult.Success)?.readers.orEmpty()
        val readerWithCard = (cardResult as? ReaderWithCardResult.Found)?.reader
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
        return ActionOutcome(message = listResult.messageContent())
    }

    override fun log(message: String) {
        logAll(listOf(message))
    }

    override fun logAll(messages: List<String>) {
        _uiState.update { it.copy(logMessages = it.logMessages.addingAll(messages)) }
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
    runBlocking {
        readStoredApduList()
    }
