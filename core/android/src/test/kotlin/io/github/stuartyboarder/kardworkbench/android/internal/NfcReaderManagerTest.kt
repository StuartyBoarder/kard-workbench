package io.github.stuartyboarder.kardworkbench.android.internal

import android.content.Context
import android.nfc.NfcAdapter
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderUnavailableReason
import io.github.stuartyboarder.kardworkbench.api.types.ReaderWithCardResult
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class NfcReaderManagerTest {
    private val context = mockk<Context>()

    @BeforeEach
    fun setUp() {
        mockkStatic(NfcAdapter::class)
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic(NfcAdapter::class)
    }

    @Test
    fun `reports NFC as unsupported when the device has no NFC`() {
        // given
        val readerManager = readerManager(adapter = null)

        // expect
        readerManager.getReaderList() shouldBe ReaderListResult.Unavailable(ReaderUnavailableReason.NFC_NOT_SUPPORTED)
        readerManager.getReaderWithCard() shouldBe ReaderWithCardResult.Unavailable(ReaderUnavailableReason.NFC_NOT_SUPPORTED)
    }

    @Test
    fun `reports NFC as disabled when it is turned off`() {
        // given
        val readerManager = readerManager(adapter(enabled = false))

        // expect
        readerManager.getReaderList() shouldBe ReaderListResult.Unavailable(ReaderUnavailableReason.NFC_DISABLED)
        readerManager.getReaderWithCard() shouldBe ReaderWithCardResult.Unavailable(ReaderUnavailableReason.NFC_DISABLED)
    }

    @Test
    fun `lists the adapter when NFC is turned on`() {
        // given
        val readerManager = readerManager(adapter(enabled = true))

        // expect
        readerManager.getReaderList() shouldBe ReaderListResult.Success(listOf("NFC Adapter"))
    }

    private fun adapter(enabled: Boolean) = mockk<NfcAdapter> { every { isEnabled } returns enabled }

    private fun readerManager(adapter: NfcAdapter?): NfcReaderManager {
        every { NfcAdapter.getDefaultAdapter(context) } returns adapter
        return NfcReaderManager().apply { onCreate(context) }
    }
}
