package io.github.stuartyboarder.kardworkbench.iso7816.api

import io.github.stuartyboarder.kardworkbench.api.types.StatusWord

sealed interface SendApduResult {
    data class Success(
        val statusWord: StatusWord,
        val data: String,
    ) : SendApduResult

    data class Failure(
        val statusWord: StatusWord,
    ) : SendApduResult

    data object NotConnected : SendApduResult
}

sealed interface SelectResult {
    data object Success : SelectResult

    data object FileNotFound : SelectResult

    data class Failure(
        val status: StatusWord,
    ) : SelectResult

    data object NotConnected : SelectResult
}

sealed interface ReadBinaryResult {
    data class Success(
        val data: String,
        val truncated: Boolean = false,
        val stoppedBy: StatusWord? = null,
    ) : ReadBinaryResult

    data object FileNotFound : ReadBinaryResult

    data class Failure(
        val status: StatusWord,
    ) : ReadBinaryResult

    data object NotConnected : ReadBinaryResult
}

sealed interface ReadRecordResult {
    data class Success(
        val data: String,
    ) : ReadRecordResult

    data class Failure(
        val status: StatusWord,
    ) : ReadRecordResult

    data object NotConnected : ReadRecordResult
}

sealed interface ReadRecordsResult {
    data class Success(
        val records: List<RecordData>,
    ) : ReadRecordsResult

    data object FileNotFound : ReadRecordsResult

    data class Failure(
        val status: StatusWord,
    ) : ReadRecordsResult

    data object NotConnected : ReadRecordsResult
}

sealed interface RecordData {
    data class Visible(
        val data: String,
    ) : RecordData {
        override fun toString(): String = data
    }

    data object Hidden : RecordData
}
