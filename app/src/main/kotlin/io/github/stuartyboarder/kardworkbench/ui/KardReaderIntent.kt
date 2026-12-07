package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.ReaderMode

/**
 * One entry per user interaction, handled by [KardReaderViewModel].
 *
 * Intents are split into [Action]s that run an operation and reduce the resulting
 * [ActionResult], and [Update]s that only change [KardReaderUiState]. Keeping the two
 * groups sealed lets the dispatchers stay exhaustive, so a new intent is a compile
 * error until it is handled.
 */
sealed interface KardReaderIntent {
    /** Runs a side effect against the reader, then reduces the resulting [ActionResult]. */
    sealed interface Action : KardReaderIntent

    /** Changes UI state without touching the reader. */
    sealed interface Update : KardReaderIntent

    data object RefreshReaders : Action

    data class LoadScript(
        val path: String,
    ) : Action

    data object Connect : Action

    data object SendApdu : Action

    data object RunScript : Action

    data object StepScript : Action

    data object ClearLog : Action

    data object SelectFile : Action

    data object ReadBinary : Action

    data object ReadRecord : Action

    data object ReadBinaryFile : Action

    data object ReadRecordFile : Action

    data object ReadShellCmd2 : Action

    data object ReadShellCmd7 : Action

    data object ReadEmvCard : Action

    data class SetReaderMode(
        val mode: ReaderMode,
    ) : Update

    data class SelectReader(
        val name: String,
    ) : Update

    data class SetApduField(
        val field: ApduField,
        val value: String,
    ) : Update

    data class SetQuickField(
        val field: QuickFieldId,
        val value: String,
    ) : Update

    data class ApplyStoredApdu(
        val name: String,
    ) : Update

    data class SetLogSetting(
        val item: LogItem,
        val enabled: Boolean,
    ) : Update

    data class DismissMessage(
        val message: UserMessage,
    ) : Update

    data object DismissAllMessages : Update

    data object OpenAbout : Update

    data object DismissAbout : Update
}
