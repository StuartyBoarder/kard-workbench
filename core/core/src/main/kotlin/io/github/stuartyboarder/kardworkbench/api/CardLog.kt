package io.github.stuartyboarder.kardworkbench.api

import io.github.stuartyboarder.kardworkbench.internal.CardLogAdapter

enum class LogItem {
    COMMENTS,
    ATR,
    APDU,
    EMV,
    ITSO,
    PAN,
}

fun interface LogSink {
    fun log(message: String)

    /** Receives the lines of one log block together, so a sink can apply them in one update. */
    fun logAll(messages: List<String>) {
        messages.forEach(::log)
    }
}

fun CardLog(): CardLog = CardLogAdapter()

interface CardLog {
    fun setSink(sink: LogSink)

    fun setEnabled(
        item: LogItem,
        enabled: Boolean,
    )

    fun log(block: LogBuilder.() -> Unit)

    fun logIf(
        item: LogItem,
        block: LogBuilder.() -> Unit,
    )

    fun logIfNoBlank(
        item: LogItem,
        block: LogBuilder.() -> Unit,
    )

    class LogBuilder {
        val lines: List<String>
            field = mutableListOf<String>()

        fun line(value: Any?) {
            lines.add(value.toString())
        }

        fun addAll(values: Iterable<Any?>) {
            values.forEach(::line)
        }
    }

    companion object {
        val DEFAULT_LOG_SETTINGS =
            mapOf(
                LogItem.COMMENTS to true,
                LogItem.ATR to true,
                LogItem.APDU to true,
                LogItem.EMV to false,
                LogItem.ITSO to false,
                LogItem.PAN to false,
            )
    }
}
