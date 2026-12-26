package io.github.stuartyboarder.kardworkbench.android.internal

import android.app.Activity
import android.content.Context
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.android.api.AndroidReaderManager
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderUnavailableReason
import io.github.stuartyboarder.kardworkbench.api.types.ReaderWithCardResult
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.api.SendRawCommandResult
import kotlinx.io.bytestring.ByteString

internal class NfcReaderManager :
    AndroidReaderManager,
    NfcAdapter.ReaderCallback {
    private var nfcAdapter: NfcAdapter? = null
    private var isoDep: IsoDep? = null

    private var callback: () -> Unit = { }

    override fun onCreate(context: Context) {
        nfcAdapter = NfcAdapter.getDefaultAdapter(context)
    }

    override fun onResume(activity: Activity) {
        nfcAdapter?.enableReaderMode(
            activity,
            this,
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
            null,
        )
    }

    override fun onPause(activity: Activity) {
        nfcAdapter?.disableReaderMode(activity)
    }

    override fun register(callback: () -> Unit) {
        this.callback = callback
    }

    override fun getReaderList(): ReaderListResult =
        unavailableReason()
            ?.let(ReaderListResult::Unavailable)
            ?: ReaderListResult.Success(listOf(READER_NAME))

    override fun getReaderWithCard(): ReaderWithCardResult =
        unavailableReason()
            ?.let(ReaderWithCardResult::Unavailable)
            ?: ReaderWithCardResult.Found(READER_NAME)

    private fun unavailableReason(): ReaderUnavailableReason? {
        val adapter = nfcAdapter ?: return ReaderUnavailableReason.NFC_NOT_SUPPORTED
        return if (adapter.isEnabled) null else ReaderUnavailableReason.NFC_DISABLED
    }

    override fun connect(reader: String): CardConnectionResult = connectToTag()

    override fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ): CardConnectionResult =
        when (val result = connectToTag()) {
            is CardConnectionResult.Connected -> result
            else -> CardConnectionResult.NoCardPresent(reader)
        }

    override fun sendCommand(apdu: APDU): SendCommandResult =
        when (val result = sendRawCommand(apdu.bytes)) {
            is SendRawCommandResult.Success -> {
                SendCommandResult.from(result.response)
            }
            SendRawCommandResult.NotConnected -> {
                logger.warn { "not connected" }
                SendCommandResult.NotConnected
            }
        }

    override fun sendRawCommand(command: ByteString): SendRawCommandResult {
        val dep = isoDep ?: return SendRawCommandResult.NotConnected
        if (!dep.isConnected) return SendRawCommandResult.NotConnected
        return SendRawCommandResult.Success(ByteString(dep.transceive(command.toByteArray())))
    }

    override fun reset() = connectToTag()

    private fun connectToTag(): CardConnectionResult {
        val dep = isoDep ?: return CardConnectionResult.NotConnected
        val atr = dep.historicalBytes ?: dep.hiLayerResponse
        return CardConnectionResult.Connected(atr.toHexString())
    }

    override fun onTagDiscovered(tag: Tag) {
        logger.debug { "tag $tag discovered" }
        isoDep = IsoDep.get(tag)
        isoDep?.connect() ?: logger.warn { "Tag does not support ISO-DEP" }
        if (isoDep?.isConnected ?: false) {
            callback.invoke()
        }
    }

    override fun onTagLost(tag: Tag) {
        logger.debug { "tag $tag lost" }
        isoDep = null
    }

    companion object {
        private const val READER_NAME = "NFC Adapter"
        val logger = KotlinLogging.logger { }
    }
}
