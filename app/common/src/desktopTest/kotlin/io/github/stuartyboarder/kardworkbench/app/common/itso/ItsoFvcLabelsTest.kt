package io.github.stuartyboarder.kardworkbench.app.common.itso

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

internal class ItsoFvcLabelsTest {
    @ParameterizedTest(name = "FVC {0} is shown as {1}")
    @CsvSource(
        "02, Generic micro-processor",
        "07, MIFARE DESFire",
        "00, Unsupported FVC",
        "04, Unsupported FVC",
        "09, Unsupported FVC",
        "0A, Unsupported FVC",
        "0B, Unsupported FVC",
        "0C, MIFARE DESFire (ISO select)",
        "FF, Unsupported FVC",
    )
    fun `shows the supported media name for each fvc`(
        fvc: String,
        expected: String,
    ) {
        // expect
        runBlocking { getString(fvc.itsoFvcLabel()) } shouldBe expected
    }
}
