package io.github.stuartyboarder.kardworkbench.android.internal

import android.nfc.Tag
import android.nfc.tech.IsoDep

internal class IsoDepNfcConnection(
    tag: Tag,
) : NfcConnection {
    private val isoDep = requireNotNull(IsoDep.get(tag)) { "Tag does not support ISO-DEP" }

    override val name: String = "NFC Tag"

    override val atrHex: String
        get() {
            val historicalBytes = isoDep.historicalBytes ?: isoDep.hiLayerResponse
            return historicalBytes?.toUpperHex().orEmpty()
        }

    override val isConnected: Boolean
        get() = isoDep.isConnected

    override fun connect() {
        isoDep.connect()
    }

    override fun close() {
        isoDep.close()
    }

    override fun transceive(command: ByteArray): ByteArray = isoDep.transceive(command)

    private fun ByteArray.toUpperHex(): String =
        joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0').uppercase() }
}
