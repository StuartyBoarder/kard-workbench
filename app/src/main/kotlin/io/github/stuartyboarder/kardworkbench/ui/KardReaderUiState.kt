package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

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
    val readerState: ReaderState = ReaderState(),
    val apduState: ApduState = ApduState(),
    val selectFileState: SelectFileState = SelectFileState(),
    val readBinaryState: ReadBinaryState = ReadBinaryState(),
    val readRecordState: ReadRecordState = ReadRecordState(),
    val readFileState: ReadFileState = ReadFileState(),
    val scriptState: ScriptState = ScriptState(),
    val itsoShellResult: ReadItsoShellResult.Success? = null,
    val emvCardResult: ReadEmvCardResult.Success? = null,
    val logMessages: PersistentList<String> = persistentListOf(),
    val logSettings: Map<LogItem, Boolean> = CardLog.DEFAULT_LOG_SETTINGS,
    val messages: PersistentList<UserMessage> = persistentListOf(),
    val isAboutVisible: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val isBusy: Boolean = false,
)

data class ReaderState(
    val mode: ReaderMode = ReaderMode.SIMULATED,
    val readers: List<String> = emptyList(),
    val selectedName: String = "",
)

data class ApduState(
    val storedApduNames: List<String> = emptyList(),
    val selectedStoredApdu: String = "",
    val cla: String = "",
    val ins: String = "",
    val p1: String = "",
    val p2: String = "",
    val data: String = "",
    val le: String = "",
)

data class SelectFileState(
    val fid: String = "0006",
)

data class ReadBinaryState(
    val p1p2: String = "0000",
    val le: String = "00",
)

data class ReadRecordState(
    val record: String = "1",
    val sfi: String = "0",
)

data class ReadFileState(
    val binaryFileId: String = "0006",
    val recordFileId: String = "0000",
    val recordFileSfi: String = "0",
)

data class ScriptState(
    val file: String = "",
    val line: String = "",
) {
    val isLoaded: Boolean
        get() = file.isNotBlank()
}
