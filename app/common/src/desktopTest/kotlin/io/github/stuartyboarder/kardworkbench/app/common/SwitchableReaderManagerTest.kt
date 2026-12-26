package io.github.stuartyboarder.kardworkbench.app.common

import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.simulatedReaderManager
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class SwitchableReaderManagerTest {
    @Test
    fun `follows the simulator switch on every call`() {
        // given
        val simulator = simulatedReaderManager()
        val platform =
            object : ReaderManager by simulator {
                override fun getReaderList() = ReaderListResult.Success(listOf("NFC Reader"))
            }
        var isSimulator = false
        val readerManager = SwitchableReaderManager(platform, simulator) { isSimulator }

        // expect
        readerManager.getReaderList() shouldBe ReaderListResult.Success(listOf("NFC Reader"))
        isSimulator = true
        readerManager.getReaderList() shouldBe simulator.getReaderList()
    }
}
