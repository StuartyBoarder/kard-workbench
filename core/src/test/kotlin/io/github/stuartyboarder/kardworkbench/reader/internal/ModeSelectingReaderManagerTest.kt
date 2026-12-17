package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.SendRawCommandResult
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.shouldBe
import kotlinx.io.bytestring.ByteString
import org.junit.jupiter.api.Test

class ModeSelectingReaderManagerTest {
    @Test
    fun `delegates all operations to the active mode`() {
        var mode = ReaderMode.SIMULATED
        val simulated =
            ReaderManagerFake(
                readers = listOf("Virtual Reader"),
                atr = "3B00",
                commands = mapOf("00A40000023F0000" to ReaderManagerFake.success("AA")),
                rawCommands = mapOf("00A4040000" to "BB9000"),
            )
        val real =
            ReaderManagerFake(
                readers = listOf("Physical Reader"),
                atr = "3B11",
                commands = mapOf("00A40000023F0000" to ReaderManagerFake.success("CC")),
                rawCommands = mapOf("00A4040000" to "DD9000"),
            )
        val manager = ModeSelectingReaderManager({ mode }, simulated, real)
        val selectMf = APDU.buildSelectCommand("3F00")
        val rawSelect = ByteString(0x00, 0xA4.toByte(), 0x04, 0x00, 0x00)

        assertSoftly {
            manager.getReaderList() shouldBe listOf("Virtual Reader")
            manager.getReaderWithCard() shouldBe "Virtual Reader"
            manager.connect("Virtual Reader") shouldBe CardConnectionResult.Connected("3B00")
            manager.waitForCardInsert("Virtual Reader", 100L) shouldBe CardConnectionResult.Connected("3B00")
            manager.sendCommand(selectMf) shouldBe ReaderManagerFake.success("AA")
            manager.sendRawCommand(rawSelect) shouldBe
                SendRawCommandResult.Success(ByteString(0xBB.toByte(), 0x90.toByte(), 0x00))
            manager.reset() shouldBe CardConnectionResult.Connected("3B00")
        }

        mode = ReaderMode.REAL

        assertSoftly {
            manager.getReaderList() shouldBe listOf("Physical Reader")
            manager.getReaderWithCard() shouldBe "Physical Reader"
            manager.connect("Physical Reader") shouldBe CardConnectionResult.Connected("3B11")
            manager.waitForCardInsert("Physical Reader", 100L) shouldBe CardConnectionResult.Connected("3B11")
            manager.sendCommand(selectMf) shouldBe ReaderManagerFake.success("CC")
            manager.sendRawCommand(rawSelect) shouldBe
                SendRawCommandResult.Success(ByteString(0xDD.toByte(), 0x90.toByte(), 0x00))
            manager.reset() shouldBe CardConnectionResult.Connected("3B11")
        }
    }
}
