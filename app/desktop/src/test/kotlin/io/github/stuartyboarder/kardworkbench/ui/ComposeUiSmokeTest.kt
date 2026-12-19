package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.app.common.KardReaderViewModel
import io.github.stuartyboarder.kardworkbench.app.common.storedapdu.ReadStoredApduListResult
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.Dispatchers
import org.junit.jupiter.api.Test

class ComposeUiSmokeTest {
    @Test
    fun `creates a view model with an initial ui state`() {
        // when
        val model =
            KardReaderViewModel(
                storedApduResult = ReadStoredApduListResult.Success(emptyList()),
                dispatcher = Dispatchers.Unconfined,
            )

        // then
        model.uiState.value shouldNotBe null

        model.close()
    }
}
