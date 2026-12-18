package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderViewModel
import io.github.stuartyboarder.kardworkbench.app.common.storedapdu.ReadStoredApduListResult
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.api.SendRawCommandResult
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.io.bytestring.ByteString
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test

class KardReaderViewModelReaderInjectionTest {
    @Disabled
    @Test
    fun `uses the injected platform reader when real mode is selected`() {
        val readerManager =
            object : ReaderManager {
                override fun getReaderList() = listOf("NFC Reader")

                override fun getReaderWithCard(): String? = null

                override fun connect(reader: String): CardConnectionResult = CardConnectionResult.NotConnected

                override fun waitForCardInsert(
                    reader: String,
                    timeout: Long,
                ) = CardConnectionResult.NotConnected

                override fun sendCommand(apdu: APDU): SendCommandResult = SendCommandResult.NotConnected

                override fun sendRawCommand(command: ByteString): SendRawCommandResult =
                    SendRawCommandResult.NotConnected

                override fun reset(): CardConnectionResult = CardConnectionResult.NotConnected
            }
        val viewModel =
            KardReaderViewModel(
                mode = ReaderMode.REAL,
                readerManager = readerManager,
                storedApduResult = ReadStoredApduListResult.Success(emptyList()),
                dispatcher = Dispatchers.Unconfined,
            )

        viewModel.onIntent(KardReaderIntent.RefreshReaders)

        viewModel.uiState.value.readerState.readers shouldBe listOf("NFC Reader")
        viewModel.close()
    }
}
