package io.github.stuartyboarder.kardworkbench.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.LogSink
import io.github.stuartyboarder.kardworkbench.emv.api.PanMasker
import java.util.concurrent.ConcurrentHashMap

internal class CardLogAdapter(
    private val enabledItems: ConcurrentHashMap<LogItem, Boolean> = ConcurrentHashMap(CardLog.DEFAULT_LOG_SETTINGS),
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
        val processed = if (enabledItems[LogItem.PAN] == false) lines.map(PanMasker::mask) else lines
        sink.logAll(if (appendBlankLine) processed + "" else processed)
    }
}
