package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderUnavailableReason
import io.github.stuartyboarder.kardworkbench.api.types.ReaderWithCardResult
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderViewModel
import io.github.stuartyboarder.kardworkbench.app.common.MessageSeverity
import io.github.stuartyboarder.kardworkbench.app.common.storedapdu.ReadStoredApduListResult
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.simulatedReaderManager
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Test

class KardReaderViewModelReaderUnavailableTest {
    @Test
    fun `shows an error when the reader service is unavailable`() {
        // given
        val readerManager =
            object : ReaderManager by simulatedReaderManager() {
                override fun getReaderList() =
                    ReaderListResult.Unavailable(ReaderUnavailableReason.SMART_CARD_SERVICE_UNREACHABLE)

                override fun getReaderWithCard() =
                    ReaderWithCardResult.Unavailable(ReaderUnavailableReason.SMART_CARD_SERVICE_UNREACHABLE)
            }
        val viewModel =
            KardReaderViewModel(
                readerManager = readerManager,
                storedApduResult = ReadStoredApduListResult.Success(emptyList()),
            )

        // when
        viewModel.onIntent(KardReaderIntent.RefreshReaders)
        val state = runBlocking { withTimeout(5_000) { viewModel.uiState.first { it.messages.isNotEmpty() } } }

        // then
        state.messages.single().severity shouldBe MessageSeverity.ERROR
        viewModel.close()
    }
}
