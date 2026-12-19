package io.github.stuartyboarder.kardworkbench.ui

import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class AppVersionResourceTest {
    @Test
    fun `reports the generated version to the ui`() {
        // given
        val expected = System.getProperty("kardWorkbench.expectedVersion").shouldNotBeNull()

        // when
        val version = AppVersion.current

        // then
        version shouldBe expected
    }
}
