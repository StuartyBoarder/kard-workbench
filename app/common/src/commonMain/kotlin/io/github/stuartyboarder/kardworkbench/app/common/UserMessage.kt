package io.github.stuartyboarder.kardworkbench.app.common

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_clear_log
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_connect_reader
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_load_script
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_read_binary
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_read_binary_file
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_read_card
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_read_emv_card
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_read_itso_shell
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_read_record
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_read_record_file
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_refresh_readers
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_run_script
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_select_file
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_send_apdu
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_step_script
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.action_stored_apdus
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_binary_read
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_binary_truncated
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_card_unreadable
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_connected
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_emv_failed
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_emv_read
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_file_not_found
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_file_selected
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_generic_failure
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_invalid_directory
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_invalid_shell
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_itso_read
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_nfc_disabled
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_nfc_not_supported
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_no_card
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_no_itso_application
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_not_connected
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_record_read
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_records_read
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_script_invalid
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_script_load_failed
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_script_loaded
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_script_stopped
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_sector_failed
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_selected_file_not_found
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_service_unavailable
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_status_failure
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_stored_apdus_failed
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.msg_unknown_status
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.op_read_binary_data
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.see_log
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.severity_error
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.severity_info
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.severity_warning
import io.github.stuartyboarder.kardworkbench.app.common.storedapdu.ReadStoredApduListResult
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadBinaryResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordsResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SelectResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SendApduResult
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.script.api.LoadScriptResult
import io.github.stuartyboarder.kardworkbench.script.api.ScriptRunResult
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.StringResource

enum class MessageSeverity(
    val badge: String,
    val title: StringResource,
) {
    INFO("I", Res.string.severity_info),
    WARNING("W", Res.string.severity_warning),
    ERROR("!", Res.string.severity_error),
}

/** Stable identity for a user message, used to replace repeats and dismiss it. */
enum class MessageId(
    /** English wording for the log. */
    val description: String,
    /** Translated wording for messages. */
    val phrase: StringResource,
) {
    REFRESH_READERS("load the reader list", Res.string.action_refresh_readers),
    CONNECT_READER("connect to the reader", Res.string.action_connect_reader),
    SEND_APDU("send the APDU", Res.string.action_send_apdu),
    SELECT_FILE("select the file", Res.string.action_select_file),
    READ_BINARY("read the binary data", Res.string.action_read_binary),
    READ_RECORD("read the record", Res.string.action_read_record),
    READ_BINARY_FILE("read the binary file", Res.string.action_read_binary_file),
    READ_RECORD_FILE("read the records", Res.string.action_read_record_file),
    READ_EMV_CARD("read the EMV card", Res.string.action_read_emv_card),
    READ_ITSO_SHELL("read the ITSO shell", Res.string.action_read_itso_shell),
    LOAD_SCRIPT("load the script", Res.string.action_load_script),
    RUN_SCRIPT("run the script", Res.string.action_run_script),
    STEP_SCRIPT("step through the script", Res.string.action_step_script),
    CLEAR_LOG("clear the log", Res.string.action_clear_log),
    STORED_APDUS("load the stored APDUs", Res.string.action_stored_apdus),
    READ_CARD("read the card", Res.string.action_read_card),
}

/** One message shown to the user, with no raw exception or technical detail. */
data class UserMessage(
    val id: MessageId,
    val severity: MessageSeverity,
    val message: UiText,
)

data class MessageContent(
    val severity: MessageSeverity,
    val message: UiText,
)

internal object UserMessages {
    private val SEE_LOG = UiText.Resource(Res.string.see_log)

    fun MessageId.genericFailure(): MessageContent =
        MessageContent(
            severity = MessageSeverity.ERROR,
            message = UiText.Resource(Res.string.msg_generic_failure, listOf(UiText.Resource(phrase), SEE_LOG)),
        )

