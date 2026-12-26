package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderWithCardResult
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderViewModel
import io.github.stuartyboarder.kardworkbench.app.common.storedapdu.ReadStoredApduListResult
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.api.SendRawCommandResult
import io.kotest.matchers.shouldBe
import kotlinx.io.bytestring.ByteString
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test

class KardReaderViewModelReaderInjectionTest {
    @Disabled
    @Test
    fun `uses the injected platform reader when the simulator is off`() {
        val readerManager =
            object : ReaderManager {
                override fun getReaderList() = ReaderListResult.Success(listOf("NFC Reader"))

                override fun getReaderWithCard() = ReaderWithCardResult.NotFound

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
                readerManager = readerManager,
                storedApduResult = ReadStoredApduListResult.Success(emptyList()),
            )

        viewModel.onIntent(KardReaderIntent.RefreshReaders)

        viewModel.uiState.value.readerState.readers shouldBe listOf("NFC Reader")
        viewModel.close()
    }
}
