package io.github.stuartyboarder.kardworkbench.itso.api

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ItsoReadShellTest {
    private val noApplication = ReadItsoShellResult.NoItsoApplication
    private val invalidDirectory = ReadItsoShellResult.InvalidDirectory

    @Test
    fun `returns the cmd12 result without trying the others`() {
        val result = operations(cmd2 = noApplication, cmd7 = noApplication, cmd12 = invalidDirectory).readShell()

        result shouldBe invalidDirectory
    }

    @Test
    fun `falls back to cmd7 when cmd2 finds no application`() {
        operations(cmd2 = noApplication, cmd7 = invalidDirectory).readShell() shouldBe invalidDirectory
    }

    @Test
    fun `keeps the cmd2 error when cmd7 finds no application`() {
        operations(cmd2 = invalidDirectory, cmd7 = noApplication).readShell() shouldBe invalidDirectory
    }

    @Test
    fun `does not try cmd7 when not connected`() {
        val result = operations(cmd2 = ReadItsoShellResult.NotConnected, cmd7 = invalidDirectory).readShell()

        result shouldBe ReadItsoShellResult.NotConnected
    }

    private fun operations(
        cmd2: ReadItsoShellResult,
        cmd7: ReadItsoShellResult,
        cmd12: ReadItsoShellResult = noApplication,
    ) = object : ItsoOperations {
        override fun readShellCmd2() = cmd2

        override fun readShellCmd7() = cmd7

        override fun readShellCmd12() = cmd12
    }
}
