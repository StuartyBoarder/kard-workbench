package io.github.stuartyboarder.kardworkbench.app.common

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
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

enum class MessageSeverity(
    val badge: String,
    val title: String,
) {
    INFO("I", "Info"),
    WARNING("W", "Warning"),
    ERROR("!", "Error"),
}

/** Stable identity for a user message, used to replace repeats and dismiss it. */
enum class MessageId(
    val description: String,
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
    READ_CARD("read the card"),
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

    private const val NOT_CONNECTED = "Not connected to reader, connect and try again."

    fun MessageId.genericFailure(): MessageContent =
        MessageContent(
            severity = MessageSeverity.ERROR,
            message = "Could not $description. $SEE_LOG",
        )

    fun LoadScriptResult.messageContent(filename: String): MessageContent =
        when (this) {
            LoadScriptResult.Success -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    message = "Script file $filename loaded.",
                )
            }
            is LoadScriptResult.Failure -> {
                MessageContent(
                    severity = MessageSeverity.ERROR,
                    message = "Failed to load script file $filename, ${this.error}",
                )
            }
            is LoadScriptResult.InvalidScript -> {
                MessageContent(
                    severity = MessageSeverity.ERROR,
                    message = "Script file $filename is not a valid script, $error",
                )
            }
        }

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
                    message = "The script stopped at ${failedStep.line}. $SEE_LOG",
                )
            }
        }

    fun SendApduResult.messageContent(): MessageContent? =
        when (this) {
            is SendApduResult.Success -> null
            is SendApduResult.Failure -> statusWord.failureMessage("send the APDU")
            SendApduResult.NotConnected -> notConnected()
        }

    fun SelectResult.messageContent(): MessageContent =
        when (this) {
            is SelectResult.Success -> {
                MessageContent(
                    severity = MessageSeverity.INFO,
                    message = "File selected.",
                )
            }
            is SelectResult.FileNotFound -> {
                MessageContent(
                    severity = MessageSeverity.WARNING,
                    message = "The selected file was not found on the card. Check the file ID and try again.",
                )
            }
            is SelectResult.Failure -> {
                status.failureMessage("select the file")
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
                            "The binary file read stopped before the end of the file. " +
                                "The data may be incomplete.",
                    )
                } else {
                    MessageContent(
                        severity = MessageSeverity.INFO,
                        message = "Binary data read successfully.",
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
                status.failureMessage("read binary data")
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
                    message = "Record read successfully.",
                )
            }
            is ReadRecordResult.Failure -> {
                status.failureMessage("read the record")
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
                    message = "Records read successfully.",
                )
            }
            is ReadRecordsResult.FileNotFound -> {
                MessageContent(
                    severity = MessageSeverity.WARNING,
                    message = "The requested file was not found on the card. Check the file ID and try again.",
                )
            }
            is ReadRecordsResult.Failure -> {
                status.failureMessage("read the records")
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
                    "Could not reach the smart card service. " +
                        "Check that PC/SC (pcscd on Linux) is running, then refresh the reader list.",
                )
            }
            ReaderListResult.NfcDisabled -> {
                readersUnavailable(
                    "NFC is turned off. Turn it on in your device settings, then refresh the reader list.",
                )
            }
            ReaderListResult.NfcNotSupported -> {
                readersUnavailable(
                    "This device does not support NFC. Turn on the Simulator switch to try the app.",
                )
            }
        }

    private fun readersUnavailable(message: String) = MessageContent(MessageSeverity.ERROR, message)

    fun readCardFailure() =
        MessageContent(
            severity = MessageSeverity.WARNING,
            message = "Card could not be read, it does not appear to be a valid ITSO shell or EMV card",
        )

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
            ReadItsoShellResult.InvalidDirectory -> "Card contains an invalid ITSO directory."
            ReadItsoShellResult.InvalidShellEnvironment -> "Card contains an invalid ITSO shell environment."
            ReadItsoShellResult.NoItsoApplication -> "Card does not contain an ITSO application."
            is ReadItsoShellResult.ReadSectorFailed -> "Reading sector $sectorNumber failed."
            is ReadItsoShellResult.Success -> "ITSO shell read successfully."
            ReadItsoShellResult.NotConnected -> NOT_CONNECTED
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

    private fun StatusWord.failureMessage(operation: String): MessageContent =
        if (this is StatusWord.Unknown) {
            MessageContent(
                severity = MessageSeverity.ERROR,
                message = "The card returned an unrecognised status word 0x${this.sw.toHexString().takeLast(4)}.",
            )
        } else {
            MessageContent(
                severity = MessageSeverity.ERROR,
                message = "Could not $operation: the card returned status 0x${this.sw.toHexString().takeLast(4)}.",
            )
        }

    private fun notConnected() =
        MessageContent(
            severity = MessageSeverity.WARNING,
            message = NOT_CONNECTED,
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
