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

    private fun reduce(update: KardReaderIntent.Update) = KardReaderUiState().reduce(update, emptyList())

    @Test
    fun `caps single-byte APDU fields at two characters`() {
        // when
        val state = reduce(KardReaderIntent.SetApduField(ApduField.CLA, "80AF"))

        // then
        state.apduState.cla shouldBe "80"
    }

    @Test
    fun `leaves APDU data uncapped`() {
        // given
        val data = "A0000002164954534F2D31"

        // when
        val state = reduce(KardReaderIntent.SetApduField(ApduField.DATA, data))

        // then
        state.apduState.data shouldBe data
    }

    @Test
    fun `caps a FID at four characters`() {
        // when
        val state = reduce(KardReaderIntent.SetQuickField(QuickFieldId.SELECT_FID, "3F0001"))

        // then
        state.selectFileState.fid shouldBe "3F00"
    }

    @Test
    fun `caps a record number at three digits`() {
        // when
        val state = reduce(KardReaderIntent.SetQuickField(QuickFieldId.RECORD_NUM, "2550"))

        // then
        state.readRecordState.record shouldBe "255"
    }
}
