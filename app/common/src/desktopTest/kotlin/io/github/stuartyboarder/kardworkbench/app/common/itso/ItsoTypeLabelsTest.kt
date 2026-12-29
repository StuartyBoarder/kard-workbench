package io.github.stuartyboarder.kardworkbench.app.common.itso

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

internal class ItsoTypeLabelsTest {
    @ParameterizedTest(name = "TYP {0} is shown as {1}")
    @CsvSource(
        "0, Private",
        "2, Travel rights",
        "3, Loyalty 1",
        "4, CTA 1",
        "5, CTA 2",
        "14, Entitlement",
        "16, ITSO ID",
        "17, Loyalty 2",
        "22, Area ticket",
        "23, Journey ticket",
        "24, Reserved journey",
        "25, Voucher",
        "26, Tolling",
        "27, Period ticket",
        "28, Carnet",
        "29, Multi-journey",
        "1, Unknown type",
        "6, Unknown type",
        "13, Unknown type",
        "15, Unknown type",
        "18, Unknown type",
        "21, Unknown type",
        "30, Unknown type",
        "31, Unknown type",
        "32, Unknown type",
    )
    fun `shows a short name for each itso type`(
        type: Int,
        expected: String,
    ) {
        // expect
        runBlocking { getString(type.itsoTypeLabel()) } shouldBe expected
    }
}
