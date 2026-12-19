package io.github.stuartyboarder.kardworkbench.app.common

import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.ReaderMode

/**
 * One entry per user interaction, handled by [io.github.stuartyboarder.kardworkbench.ui.KardReaderViewModel].
 *
 * Intents are split into [Action]s that run an operation and reduce the resulting
 * [io.github.stuartyboarder.kardworkbench.ui.ActionResult], and [Update]s that only change [KardReaderUiState]. Keeping the two
 * groups sealed lets the dispatchers stay exhaustive, so a new intent is a compile
 * error until it is handled.
 */
sealed interface KardReaderIntent {
    /** Runs a side effect against the reader, then reduces the resulting [io.github.stuartyboarder.kardworkbench.ui.ActionResult]. */
    sealed interface Action : KardReaderIntent

    /** Changes UI state without touching the reader. */
    sealed interface Update : KardReaderIntent

    /** [Action]s that run or step a loaded APDU script. */
    sealed interface ScriptAction : Action

    /** [Action]s that manage the reader connection. */
    sealed interface ReaderAction : Action

    /** [Action]s that send ISO 7816 commands to the card. */
    sealed interface IsoAction : Action

    /** [Action]s that read ITSO shell data. */
    sealed interface ItsoAction : Action

    /** [Action]s that read EMV card data. */
    sealed interface EmvAction : Action

    data object RefreshReaders : ReaderAction

    data class LoadScript(
        val path: String,
    ) : ScriptAction

    data object Connect : ReaderAction

    data object SendApdu : IsoAction

    data object RunScript : ScriptAction

    data object StepScript : ScriptAction

    data object ClearLog : Action

    data object SelectFile : IsoAction

    data object ReadBinary : IsoAction

    data object ReadRecord : IsoAction

    data object ReadBinaryFile : IsoAction

    data object ReadRecordFile : IsoAction

    data object ReadShellCmd2 : ItsoAction

    data object ReadShellCmd7 : ItsoAction

    data object ReadEmvCard : EmvAction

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
        val index: Int,
    ) : Update

    data object DismissAllMessages : Update

    data object OpenAbout : Update

    data object DismissAbout : Update

    data object ToggleTheme : Update
}
