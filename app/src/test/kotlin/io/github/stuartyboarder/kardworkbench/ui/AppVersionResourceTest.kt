package io.github.stuartyboarder.kardworkbench.ui

import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.util.Properties

class AppVersionResourceTest {
    @Test
    fun `exposes the configured Gradle version on the classpath`() {
        val expected = System.getProperty("kardWorkbench.expectedVersion")
        expected.shouldNotBeNull()

        val stream =
            javaClass.classLoader
                .getResourceAsStream("kard-workbench-version.properties")
                .shouldNotBeNull()
        val version =
            Properties()
                .apply { stream.use(::load) }
                .getProperty("version")

        version shouldBe expected
    }

    @Test
    fun `reports the generated version to the UI`() {
        val expected = System.getProperty("kardWorkbench.expectedVersion")
        expected.shouldNotBeNull()

        AppVersion.current shouldBe expected
    }
}
