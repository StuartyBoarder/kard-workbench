package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.api.LogItem

/** One entry per user interaction, handled by [KardReaderViewModel]. */
sealed interface KardReaderIntent {
    data object RefreshReaders : KardReaderIntent

    data class SelectReader(
        val name: String,
    ) : KardReaderIntent

    data class SetApduField(
        val field: ApduField,
        val value: String,
    ) : KardReaderIntent

    data class SetQuickField(
        val field: QuickFieldId,
        val value: String,
    ) : KardReaderIntent

    data class ApplyStoredApdu(
        val name: String,
    ) : KardReaderIntent

    data class SetLogSetting(
        val item: LogItem,
        val enabled: Boolean,
    ) : KardReaderIntent

    data class LoadScript(
        val path: String,
    ) : KardReaderIntent

    data object DismissError : KardReaderIntent

    data object OpenAbout : KardReaderIntent

    data object DismissAbout : KardReaderIntent

    data object Connect : KardReaderIntent

    data object SendApdu : KardReaderIntent

    data object RunScript : KardReaderIntent

    data object StepScript : KardReaderIntent

    data object ClearLog : KardReaderIntent

    data object SelectFile : KardReaderIntent

    data object ReadBinary : KardReaderIntent

    data object ReadRecord : KardReaderIntent

    data object ReadBinaryFile : KardReaderIntent

    data object ReadRecordFile : KardReaderIntent

    data object ReadShellCmd2 : KardReaderIntent

    data object ReadShellCmd7 : KardReaderIntent

    data object ReadEmvCard : KardReaderIntent
}
