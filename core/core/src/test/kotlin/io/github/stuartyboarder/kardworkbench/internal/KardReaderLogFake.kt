package io.github.stuartyboarder.kardworkbench.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.LogSink

class KardReaderLogFake : CardLog {
    val lines = mutableListOf<String>()

    override fun setSink(sink: LogSink) = Unit

    override fun setEnabled(
        item: LogItem,
        enabled: Boolean,
    ) = Unit

    override fun log(block: CardLog.LogBuilder.() -> Unit) {
        lines.addAll(CardLog.LogBuilder().apply(block).lines)
    }

    override fun logIf(
        item: LogItem,
        block: CardLog.LogBuilder.() -> Unit,
    ) = Unit

    override fun logIfNoBlank(
        item: LogItem,
        block: CardLog.LogBuilder.() -> Unit,
    ) = Unit
}
