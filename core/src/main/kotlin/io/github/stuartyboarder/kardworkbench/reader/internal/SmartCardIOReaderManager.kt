package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.util.toHex
import kotlinx.io.bytestring.ByteString
import javax.smartcardio.CardChannel
import javax.smartcardio.CardTerminal
import javax.smartcardio.CardTerminals
import javax.smartcardio.CommandAPDU
import javax.smartcardio.ResponseAPDU
import javax.smartcardio.TerminalFactory

internal class SmartCardIOReaderManager(
    terminalFactoryProvider: () -> TerminalFactory = TerminalFactory::getDefault,
) : ReaderManager {
    private val terminalFactory by lazy(terminalFactoryProvider)
    private var service: CardChannel? = null
    private var connectedReader: String? = null

    override fun getReaderList(): List<String> =
        terminalFactory
            .terminals()
            .list()
            .map { it.name }

    override fun getReaderWithCard(): String? =
        terminalFactory
            .terminals()
            .list(CardTerminals.State.CARD_PRESENT)
            .firstOrNull()
            ?.name

    override fun connect(reader: String): CardConnectionResult {
        val terminal = getCardTerminal(reader)
        if (!terminal.isCardPresent) {
            return CardConnectionResult.NoCardPresent(reader)
        }
        return connect(terminal)
    }

    override fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ): CardConnectionResult {
        val terminal = getCardTerminal(reader)
        logger.info { "Waiting for card to be inserted" }
        if (!terminal.waitForCardPresent(timeout)) {
            return CardConnectionResult.NoCardPresent(reader)
        }
        return connect(terminal)
    }

    private fun getCardTerminal(reader: String): CardTerminal =
        requireNotNull(
            terminalFactory
                .terminals()
                .getTerminal(reader),
        ) { "Card terminal '$reader' not found" }

    override fun sendCommand(apdu: APDU) =
        service?.transmit(CommandAPDU(apdu.bytes.toByteArray()))?.asSendCommandResult()
            ?: SendCommandResult.NotConnected

    private fun ResponseAPDU.asSendCommandResult(): SendCommandResult {
        val statusWord = StatusWord.fromInt(sw)
        return if (statusWord.isSuccess) {
            SendCommandResult.Success(
                sw.toHexString(),
                statusWord,
                ByteString(data),
            )
        } else {
            SendCommandResult.Failure(
                sw.toHexString(),
                statusWord,
                ByteString(data),
            )
        }
    }

    override fun sendRawCommand(command: ByteString): SendRawCommandResult {
        val channel = service ?: return SendRawCommandResult.NotConnected
        return SendRawCommandResult.Success(ByteString(channel.transmit(CommandAPDU(command.toByteArray())).bytes))
    }

    override fun reset(): CardConnectionResult {
        service?.card?.disconnect(true)
        service = null
        val reader = connectedReader ?: return CardConnectionResult.NotConnected
        return connect(reader)
    }

    private fun connect(terminal: CardTerminal): CardConnectionResult {
        val card = terminal.connect("*")
        service = card.basicChannel
        val atr = CardConnectionResult.Connected(card.atr.bytes.toHex())
        connectedReader = terminal.name
        logger.info { "Connected to reader $connectedReader" }
        logger.info { "ATR: ${atr.atr}" }
        return atr
    }

    companion object {
        private val logger = KotlinLogging.logger {}
    }
}
