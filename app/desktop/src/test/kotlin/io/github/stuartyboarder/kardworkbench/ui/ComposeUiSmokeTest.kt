package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.app.common.KardReaderViewModel
import io.github.stuartyboarder.kardworkbench.app.common.storedapdu.ReadStoredApduListResult
import io.github.stuartyboarder.kardworkbench.reader.api.simulatedReaderManager
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test

class ComposeUiSmokeTest {
    @Test
    fun `creates a view model with an initial ui state`() {
        // when
        val model =
            KardReaderViewModel(
                readerManager = simulatedReaderManager(),
                storedApduResult = ReadStoredApduListResult.Success(emptyList()),
            )

        // then
        model.uiState.value shouldNotBe null

        model.close()
    }
}
