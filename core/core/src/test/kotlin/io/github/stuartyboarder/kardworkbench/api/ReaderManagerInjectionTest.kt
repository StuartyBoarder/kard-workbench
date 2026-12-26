package io.github.stuartyboarder.kardworkbench.api

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.Iso7816Operations
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFake
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ReaderManagerInjectionTest {
    @Test
    fun `reader operations use the injected platform reader`() {
        val readerManager = ReaderManagerFake(readers = listOf("NFC Reader"))

        val operations = ReaderOperations(CardLog(), readerManager)

        operations.readerList shouldBe ReaderListResult.Success(listOf("NFC Reader"))
        operations.waitForCardInsert("NFC Reader", 100L) shouldBe CardConnectionResult.Connected(readerManager.atr)
    }

    @Test
    fun `iso7816 operations use the injected platform reader`() {
        val readerManager =
            ReaderManagerFake(
                commands = mapOf(ReaderManagerFake.select("3F00") to ReaderManagerFake.success("AA")),
            )
        val operations =
            Iso7816Operations(
                CardLog(),
                readerManager,
            )

        operations.selectFile("3F00")

        readerManager.sentCommands shouldBe listOf(ReaderManagerFake.select("3F00"))
    }
}
