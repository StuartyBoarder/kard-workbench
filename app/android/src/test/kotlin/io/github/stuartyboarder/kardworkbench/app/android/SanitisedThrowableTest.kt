package io.github.stuartyboarder.kardworkbench.app.android

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import org.junit.jupiter.api.Test

class SanitisedThrowableTest {
    @Test
    fun `drops messages from the whole cause chain`() {
        val pan = "4111111111111111"
        val error = IllegalStateException("card $pan", IllegalArgumentException("apdu $pan"))

        error.withoutMessages().stackTraceToString() shouldNotContain pan
    }

    @Test
    fun `keeps types and stack traces`() {
        val cause = IllegalArgumentException("secret")
        val error = IllegalStateException("secret", cause)

        val safe = error.withoutMessages()

        safe.message shouldBe IllegalStateException::class.java.name
        safe.stackTrace.toList() shouldBe error.stackTrace.toList()
        safe.cause?.message shouldBe IllegalArgumentException::class.java.name
    }
}
