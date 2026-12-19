package io.github.stuartyboarder.kardworkbench.script.internal

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ScriptStep {
    val label: String?

    @Serializable
    @SerialName("apdu")
    data class Apdu(
        val cla: String,
        val ins: String,
        val p1: String,
        val p2: String,
        val data: String? = null,
        val le: String? = null,
        override val label: String? = null,
    ) : ScriptStep

    @Serializable
    @SerialName("reset")
    data class Reset(
        override val label: String? = null,
    ) : ScriptStep

    @Serializable
    @SerialName("readRecords")
    data class ReadRecords(
        val fid: String? = null,
        val sfi: Int? = null,
        override val label: String? = null,
    ) : ScriptStep

    @Serializable
    @SerialName("readBinary")
    data class ReadBinary(
        val fid: String,
        override val label: String? = null,
    ) : ScriptStep
}
