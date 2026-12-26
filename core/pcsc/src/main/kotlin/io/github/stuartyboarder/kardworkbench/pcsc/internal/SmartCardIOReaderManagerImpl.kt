package io.github.stuartyboarder.kardworkbench.pcsc.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderUnavailableReason
import io.github.stuartyboarder.kardworkbench.api.types.ReaderWithCardResult
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.api.SendRawCommandResult
import kotlinx.io.bytestring.ByteString
import java.util.HexFormat
import javax.smartcardio.CardChannel
import javax.smartcardio.CardException
import javax.smartcardio.CardTerminal
import javax.smartcardio.CardTerminals
import javax.smartcardio.CommandAPDU
import javax.smartcardio.ResponseAPDU
import javax.smartcardio.TerminalFactory

internal class SmartCardIOReaderManagerImpl(
    terminalFactoryProvider: () -> TerminalFactory = TerminalFactory::getDefault,
) : ReaderManager {
    private val terminalFactory by lazy(terminalFactoryProvider)
    private var service: CardChannel? = null
    private var connectedReader: String? = null

    override fun getReaderList(): ReaderListResult =
        listTerminals()
            ?.let { terminals -> ReaderListResult.Success(terminals.map { it.name }) }
            ?: ReaderListResult.Unavailable(ReaderUnavailableReason.SMART_CARD_SERVICE_UNREACHABLE)

    override fun getReaderWithCard(): ReaderWithCardResult {
        val terminals =
            listTerminals(CardTerminals.State.CARD_PRESENT)
                ?: return ReaderWithCardResult.Unavailable(ReaderUnavailableReason.SMART_CARD_SERVICE_UNREACHABLE)
        return terminals.firstOrNull()?.let { ReaderWithCardResult.Found(it.name) } ?: ReaderWithCardResult.NotFound
    }

    private fun listTerminals(state: CardTerminals.State = CardTerminals.State.ALL): List<CardTerminal>? =
        try {
            terminalFactory.terminals().list(state)
        } catch (e: CardException) {
            logger.debug(e) { "Unable to reach the PC/SC stack" }
            null
        }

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

    private fun ResponseAPDU.asSendCommandResult(): SendCommandResult = SendCommandResult.from(ByteString(bytes))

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
        val atr = CardConnectionResult.Connected(HexFormat.of().withUpperCase().formatHex(card.atr.bytes))
        connectedReader = terminal.name
        logger.info { "Connected to reader $connectedReader" }
        logger.info { "ATR: ${atr.atr}" }
        return atr
    }

    companion object {
        private val logger = KotlinLogging.logger {}
    }
}
