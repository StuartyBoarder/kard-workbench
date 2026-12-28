package io.github.stuartyboarder.kardworkbench.itso.internal

import kotlinx.io.bytestring.ByteString

// Builders for Transient Ticket Records (ITSO TS 1000-5:2025-03, clause 3, Tables 59 to 66).
// Group bitmap bits, in the order the groups follow the STD group.
internal const val TT_AMT = 0x001
internal const val TT_DEST = 0x002
internal const val TT_IPEID = 0x004
internal const val TT_ORGN = 0x008
internal const val TT_RC = 0x020
internal const val TT_IIN = 0x080
internal const val TT_CIPE = 0x100
internal const val TT_ENTRY = 0x200
internal const val TT_ENTRY_OID = 0x400
internal const val TT_USER_DEFINED = 0x800

internal const val TT_DTS = 0xF00000
private const val TT_STD_BYTES = 7
private const val TT_SECTOR_BYTES = 48

/** A LOC2: LocDefType then its body, zero padded to 7 bytes (TS 1000-1 clause 4.2.4.2). */
internal fun loc2(
    type: Int,
    body: ByteArray,
): ByteArray =
    ByteArray(7).also {
        it[0] = type.toByte()
        body.copyInto(it, 1)
    }

/**
 * A record as stored in a 48-byte log slot: the data group, its InstanceID and seal, then slack.
 * [groups] are the optional groups already encoded, in bitmap order.
 */
internal fun ttRecord(
    bitMap: Int = 0,
    groups: ByteArray = ByteArray(0),
    formatRevision: Int = 1,
    transactionType: Int = 11,
    length: Int? = null,
    slotBytes: Int = TT_SECTOR_BYTES,
): ByteString {
    val dataBytes = (TT_STD_BYTES + groups.size + 3) / 4 * 4
    val record =
        IpeBuilder(dataBytes + IPE_TRAILER_BYTES)
            .apply {
                appendBits(length ?: (dataBytes / 4), 6) // TTLength in 4-byte blocks
                appendBits(0, 6) // TTBitMap1
                appendBits(formatRevision, 4) // TTFormatRevision
                appendBits(bitMap, 12) // TTBitMap2
                appendBits(transactionType, 4) // TTTransactionType
                appendBits(TT_DTS, 24) // DateTimeStamp
                groups.forEach { appendByte(it.toInt() and 0xFF) }
                bitOffset = dataBytes * 8
                appendBits(0x2, 4) // KID
                appendBits(0x3, 4) // INS#
                appendHex("0A0B0C0D") // ISAM ID
                appendBits(0x000102, 24) // ISAM S#
                appendHex("1122334455667788") // Seal
            }.bytes
    return ByteString(record.copyOf(maxOf(slotBytes, record.size)))
}
