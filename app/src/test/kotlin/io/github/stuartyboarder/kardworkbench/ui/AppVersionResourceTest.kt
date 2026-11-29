package io.github.stuartyboarder.kardworkbench.ui

import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class AppVersionResourceTest {
    @Test
    fun `reports the generated version to the UI`() {
        val expected = System.getProperty("kardWorkbench.expectedVersion").shouldNotBeNull()

        AppVersion.current shouldBe expected
    }
}
