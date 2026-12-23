package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderViewModel
import io.github.stuartyboarder.kardworkbench.app.common.MessageSeverity
import io.github.stuartyboarder.kardworkbench.app.common.storedapdu.ReadStoredApduListResult
import io.github.stuartyboarder.kardworkbench.reader.api.simulatedReaderManager
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.writeText

class KardReaderViewModelScriptTest {
    @TempDir
    lateinit var directory: Path

    @Disabled
    @Test
    fun `keeps the loaded script when a later load fails`() {
        // given
        val good = script("good.json", step(label = "FIRST", cla = "00"))
        val badJson = script("bad-json.json", "this is not json")
        val invalid = script("invalid.json", step(label = "SECOND", cla = "0G"))

        val viewModel =
            KardReaderViewModel(
                readerManager = simulatedReaderManager(),
                simulatorEnabled = true,
                storedApduResult = ReadStoredApduListResult.Success(emptyList()),
            )
        viewModel.onIntent(KardReaderIntent.SetLogSetting(LogItem.COMMENTS, true))
        viewModel.onIntent(KardReaderIntent.LoadScript(good))

        listOf(badJson, invalid).forEach { bad ->
            // when
            viewModel.onIntent(KardReaderIntent.LoadScript(bad))

            // then
            assertSoftly(viewModel.uiState.value) {
                scriptState.file shouldBe good
                scriptState.line shouldBe "1: FIRST"
                messages.last().severity shouldBe MessageSeverity.ERROR
            }
        }

        // when
        viewModel.onIntent(KardReaderIntent.RunScript)

        // then
        assertSoftly(viewModel.uiState.value.logMessages) {
            this shouldContain "// FIRST"
            this shouldNotContain "// SECOND"
        }

        viewModel.close()
    }

    private fun script(
        name: String,
        content: String,
    ): String = directory.resolve(name).also { it.writeText(content) }.toString()

    private fun step(
        label: String,
        cla: String,
    ) = """[{"type":"apdu","label":"$label","cla":"$cla","ins":"A4","p1":"00","p2":"00","le":"00"}]"""
}
