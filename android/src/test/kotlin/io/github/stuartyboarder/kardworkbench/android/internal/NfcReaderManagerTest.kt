package io.github.stuartyboarder.kardworkbench.android.internal

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.api.SendRawCommandResult
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Test
import java.io.IOException
import java.util.HexFormat

class NfcReaderManagerTest {
    @Test
    fun `lists the tag as a reader when a tag is available`() {
        val connection = FakeNfcConnection()

        NfcReaderManager { connection }.getReaderList() shouldBe listOf("NFC Tag")
    }

    @Test
    fun `reports no readers before a tag is available`() {
        NfcReaderManager { null }.getReaderList() shouldBe emptyList()
    }

    @Test
    fun `connects to a tag and reports its atr`() {
        val connection = FakeNfcConnection()
        val manager = NfcReaderManager { connection }

        manager.connect("NFC Tag") shouldBe CardConnectionResult.Connected("3B00")
        connection.isConnected shouldBe true
    }

    @Test
    fun `connects to a tag that arrives while waiting`() {
        val connection = FakeNfcConnection()

        NfcReaderManager { connection }.waitForCardInsert("NFC Tag", 100L) shouldBe
            CardConnectionResult.Connected("3B00")
    }

    @Test
    fun `reports no card when no tag arrives while waiting`() {
        NfcReaderManager { null }.waitForCardInsert("NFC Tag", 100L) shouldBe
            CardConnectionResult.NoCardPresent("NFC Tag")
    }

    @Test
    fun `sends a command through the tag and parses the status word`() {
        val connection = FakeNfcConnection()
        val manager = NfcReaderManager { connection }
        manager.connect("NFC Tag")

        val response = manager.sendCommand(APDU.buildSelectCommand("3F00"))

        response.shouldBeTypeOf<SendCommandResult.Success>()
        response.status shouldBe StatusWord.Success
        response.data shouldBe "AA".hexToByteString()
        connection.sentCommands shouldBe listOf("00A40000023F0000")
    }

    @Test
    fun `sends a raw command through the tag`() {
        val connection = FakeNfcConnection()
        val manager = NfcReaderManager { connection }
        manager.connect("NFC Tag")

        manager.sendRawCommand("00A40000023F0000".hexToByteString()) shouldBe
            SendRawCommandResult.Success("AA9000".hexToByteString())
    }

    @Test
    fun `reports not connected when the tag has left the field`() {
        val connection = FakeNfcConnection()
        val manager = NfcReaderManager { connection }
        manager.connect("NFC Tag")
        connection.close()

        manager.sendRawCommand(ByteString(0x00, 0xA4.toByte(), 0x00, 0x00)) shouldBe
            SendRawCommandResult.NotConnected
        manager.sendCommand(APDU.buildSelectCommand("3F00")) shouldBe SendCommandResult.NotConnected
    }

    @Test
    fun `closes and reconnects the tag on reset`() {
        val connection = FakeNfcConnection()
        val manager = NfcReaderManager { connection }
        manager.connect("NFC Tag")

        manager.reset() shouldBe CardConnectionResult.Connected("3B00")
        connection.closeCount shouldBe 1
        connection.isConnected shouldBe true
    }

    private class FakeNfcConnection(
        override val name: String = "NFC Tag",
        override val atrHex: String = "3B00",
        private val responses: Map<String, String> = mapOf("00A40000023F0000" to "AA9000"),
    ) : NfcConnection {
        override var isConnected: Boolean = false
        val sentCommands = mutableListOf<String>()
        var closeCount = 0

        override fun connect() {
            isConnected = true
        }

        override fun close() {
            closeCount++
            isConnected = false
        }

        override fun transceive(command: ByteArray): ByteArray {
            if (!isConnected) throw IOException("Tag lost")
            val hex = HexFormat.of().formatHex(command).uppercase()
            sentCommands.add(hex)
            return (responses[hex] ?: "6A82").hexToByteString().toByteArray()
        }
    }
}
