package io.github.stuartyboarder.kardworkbench.app.common

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class KardReaderReducerTest {
    @Test
    fun `open and dismiss about updates visibility`() {
        // given
        val initial = KardReaderUiState()

        // when
        val opened = initial.reduce(KardReaderIntent.OpenAbout, emptyList())
        val dismissed = opened.reduce(KardReaderIntent.DismissAbout, emptyList())

        // then
        opened.isAboutVisible shouldBe true
        dismissed.isAboutVisible shouldBe false
    }

    @Test
    fun `switching reader mode clears the card details`() {
        // given
        val initial = KardReaderUiState(itsoShellResult = successfulItsoRead())

        // when
        val switched = initial.reduce(KardReaderIntent.SetSimulator(true), emptyList())

        // then
        switched.itsoShellResult shouldBe null
    }

    @Test
    fun `reselecting the current reader mode keeps the card details`() {
        // given
        val initial = KardReaderUiState(itsoShellResult = successfulItsoRead())

        // when
        val unchanged = initial.reduce(KardReaderIntent.SetSimulator(false), emptyList())

        // then
        unchanged shouldBe initial
    }
}
