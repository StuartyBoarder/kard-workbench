package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.internal.CardLogAdapter
import io.github.stuartyboarder.kardworkbench.reader.internal.APDU
import io.github.stuartyboarder.kardworkbench.util.toHex
import io.kotest.matchers.shouldBe
import kotlinx.io.bytestring.ByteString
import org.junit.jupiter.api.Test

class LoggingReaderManagerTest {
    @Test
    fun `logs apdu command and response when apdu logging is enabled`() {
        val fake =
            ReaderManagerFake(
                commands = mapOf(ReaderManagerFake.select("3F00") to ReaderManagerFake.success("3F00")),
            )
        val log = CardLogAdapter()
        val received = mutableListOf<String>()
        log.setSink { received.add(it) }
        log.setEnabled(LogItem.APDU, true)
        val readerManager = LoggingReaderManager(fake, log)

        readerManager.sendCommand(APDU.buildSelectCommand("3F00"))

        received shouldBe
            listOf(
                "APDU:   00 A4 00 00 02 3F00 00",
                "SW1SW2: 9000",
                "Data:   3F00",
                "",
            )
    }

    @Test
    fun `does not log apdu traffic when apdu logging is disabled`() {
        val fake =
            ReaderManagerFake(
                commands = mapOf(ReaderManagerFake.select("3F00") to ReaderManagerFake.success("3F00")),
            )
        val log = CardLogAdapter()
        val received = mutableListOf<String>()
        log.setSink { received.add(it) }
        log.setEnabled(LogItem.APDU, false)
        val readerManager = LoggingReaderManager(fake, log)

        readerManager.sendCommand(APDU.buildSelectCommand("3F00"))

        received shouldBe emptyList()
    }

    @Test
    fun `undecorated reader manager produces no log output`() {
        val fake = ReaderManagerFake()
        val log = CardLogAdapter()
        val received = mutableListOf<String>()
        log.setSink { received.add(it) }
        log.setEnabled(LogItem.APDU, true)

        fake.sendCommand(APDU.buildSelectCommand("3F00"))

        received shouldBe emptyList()
    }

    @Test
    fun `logs raw commands and responses`() {
        val command = ByteString(0x00, 0xA4.toByte(), 0x04, 0x00, 0x00)
        val response = ReaderManagerFake.success("9F02")
        val fake =
            ReaderManagerFake(
                rawCommands = mapOf(command.toHex() to response.data.toHex() + response.hexSw),
            )
        val log = CardLogAdapter()
        val received = mutableListOf<String>()
        log.setSink { received.add(it) }
        log.setEnabled(LogItem.APDU, true)
        val readerManager = LoggingReaderManager(fake, log)

        readerManager.sendRawCommand(command)

        received shouldBe
            listOf(
                "APDU:   00 A4 04 00 00",
                "Data:   9F 02 90 00",
                "",
            )
    }

    @Test
    fun `logs atr when connecting with atr logging enabled`() {
        val fake = ReaderManagerFake()
        val log = CardLogAdapter()
        val received = mutableListOf<String>()
        log.setSink { received.add(it) }
        log.setEnabled(LogItem.ATR, true)
        val readerManager = LoggingReaderManager(fake, log)

        readerManager.connect(ReaderManagerFake.DEFAULT_READER)

        received shouldBe listOf("ATR: Connected(atr=${fake.atr})", "")
    }

    @Test
    fun `does not log atr when connecting with atr logging disabled`() {
        val fake = ReaderManagerFake()
        val log = CardLogAdapter()
        val received = mutableListOf<String>()
        log.setSink { received.add(it) }
        log.setEnabled(LogItem.ATR, false)
        val readerManager = LoggingReaderManager(fake, log)

        readerManager.connect(ReaderManagerFake.DEFAULT_READER)

        received shouldBe emptyList()
    }

    @Test
    fun `logs atr when waiting for a card with atr logging enabled`() {
        val fake = ReaderManagerFake()
        val log = CardLogAdapter()
        val received = mutableListOf<String>()
        log.setSink { received.add(it) }
        log.setEnabled(LogItem.ATR, true)
        val readerManager = LoggingReaderManager(fake, log)

        readerManager.waitForCardInsert(ReaderManagerFake.DEFAULT_READER, 1000L)

        received shouldBe listOf("ATR: Connected(atr=${fake.atr})", "")
    }

    @Test
    fun `does not log atr when waiting for a card with atr logging disabled`() {
        val fake = ReaderManagerFake()
        val log = CardLogAdapter()
        val received = mutableListOf<String>()
        log.setSink { received.add(it) }
        log.setEnabled(LogItem.ATR, false)
        val readerManager = LoggingReaderManager(fake, log)

        readerManager.waitForCardInsert(ReaderManagerFake.DEFAULT_READER, 1000L)

        received shouldBe emptyList()
    }

    @Test
    fun `does not log raw commands when apdu logging is disabled`() {
        val command = ByteString(0x00, 0xA4.toByte(), 0x04, 0x00, 0x00)
        val fake = ReaderManagerFake()
        val log = CardLogAdapter()
        val received = mutableListOf<String>()
        log.setSink { received.add(it) }
        log.setEnabled(LogItem.APDU, false)
        val readerManager = LoggingReaderManager(fake, log)

        readerManager.sendRawCommand(command)

        received shouldBe emptyList()
    }
}
