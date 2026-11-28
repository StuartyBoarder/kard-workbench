package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ReaderManagerFactoryTest {
    @Test
    fun `simulated mode uses the simulated reader`() {
        val simulated = ReaderManagerFake(readers = listOf("Virtual Reader"))
        val real = ReaderManagerFake(readers = listOf("Physical Reader"))

        val manager =
            ReaderManagerFactory.readerManager(
                log = CardLog(),
                mode = ReaderMode.SIMULATED,
                simulated = simulated,
                real = real,
            )

        manager.getReaderList() shouldBe listOf("Virtual Reader")
    }

    @Test
    fun `real mode uses the real reader`() {
        val simulated = ReaderManagerFake(readers = listOf("Virtual Reader"))
        val real = ReaderManagerFake(readers = listOf("Physical Reader"))

        val manager =
            ReaderManagerFactory.readerManager(
                log = CardLog(),
                mode = ReaderMode.REAL,
                simulated = simulated,
                real = real,
            )

        manager.getReaderList() shouldBe listOf("Physical Reader")
    }
}
