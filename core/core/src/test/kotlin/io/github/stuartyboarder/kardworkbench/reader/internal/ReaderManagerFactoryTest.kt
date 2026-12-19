package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.kotest.assertions.assertSoftly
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
                mode = { ReaderMode.SIMULATED },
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
                mode = { ReaderMode.REAL },
                simulated = simulated,
                real = real,
            )

        manager.getReaderList() shouldBe listOf("Physical Reader")
    }

    @Test
    fun `resolves the mode on every call`() {
        var mode = ReaderMode.SIMULATED
        val simulated = ReaderManagerFake(readers = listOf("Virtual Reader"))
        val real = ReaderManagerFake(readers = listOf("Physical Reader"))
        val manager =
            ReaderManagerFactory.readerManager(
                log = CardLog(),
                mode = { mode },
                simulated = simulated,
                real = real,
            )

        val simulatedReaders = manager.getReaderList()
        mode = ReaderMode.REAL
        val realReaders = manager.getReaderList()

        assertSoftly {
            simulatedReaders shouldBe listOf("Virtual Reader")
            realReaders shouldBe listOf("Physical Reader")
        }
    }
}
