package io.github.stuartyboarder.kardworkbench.android.internal

/** Minimal tag operations so the reader can be tested without Android hardware. */
internal interface NfcConnection {
    val name: String

    val atrHex: String

    val isConnected: Boolean

    fun connect()

    fun close()

    fun transceive(command: ByteArray): ByteArray
}
