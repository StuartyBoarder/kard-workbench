package io.github.stuartyboarder.kardworkbench.itso.internal

import com.github.devnied.emvnfccard.iso7816emv.BerTlvInputStream
import com.github.devnied.emvnfccard.utils.TlvUtil
import io.github.stuartyboarder.kardworkbench.util.toHex
import kotlinx.io.bytestring.ByteString

internal data class Tlv(
    val tag: String,
    val value: ByteString,
    val children: List<Tlv> = emptyList(),
)

internal fun ByteString.parseTlv(): List<Tlv> {
    val stream = BerTlvInputStream(ByteArray(size) { this[it] })
    val result = mutableListOf<Tlv>()
    while (stream.available() > 0) {
        val remainingBefore = stream.available()
        val parsed = TlvUtil.getNextTLV(stream)
        // Padding and malformed entries are consumed before null is returned.
        if (parsed == null) {
            if (stream.available() == remainingBefore) break
            continue
        }
        val value = ByteString(parsed.valueBytes)
        val children = if (parsed.tag.isConstructed) value.parseTlv() else emptyList()
        result += Tlv(parsed.tag.tagBytes.toHex(), value, children)
    }
    return result
}

/**
 * Finds the first TLV matching [targetTag] (case-insensitive) using depth-first search.
 */
internal fun List<Tlv>.findTag(targetTag: String): Tlv? = firstNotNullOfOrNull { it.findTag(targetTag) }

internal fun Tlv.findTag(targetTag: String): Tlv? =
    if (tag.equals(targetTag, ignoreCase = true)) {
        this
    } else {
        children.findTag(targetTag)
    }
