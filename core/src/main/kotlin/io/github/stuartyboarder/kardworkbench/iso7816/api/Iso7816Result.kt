package io.github.stuartyboarder.kardworkbench.iso7816.api

import io.github.stuartyboarder.kardworkbench.api.types.StatusWord

sealed interface SendApduResult {
    data class Success(
        val statusWord: StatusWord,
    ) : SendApduResult

    data class Failure(
        val status: StatusWord,
    ) : SendApduResult
}

sealed interface SelectResult {
    data object Success : SelectResult

    data object FileNotFound : SelectResult

    data class Failure(
        val status: StatusWord,
    ) : SelectResult
}

sealed interface ReadBinaryResult {
    data class Success(
        val data: String,
        val truncated: Boolean = false,
    ) : ReadBinaryResult

    data object FileNotFound : ReadBinaryResult

    data class Failure(
        val status: StatusWord,
    ) : ReadBinaryResult
}

sealed interface ReadRecordResult {
    data class Success(
        val data: String,
    ) : ReadRecordResult

    data class Failure(
        val status: StatusWord,
    ) : ReadRecordResult
}

sealed interface ReadRecordsResult {
    data class Success(
        val records: List<String>,
    ) : ReadRecordsResult

    data object FileNotFound : ReadRecordsResult

    data class Failure(
        val status: StatusWord,
    ) : ReadRecordsResult
}
