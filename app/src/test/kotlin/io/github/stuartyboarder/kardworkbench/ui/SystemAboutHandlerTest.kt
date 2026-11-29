package io.github.stuartyboarder.kardworkbench.ui

import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.awt.desktop.AboutEvent
import java.awt.desktop.AboutHandler

class SystemAboutHandlerTest {
    @Test
    fun `routes the native about action to the supplied callback`() {
        // given
        val host = FakeAboutHandlerHost()
        var aboutRequests = 0
        val registration = installSystemAboutHandler(host) { aboutRequests++ }

        // when
        host.triggerAbout()

        // then
        aboutRequests shouldBe 1
        registration?.close()
    }

    @Test
    fun `clears the native about handler when disposed`() {
        // given
        val host = FakeAboutHandlerHost()
        val registration = installSystemAboutHandler(host) {}

        // when
        registration?.close()

        // then
        host.handler.shouldBeNull()
    }

    @Test
    fun `does not install a handler when the platform has no about action`() {
        // given
        val host = FakeAboutHandlerHost(supported = false)

        // when
        val registration = installSystemAboutHandler(host) {}

        // then
        registration.shouldBeNull()
        host.handler.shouldBeNull()
        host.wasHandlerSet.shouldBeFalse()
    }

    private class FakeAboutHandlerHost(
        private val supported: Boolean = true,
    ) : AboutHandlerHost {
        var handler: AboutHandler? = null
            private set
        var wasHandlerSet: Boolean = false
            private set

        override fun isAboutSupported(): Boolean = supported

        override fun setAboutHandler(handler: AboutHandler?) {
            wasHandlerSet = true
            this.handler = handler
        }

        fun triggerAbout() {
            handler?.handleAbout(AboutEvent())
        }
    }
}