    fun LoadScriptResult.messageContent(filename: String): MessageContent =
        when (this) {
            LoadScriptResult.Success -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    message = UiText.Resource(Res.string.msg_script_loaded, listOf(filename)),
                )
            }
            is LoadScriptResult.Failure -> {
                MessageContent(
                    severity = MessageSeverity.ERROR,
                    message = UiText.Resource(Res.string.msg_script_load_failed, listOf(filename, this.error)),
                )
            }
            is LoadScriptResult.InvalidScript -> {
                MessageContent(
                    severity = MessageSeverity.ERROR,
                    message = UiText.Resource(Res.string.msg_script_invalid, listOf(filename, error)),
                )
            }
        }

    fun CardConnectionResult.messageContent(readerName: String): MessageContent =
        when (this) {
            is CardConnectionResult.Connected -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    message = UiText.Resource(Res.string.msg_connected, listOf(readerName)),
                )
            }
            is CardConnectionResult.NoCardPresent -> {
                MessageContent(
                    severity = MessageSeverity.WARNING,
                    message = UiText.Resource(Res.string.msg_no_card, listOf(readerName)),
                )
            }
            CardConnectionResult.NotConnected -> {
                notConnected()
            }
        }

    fun ScriptRunResult.messageContent(): MessageContent? =
        when (this) {
            is ScriptRunResult.Success -> {
                null
            }
            is ScriptRunResult.Failure -> {
                MessageContent(
                    severity = MessageSeverity.ERROR,
                    message = UiText.Resource(Res.string.msg_script_stopped, listOf(failedStep.line, SEE_LOG)),
                )
            }
        }

    fun SendApduResult.messageContent(): MessageContent? =
        when (this) {
            is SendApduResult.Success -> null
            is SendApduResult.Failure -> statusWord.failureMessage(Res.string.action_send_apdu)
            SendApduResult.NotConnected -> notConnected()
        }

    fun SelectResult.messageContent(): MessageContent =
        when (this) {
            is SelectResult.Success -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    message = UiText.Resource(Res.string.msg_file_selected),
                )
            }
            is SelectResult.FileNotFound -> {
                MessageContent(
                    severity = MessageSeverity.WARNING,
                    message = UiText.Resource(Res.string.msg_selected_file_not_found),
                )
            }
            is SelectResult.Failure -> {
                status.failureMessage(Res.string.action_select_file)
            }
            SelectResult.NotConnected -> {
                notConnected()
            }
        }

    fun ReadBinaryResult.messageContent(): MessageContent =
        when (this) {
            is ReadBinaryResult.Success -> {
                if (this.truncated) {
                    MessageContent(
                        severity = MessageSeverity.WARNING,
                        message =
                            UiText.Resource(Res.string.msg_binary_truncated),
                    )
                } else {
                    MessageContent(
                        severity = MessageSeverity.INFO,
                        message = UiText.Resource(Res.string.msg_binary_read),
                    )
                }
            }
            is ReadBinaryResult.FileNotFound -> {
                MessageContent(
                    severity = MessageSeverity.WARNING,
                    message = UiText.Resource(Res.string.msg_file_not_found),
                )
            }
            is ReadBinaryResult.Failure -> {
                status.failureMessage(Res.string.op_read_binary_data)
            }
            ReadBinaryResult.NotConnected -> {
                notConnected()
            }
        }

    fun ReadRecordResult.messageContent(): MessageContent =
        when (this) {
            is ReadRecordResult.Success -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    message = UiText.Resource(Res.string.msg_record_read),
                )
            }
            is ReadRecordResult.Failure -> {
                status.failureMessage(Res.string.action_read_record)
            }
            ReadRecordResult.NotConnected -> {
                notConnected()
            }
        }

    fun ReadRecordsResult.messageContent(): MessageContent =
        when (this) {
            is ReadRecordsResult.Success -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    message = UiText.Resource(Res.string.msg_records_read),
                )
            }
            is ReadRecordsResult.FileNotFound -> {
                MessageContent(
                    severity = MessageSeverity.WARNING,
                    message = UiText.Resource(Res.string.msg_file_not_found),
                )
            }
            is ReadRecordsResult.Failure -> {
                status.failureMessage(Res.string.action_read_record_file)
            }
            ReadRecordsResult.NotConnected -> {
                notConnected()
            }
        }

    fun ReaderListResult.messageContent(): MessageContent? =
        when (this) {
            is ReaderListResult.Success -> {
                null
            }
            ReaderListResult.Unavailable -> {
                readersUnavailable(
                    UiText.Resource(Res.string.msg_service_unavailable),
                )
            }
            ReaderListResult.NfcDisabled -> {
                readersUnavailable(
                    UiText.Resource(Res.string.msg_nfc_disabled),
                )
            }
            ReaderListResult.NfcNotSupported -> {
                readersUnavailable(
                    UiText.Resource(Res.string.msg_nfc_not_supported),
                )
            }
        }

    private fun readersUnavailable(message: UiText) = MessageContent(MessageSeverity.ERROR, message)

    fun readCardFailure() =
        MessageContent(
            severity = MessageSeverity.WARNING,
            message = UiText.Resource(Res.string.msg_card_unreadable),
        )

    fun ReadEmvCardResult.messageContent(): MessageContent =
        when (this) {
            is ReadEmvCardResult.Success -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    message = UiText.Resource(Res.string.msg_emv_read),
                )
            }
            is ReadEmvCardResult.Failure -> {
                MessageContent(
                    severity = MessageSeverity.ERROR,
                    message = UiText.Resource(Res.string.msg_emv_failed),
                )
            }
            ReadEmvCardResult.NotConnected -> {
                notConnected()
            }
        }

    fun ReadItsoShellResult.messageContent() =
        MessageContent(
            severity = if (this is ReadItsoShellResult.Success) MessageSeverity.INFO else MessageSeverity.WARNING,
            message = message(),
        )

    private fun ReadItsoShellResult.message() =
        when (this) {
            ReadItsoShellResult.InvalidDirectory -> {
                UiText.Resource(Res.string.msg_invalid_directory)
            }
            ReadItsoShellResult.InvalidShellEnvironment -> {
                UiText.Resource(Res.string.msg_invalid_shell)
            }
            ReadItsoShellResult.NoItsoApplication -> {
                UiText.Resource(Res.string.msg_no_itso_application)
            }
            is ReadItsoShellResult.ReadSectorFailed -> {
                UiText.Resource(Res.string.msg_sector_failed, listOf(sectorNumber))
            }
            is ReadItsoShellResult.Success -> {
                UiText.Resource(Res.string.msg_itso_read)
            }
            ReadItsoShellResult.NotConnected -> {
                UiText.Resource(Res.string.msg_not_connected)
            }
        }

    fun ReadStoredApduListResult.messageContent(): MessageContent? =
        when (this) {
            is ReadStoredApduListResult.Success -> {
                null
            }
            is ReadStoredApduListResult.Failure -> {
                MessageContent(
                    severity = MessageSeverity.WARNING,
                    message = UiText.Resource(Res.string.msg_stored_apdus_failed),
                )
            }
        }

    private fun StatusWord.failureMessage(operation: StringResource): MessageContent =
        if (this is StatusWord.Unknown) {
            MessageContent(
                severity = MessageSeverity.ERROR,
                message = UiText.Resource(Res.string.msg_unknown_status, listOf(this.sw.toHexString().takeLast(4))),
            )
        } else {
            MessageContent(
                severity = MessageSeverity.ERROR,
                message =
                    UiText.Resource(
                        Res.string.msg_status_failure,
                        listOf(UiText.Resource(operation), this.sw.toHexString().takeLast(4)),
                    ),
            )
        }

    private fun notConnected() =
        MessageContent(
            severity = MessageSeverity.WARNING,
            message = UiText.Resource(Res.string.msg_not_connected),
        )
}

internal fun KardReaderUiState.showMessage(
    id: MessageId,
    messageContent: MessageContent?,
): KardReaderUiState =
    if (messageContent == null) {
        this
    } else {
        copy(
            messages = (messages + UserMessage(id, messageContent.severity, messageContent.message)).toPersistentList(),
        )
    }

internal fun KardReaderUiState.dismissMessage(index: Int): KardReaderUiState =
    if (index < 0) {
        this
    } else {
        copy(messages = messages.removingAt(index).toPersistentList())
    }

internal fun KardReaderUiState.dismissAllMessages(): KardReaderUiState = copy(messages = persistentListOf())
