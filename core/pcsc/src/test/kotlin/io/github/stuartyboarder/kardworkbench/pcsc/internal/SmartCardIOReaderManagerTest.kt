package io.github.stuartyboarder.kardworkbench.pcsc.internal

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderUnavailableReason
import io.github.stuartyboarder.kardworkbench.api.types.ReaderWithCardResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.api.SendRawCommandResult
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.HexFormat
import javax.smartcardio.ATR
import javax.smartcardio.Card
import javax.smartcardio.CardChannel
import javax.smartcardio.CardException
import javax.smartcardio.CardTerminal
import javax.smartcardio.CardTerminals
import javax.smartcardio.CommandAPDU
import javax.smartcardio.ResponseAPDU
import javax.smartcardio.TerminalFactory

private val FAKE_ATR_BYTES = byteArrayOf(0x00, 0x00, 0x00)
private val SUCCESS_RESPONSE_BYTES = byteArrayOf(0x90.toByte(), 0x00)

class SmartCardIOReaderManagerTest {
    private val terminalFactory = mockk<TerminalFactory>()
    private val terminals = mockk<CardTerminals>()
    private val readerManager = SmartCardIOReaderManagerImpl { terminalFactory }

    @BeforeEach
    fun setUp() {
        every { terminalFactory.terminals() } returns terminals
    }

    @Test
    fun `does not create the terminal factory on construction`() {
        var created = false

        SmartCardIOReaderManagerImpl {
            created = true
            terminalFactory
        }

        created shouldBe false
    }

    @Test
    fun `lists readers from the terminal factory`() {
        val reader1 = terminal("Fake Reader 1")
        val reader2 = terminal("Fake Reader 2")
        every { terminals.list(CardTerminals.State.ALL) } returns listOf(reader1, reader2)

        val readers = readerManager.getReaderList()

        readers shouldBe ReaderListResult.Success(listOf("Fake Reader 1", "Fake Reader 2"))
    }

    @Test
    fun `returns the first reader with a card present`() {
        val reader1 = terminal("Fake Reader 1")
        val reader2 = terminal("Fake Reader 2")
        every { terminals.list(CardTerminals.State.CARD_PRESENT) } returns listOf(reader1, reader2)

        readerManager.getReaderWithCard() shouldBe ReaderWithCardResult.Found("Fake Reader 1")
    }

    @Test
    fun `reports readers unavailable when PC SC cannot list terminals`() {
        every { terminals.list(CardTerminals.State.ALL) } throws CardException("PC/SC unavailable")

        readerManager.getReaderList() shouldBe ReaderListResult.Unavailable(ReaderUnavailableReason.SMART_CARD_SERVICE_UNREACHABLE)
    }

    @Test
    fun `reports the card reader unavailable when PC SC cannot list terminals`() {
        every { terminals.list(CardTerminals.State.CARD_PRESENT) } throws CardException("PC/SC unavailable")

        readerManager.getReaderWithCard() shouldBe ReaderWithCardResult.Unavailable(ReaderUnavailableReason.SMART_CARD_SERVICE_UNREACHABLE)
    }

    @Test
    fun `reports no reader found when no reader has a card`() {
        every { terminals.list(CardTerminals.State.CARD_PRESENT) } returns emptyList()

        readerManager.getReaderWithCard() shouldBe ReaderWithCardResult.NotFound
    }

    @Test
    fun `connects to a reader and returns the card atr`() {
        val reader = terminal("Fake Reader 1")
        every { terminals.getTerminal("Fake Reader 1") } returns reader
        stubConnectedCard(reader)

        readerManager.connect("Fake Reader 1") shouldBe CardConnectionResult.Connected("000000")
    }

    @Test
    fun `sends a command through the connected card channel`() {
        val reader = terminal("Fake Reader 1")
        every { terminals.getTerminal("Fake Reader 1") } returns reader
        val connected = stubConnectedCard(reader)
        val command = slot<CommandAPDU>()
        every { connected.channel.transmit(capture(command)) } returns ResponseAPDU(SUCCESS_RESPONSE_BYTES)
        readerManager.connect("Fake Reader 1")

        val response = readerManager.sendCommand(APDU.buildSelectCommand("3F00"))

        response.shouldBeTypeOf<SendCommandResult.Success>()
        response.status shouldBe StatusWord.Success
        response.data shouldBe ByteString()
        HexFormat.of().withUpperCase().formatHex(command.captured.bytes) shouldBe "00A40000023F0000"
    }

    @Test
    fun `reports an error when sending a command and not connected to card channel`() {
        // when
        val response = readerManager.sendCommand(APDU.buildSelectCommand("3F00"))

        // then
        response.shouldBeTypeOf<SendCommandResult.NotConnected>()
    }

    @Test
    fun `reports an error when resetting and not connected to card channel`() {
        // when
        val response = readerManager.reset()

        // then
        response.shouldBeTypeOf<CardConnectionResult.NotConnected>()
    }

    @Test
    fun `sends a raw command through the connected card channel`() {
        val reader = terminal("Fake Reader 1")
        every { terminals.getTerminal("Fake Reader 1") } returns reader
        val connected = stubConnectedCard(reader)
        val command = slot<CommandAPDU>()
        every { connected.channel.transmit(capture(command)) } returns ResponseAPDU(SUCCESS_RESPONSE_BYTES)
        readerManager.connect("Fake Reader 1")

        readerManager.sendRawCommand(ByteString(0x00, 0xA4.toByte(), 0x00, 0x00)) shouldBe
            SendRawCommandResult.Success("9000".hexToByteString())
        HexFormat.of().withUpperCase().formatHex(command.captured.bytes) shouldBe "00A40000"
    }

    @Test
    fun `reconnects the card on reset`() {
        val reader = terminal("Fake Reader 1")
        every { terminals.getTerminal("Fake Reader 1") } returns reader
        val connected = stubConnectedCard(reader)
        readerManager.connect("Fake Reader 1")

        readerManager.reset() shouldBe CardConnectionResult.Connected("000000")

        verify { connected.card.disconnect(true) }
    }

    @Test
    fun `rejects connecting to an unknown reader`() {
        every { terminals.getTerminal("Missing Reader") } returns null

        val ex =
            shouldThrow<IllegalArgumentException> {
                readerManager.connect("Missing Reader")
            }

        ex.message shouldBe "Card terminal 'Missing Reader' not found"
    }

    @Test
    fun `times out waiting for a card that never appears`() {
        val reader = terminal("Fake Reader 3", cardPresent = false)
        every { terminals.getTerminal("Fake Reader 3") } returns reader
        every { reader.waitForCardPresent(10L) } returns false

        val result = readerManager.waitForCardInsert("Fake Reader 3", 10L)

        result shouldBe CardConnectionResult.NoCardPresent("Fake Reader 3")
    }

    private fun terminal(
        name: String,
        cardPresent: Boolean = true,
    ): CardTerminal =
        mockk<CardTerminal>().also {
            every { it.name } returns name
            every { it.isCardPresent } returns cardPresent
        }

    private fun stubConnectedCard(reader: CardTerminal): ConnectedCard {
        val card = mockk<Card>()
        val channel = mockk<CardChannel>()
        every { reader.connect("*") } returns card
        every { card.atr } returns ATR(FAKE_ATR_BYTES)
        every { card.basicChannel } returns channel
        every { card.disconnect(true) } returns Unit
        every { channel.card } returns card
        return ConnectedCard(card, channel)
    }

    private data class ConnectedCard(
        val card: Card,
        val channel: CardChannel,
    )
}
