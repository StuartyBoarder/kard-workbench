package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.ui.dialog.OpenSourceLicenses
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import org.junit.jupiter.api.Test

class AboutNoticesTest {
    @Test
    fun `bundled notices include the project license and runtime dependencies`() {
        // when
        val notices = OpenSourceLicenses.load()

        // then
        notices.appLicense shouldStartWith "MIT License"
        notices.appLicense.contains("Stuart Williamson") shouldBe true

        val licenseIds = notices.libraries.licenses.mapNotNull { it.spdxId }
        licenseIds shouldContain "Apache-2.0"

        val libraryIds = notices.libraries.libraries.map { it.uniqueId }
        libraryIds shouldContain "org.jetbrains.kotlinx:kotlinx-serialization-json"
        libraryIds shouldContain "ch.qos.logback:logback-classic"

        val serialization =
            notices.libraries.libraries.first { it.uniqueId == "org.jetbrains.kotlinx:kotlinx-serialization-json" }
        serialization.website shouldBe "https://github.com/Kotlin/kotlinx.serialization"
    }
}
