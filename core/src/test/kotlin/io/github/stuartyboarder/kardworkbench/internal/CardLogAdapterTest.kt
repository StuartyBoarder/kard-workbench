package io.github.stuartyboarder.kardworkbench.internal

import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.LogSink
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class CardLogAdapterTest {
    @Test
    fun `unconditional logging emits each line and a trailing blank line`() {
        val log = CardLogAdapter()
        val received = mutableListOf<String>()
        log.setSink { received.add(it) }

        log.log {
            line("hello")
            line("world")
        }

        received shouldBe listOf("hello", "world", "")
    }

    @Test
    fun `conditional logging respects enabled items and blank-line policy`() {
        val log = CardLogAdapter()
        val received = mutableListOf<String>()
        log.setSink { received.add(it) }
        log.setEnabled(LogItem.EMV, false)

        log.logIf(LogItem.EMV) { line("hidden") }
        log.logIfNoBlank(LogItem.EMV) { line("also hidden") }
        log.setEnabled(LogItem.EMV, true)
        log.logIfNoBlank(LogItem.EMV) { line("first") }
        log.logIf(LogItem.EMV) {
            line("second")
            line("third")
        }

        received shouldBe listOf("first", "second", "third", "")
    }

    @Test
    fun `disabled conditional blocks are not evaluated`() {
        val log = CardLogAdapter()
        val received = mutableListOf<String>()
        log.setSink { received.add(it) }
        log.setEnabled(LogItem.ATR, false)
        var evaluated = false

        log.logIf(LogItem.ATR) {
            evaluated = true
            line("hidden")
        }

        evaluated shouldBe false
        received shouldBe emptyList()
    }

    @Test
    fun `sink receives each formatted log line`() {
        val log = CardLogAdapter()
        val received = mutableListOf<String>()
        log.setSink { received.add(it) }

        log.log {
            line("first")
            line(42)
        }

        received shouldBe listOf("first", "42", "")
    }

    @Test
    fun `a multi-line block reaches the sink as one batch`() {
        val log = CardLogAdapter()
        val batches = mutableListOf<List<String>>()
        log.setSink(
            object : LogSink {
                override fun log(message: String) {
                    error("expected a batch")
                }

                override fun logAll(messages: List<String>) {
                    batches.add(messages)
                }
            },
        )

        log.log {
            line("hello")
            line("world")
        }

        batches shouldBe listOf(listOf("hello", "world", ""))
    }

    @Test
    fun `logging before a sink is installed is ignored`() {
        val log = CardLogAdapter()

        shouldNotThrowAny { log.log { line("ignored") } }
    }
}
