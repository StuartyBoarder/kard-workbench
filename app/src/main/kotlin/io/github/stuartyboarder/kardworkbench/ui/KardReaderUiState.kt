package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult

enum class ApduField { CLA, INS, P1, P2, DATA, LE }

enum class QuickFieldId {
    FID_SELECT,
    P1P2,
    QUICK_LE,
    RECORD,
    SFI,
    BINARY_FILE_ID,
    RECORD_FILE_ID,
    RECORD_FILE_SFI,
}

/** Single immutable snapshot of everything the view renders. */
data class KardReaderUiState(
    val readerMode: ReaderMode = ReaderMode.SIMULATED,
    val readers: List<String> = emptyList(),
    val selectedReaderName: String = "",
    val cla: String = "",
    val ins: String = "",
    val p1: String = "",
    val p2: String = "",
    val data: String = "",
    val le: String = "",
    val storedApduNames: List<String> = emptyList(),
    val selectedStoredApdu: String = "",
    val fidSelect: String = "0006",
    val p1p2: String = "0000",
    val quickLe: String = "00",
    val record: String = "1",
    val sfi: String = "0",
    val binaryFileId: String = "0006",
    val recordFileId: String = "0000",
    val recordFileSfi: String = "0",
    val scriptFile: String = "",
    val scriptLine: String = "",
    val itsoShellResult: ReadItsoShellResult.Success? = null,
    val logMessages: List<String> = emptyList(),
    val logSettings: Map<LogItem, Boolean> = CardLog.DEFAULT_LOG_SETTINGS,
    val errorMessage: String? = null,
    val isAboutVisible: Boolean = false,
    val isBusy: Boolean = false,
)
