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
}
