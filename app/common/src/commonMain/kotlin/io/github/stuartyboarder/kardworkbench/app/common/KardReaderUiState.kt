package io.github.stuartyboarder.kardworkbench.app.common

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

/** [maxLength] is the number of characters the field accepts, or null if unlimited. */
enum class ApduField(
    val maxLength: Int? = null,
) {
    CLA(2),
    INS(2),
    P1(2),
    P2(2),
    DATA,
    LE(2),
}

enum class QuickFieldId(
    val maxLength: Int,
) {
    SELECT_FID(4),
    BINARY_P1P2(4),
    BINARY_LE(2),
    RECORD_NUM(3),
    RECORD_SFI(2),
    READ_FILE_FID(4),
    READ_FILE_SFI(2),
}

enum class ThemeMode {
    DARK,
    LIGHT,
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
    val pendingActions: Int = 0,
) {
    val isBusy: Boolean
        get() = pendingActions > 0
}

data class ReaderState(
    val isSimulator: Boolean = false,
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
    val fileId: String = "0000",
    val sfi: String = "0",
)

data class ScriptState(
    val file: String = "",
    val line: String = "",
) {
    val isLoaded: Boolean
        get() = file.isNotBlank()
}
