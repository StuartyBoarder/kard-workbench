package io.github.stuartyboarder.kardworkbench.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.LogSink

internal class CardLogAdapter(
    private val enabledItems: MutableMap<LogItem, Boolean> = CardLog.DEFAULT_LOG_SETTINGS.toMutableMap(),
) : CardLog {
    private var sink: LogSink = LogSink {}

    override fun setSink(sink: LogSink) {
        this.sink = sink
    }

    override fun setEnabled(
        item: LogItem,
        enabled: Boolean,
    ) {
        enabledItems[item] = enabled
    }

    fun log(message: String) = log { line(message) }

    override fun log(block: CardLog.LogBuilder.() -> Unit) =
        emit(appendBlankLine = true, lines = CardLog.LogBuilder().apply(block).lines)

    override fun logIf(
        item: LogItem,
        block: CardLog.LogBuilder.() -> Unit,
    ) {
        if (enabledItems[item] == true) {
            log(block)
        }
    }

    override fun logIfNoBlank(
        item: LogItem,
        block: CardLog.LogBuilder.() -> Unit,
    ) {
        if (enabledItems[item] == true) {
            emit(appendBlankLine = false, lines = CardLog.LogBuilder().apply(block).lines)
        }
    }

    private fun emit(
        appendBlankLine: Boolean,
        lines: List<String>,
    ) {
        val output = if (appendBlankLine) lines + "" else lines
        output.forEach(sink::log)
    }
}
