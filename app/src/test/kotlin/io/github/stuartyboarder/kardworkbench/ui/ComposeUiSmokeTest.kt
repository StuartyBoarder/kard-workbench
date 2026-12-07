package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.ui.storedapdu.ReadStoredApduListResult
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.Dispatchers
import org.junit.jupiter.api.Test

class ComposeUiSmokeTest {
    @Test
    fun `view model exposes a state stream and an intent entry point`() {
        val model =
            KardReaderViewModel(
                storedApduResult = ReadStoredApduListResult.Success(emptyList()),
                dispatcher = Dispatchers.Unconfined,
            )

        model.uiState shouldNotBe null
        model.uiState.value shouldNotBe null
        model::onIntent shouldNotBe null

        model.close()
    }
}
