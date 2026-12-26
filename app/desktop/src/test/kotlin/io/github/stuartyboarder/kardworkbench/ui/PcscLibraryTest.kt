package io.github.stuartyboarder.kardworkbench.ui

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PcscLibraryTest {
    @Test
    fun `uses the system PCSC framework on macOS`() {
        pcscLibraryPath("Mac OS X") shouldBe "/System/Library/Frameworks/PCSC.framework/Versions/Current/PCSC"
    }

    @Test
    fun `leaves library resolution to the JRE on Linux`() {
        pcscLibraryPath("Linux").shouldBeNull()
    }

    @Test
    fun `leaves library resolution to the JRE on Windows`() {
        pcscLibraryPath("Windows 11").shouldBeNull()
    }
}
