package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import kotlinx.io.bytestring.ByteString

internal data class APDUResponse(
    val hexSw: String,
    val status: StatusWord,
    val data: ByteString,
) {
    val isSuccess: Boolean
        get() = status.isSuccess

    val isError: Boolean
        get() = !isSuccess
}
