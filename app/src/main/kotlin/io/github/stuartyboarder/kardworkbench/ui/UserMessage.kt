package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.ui.graphics.Color
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadBinaryResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordsResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SelectResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SendApduResult
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.ui.storedapdu.ReadStoredApduListResult
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList

enum class MessageSeverity(
    val color: Color,
    val badge: String,
    val title: String,
) {
    INFO(Palette.PrimaryDeep, "I", "Info"),
    WARNING(Palette.Warning, "W", "Warning"),
    ERROR(Palette.Error, "!", "Error"),
}

/** Stable identity for a user message, used to replace repeats and dismiss it. */
enum class MessageId(
    internal val description: String,
) {
    REFRESH_READERS("load the reader list"),
    CONNECT_READER("connect to the reader"),
    SEND_APDU("send the APDU"),
    SELECT_FILE("select the file"),
    READ_BINARY("read the binary data"),
    READ_RECORD("read the record"),
    READ_BINARY_FILE("read the binary file"),
    READ_RECORD_FILE("read the records"),
    READ_EMV_CARD("read the EMV card"),
    READ_ITSO_SHELL("read the ITSO shell"),
    LOAD_SCRIPT("load the script"),
    RUN_SCRIPT("run the script"),
    STEP_SCRIPT("step through the script"),
    CLEAR_LOG("clear the log"),
    STORED_APDUS("load the stored APDUs"),
}

/** One message shown to the user, with no raw exception or technical detail. */
data class UserMessage(
    val id: MessageId,
    val severity: MessageSeverity,
    val message: String,
)

data class MessageContent(
    val severity: MessageSeverity,
    val message: String,
)

internal object UserMessages {
    private const val SEE_LOG = "See the live log for details."

    fun MessageId.genericFailure(): MessageContent =
        MessageContent(
            severity = MessageSeverity.ERROR,
            message = "Could not $description. ${SEE_LOG}",
        )

    fun CardConnectionResult.messageContent(readerName: String): MessageContent =
        when (this) {
            is CardConnectionResult.Connected -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    message = "Connected to card reader $readerName.",
                )
            }
            is CardConnectionResult.NoCardPresent -> {
                MessageContent(
                    severity = MessageSeverity.WARNING,
                    message = "No card was detected on $readerName. Insert a card and try again.",
                )
            }
        }

    fun SendApduResult.messageContent(): MessageContent? =
        when (this) {
            is SendApduResult.Success -> {
                null
            }
            is SendApduResult.Failure -> {
                status.messageContent()
            }
        }

    fun SelectResult.messageContent(): MessageContent =
        when (this) {
            is SelectResult.Success -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    // TODO wire in select FID
                    message = "File TODO selected.",
                )
            }
            is SelectResult.FileNotFound -> {
                MessageContent(
                    severity = MessageSeverity.WARNING,
                    message = "The selected file was not found on the card. Check the file ID and try again.",
                )
            }
            is SelectResult.Failure -> {
                status.messageContent()
            }
        }

    fun ReadBinaryResult.messageContent(): MessageContent =
        when (this) {
            is ReadBinaryResult.Success -> {
                if (this.truncated) {
                    MessageContent(
                        severity = MessageSeverity.WARNING,
                        message =
                            "The binary file read stopped before the end of the file. " +
                                "The data may be incomplete.",
                    )
                } else {
                    MessageContent(
                        severity = MessageSeverity.INFO,
                        // TODO wire in select FID
                        message = "File TODO read successfully.",
                    )
                }
            }
            is ReadBinaryResult.FileNotFound -> {
                MessageContent(
                    severity = MessageSeverity.WARNING,
                    message = "The requested file was not found on the card. Check the file ID and try again.",
                )
            }
            is ReadBinaryResult.Failure -> {
                status.messageContent()
            }
        }

    fun ReadRecordResult.messageContent(): MessageContent =
        when (this) {
            is ReadRecordResult.Success -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    // TODO wire in select FID
                    message = "File TODO read successfully.",
                )
            }
            is ReadRecordResult.Failure -> {
                status.messageContent()
            }
        }

    fun ReadRecordsResult.messageContent(): MessageContent =
        when (this) {
            is ReadRecordsResult.Success -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    // TODO wire in select FID
                    message = "File TODO read successfully.",
                )
            }
            is ReadRecordsResult.FileNotFound -> {
                MessageContent(
                    severity = MessageSeverity.WARNING,
                    message = "The requested file was not found on the card. Check the file ID and try again.",
                )
            }
            is ReadRecordsResult.Failure -> {
                status.messageContent()
            }
        }

    fun ReadEmvCardResult.messageContent(): MessageContent =
        when (this) {
            is ReadEmvCardResult.Success -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    message = "EMV card read successfully.",
                )
            }
            is ReadEmvCardResult.Failure -> {
                MessageContent(
                    severity = MessageSeverity.ERROR,
                    message = "Could not read the EMV card. Make sure it is a supported payment card and try again.",
                )
            }
        }

    fun ReadItsoShellResult.messageContent(): MessageContent =
        when (this) {
            is ReadItsoShellResult.Success -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    message = "ITSO shell read successfully.",
                )
            }
            ReadItsoShellResult.NoItsoApplication -> {
                MessageContent(
                    severity = MessageSeverity.WARNING,
                    message = "This card does not contain an ITSO application.",
                )
            }
            ReadItsoShellResult.Failure -> {
                // TODO return richer ITSO errors
                MessageContent(
                    severity = MessageSeverity.ERROR,
                    message = "Could not read the ITSO card. $SEE_LOG",
                )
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
                    message = "Stored APDUs could not be loaded. Check ~/.kardworkbench/apdu.json and restart the app.",
                )
            }
        }

    private fun StatusWord.messageContent(): MessageContent =
        if (this is StatusWord.Unknown) {
            MessageContent(
                severity = MessageSeverity.ERROR,
                message = "The card returned an unrecognised status word 0x${this.sw.toHexString().takeLast(4)}.",
            )
        } else if (!isSuccess) {
            MessageContent(
                severity = MessageSeverity.ERROR,
                message = "The card returned an error status $this.",
            )
        } else {
            MessageContent(
                severity = MessageSeverity.INFO,
                message = "The card returned a success status $this.",
            )
        }
}

private const val MAX_MESSAGES = 5

internal fun KardReaderUiState.showMessage(
    id: MessageId,
    messageContent: MessageContent?,
) = if (messageContent ==
    null
) {
    this
} else {
    copy(messages = this.messages.mergedWith(UserMessage(id, messageContent.severity, messageContent.message)))
}

internal fun KardReaderUiState.dismissMessage(id: MessageId): KardReaderUiState =
    copy(messages = messages.filterNot { it.id == id }.toPersistentList())

private fun PersistentList<UserMessage>.mergedWith(incoming: UserMessage): PersistentList<UserMessage> =
    (filterNot { it.id == incoming.id } + incoming)
        .takeLast(MAX_MESSAGES)
        .toPersistentList()
