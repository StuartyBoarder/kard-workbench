package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.itso.api.Amount
import io.github.stuartyboarder.kardworkbench.itso.api.CandidateIpes
import io.github.stuartyboarder.kardworkbench.itso.api.Currency
import io.github.stuartyboarder.kardworkbench.itso.api.IpeHeader
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Payload
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Type
import io.github.stuartyboarder.kardworkbench.itso.api.Loc2
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketAmountPaid
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketEntry
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketEntryOperator
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketInstanceId
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketRecord
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketRecordFailureReason
import io.github.stuartyboarder.kardworkbench.util.BitReader
import io.github.stuartyboarder.kardworkbench.util.toPaddedHex
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.indices

private val logger = KotlinLogging.logger {}

// ITSO TS 1000-5:2025-03, Tables 59a, 60a, 63 and 66: TTBitMap2. The optional groups follow the
// STD group in bit order.
private const val AMT = 0x001
private const val DEST = 0x002
private const val IPEID = 0x004
private const val ORGN = 0x008
private const val RC = 0x020
private const val IIN = 0x080
private const val CIPE = 0x100
private const val ENTRY = 0x200
private const val ENTRY_OID = 0x400
private const val USER_DEFINED = 0x800

private const val BASE_GROUPS = AMT or DEST or IPEID or ORGN or RC or IIN or USER_DEFINED

private const val LOC2_BYTES = 7
private const val LOC2_SHORT_BODY_BYTES = 4
private const val INSTANCE_ID_AND_SEAL_BYTES = 16
private const val SEAL_BYTES = 8
private val SUPPORTED_FORMAT_REVISIONS = 1..4

/**
 * Parses one cyclic log slot (ITSO TS 1000-5:2025-03, clause 3). Returns null for an unused,
 * all zero slot.
 */
internal fun ByteString.parseTransientTicketRecord(): TransientTicketRecord? {
    if (indices.all { this[it] == 0.toByte() }) return null

    return runCatching {
        val header = BitReader(this).readIpeHeader()
        if (header.formatRevision !in SUPPORTED_FORMAT_REVISIONS) {
            logger.warn { "unsupported TTFormatRevision ${header.formatRevision}" }
            unparsed(TransientTicketRecordFailureReason.UnsupportedFormatRevision)
        } else {
            parseRecord(header)
        }
    }.getOrElse {
        logger.warn(it) { "failed to parse transient ticket record" }
        unparsed(TransientTicketRecordFailureReason.MalformedData)
    }
}

private fun ByteString.unparsed(reason: TransientTicketRecordFailureReason) =
    TransientTicketRecord.Unparsed(this, reason)

private fun ByteString.parseRecord(header: IpeHeader): TransientTicketRecord.Parsed {
    require(header.byteLength + INSTANCE_ID_AND_SEAL_BYTES <= size) {
        "TTLength of ${header.byteLength} bytes and its trailer exceed the $size bytes available"
    }
    // Reading is bounded by TTLength, so a group cannot run into the InstanceID.
    val reader = BitReader(substring(0, header.byteLength))
    reader.readIpeHeader()

    val bitMap = reader.readBits(12)
    val definedGroups =
        when (header.formatRevision) {
            3 -> BASE_GROUPS or CIPE
            4 -> BASE_GROUPS or CIPE or ENTRY or ENTRY_OID
            else -> BASE_GROUPS
        }
    // The size of an RFU group is unknown, so nothing after it could be located.
    require(bitMap and definedGroups.inv() == 0) {
        "TTBitMap2 $bitMap has groups that format revision ${header.formatRevision} does not define"
    }
    val transactionType = reader.readTransactionType()
    val dateTimeStamp = reader.readItsoDateTime()

    fun <T> group(
        bit: Int,
        read: () -> T,
    ): T? = if (bitMap and bit != 0) read() else null

    // Kotlin evaluates these in order, which must stay the bit order.
    val amountPaid = group(AMT) { reader.readAmountPaid(header.formatRevision) }
    val destination = group(DEST) { reader.readLoc2() }
    val ipePointer =
        group(IPEID) {
            reader.readBits(3) // RFU
            reader.readBits(5)
        }
    val origin = group(ORGN) { reader.readLoc2() }
    val routingCode = group(RC) { reader.readLoc2() }
    val iin = group(IIN) { reader.readBcdDigits(6) }
    val candidateIpes = group(CIPE) { reader.readCandidateIpes() }
    val entry =
        group(ENTRY) {
            TransientTicketEntry(
                isamId = reader.readBits(32).toPaddedHex(8),
                isamSequenceNumber = reader.readBits(24),
                dateTimeStamp = reader.readItsoDateTime(),
            )
        }
    val entryOperator =
        group(ENTRY_OID) {
            TransientTicketEntryOperator(oid = reader.readBits(16), iinIndex = reader.readBits(8))
        }

    val remainder = reader.readBytes(header.byteLength - reader.currentByteOffset())
    val userDefined = group(USER_DEFINED) { remainder }
    if (userDefined == null) {
        require(remainder.indices.all { remainder[it] == 0.toByte() }) { "Non-zero padding" }
    }

    val trailer = BitReader(substring(header.byteLength, header.byteLength + INSTANCE_ID_AND_SEAL_BYTES))
    val instanceId =
        TransientTicketInstanceId(
            keyIdentifier = trailer.readBits(4),
            shellIterationNumber = trailer.readBits(4),
            isamId = trailer.readBits(32).toPaddedHex(8),
            isamSequenceNumber = trailer.readBits(24),
        )
    val seal = (1..SEAL_BYTES).joinToString("") { trailer.readHexByte() }

    return TransientTicketRecord.Parsed(
        header = header,
        bitMap = bitMap,
        transactionType = transactionType,
        dateTimeStamp = dateTimeStamp,
        amountPaid = amountPaid,
        destination = destination,
        ipePointer = ipePointer,
        origin = origin,
        routingCode = routingCode,
        iin = iin,
        candidateIpes = candidateIpes,
        entry = entry,
        entryOperator = entryOperator,
        userDefined = userDefined,
        instanceId = instanceId,
        seal = seal,
    )
}

// Tables 59 and 60: format revision 2 takes two of the RFU bits for its flags.
private fun BitReader.readAmountPaid(formatRevision: Int): TransientTicketAmountPaid {
    val methodOfPayment = readPaymentMethod()
    val currency = Currency.fromNibble(readBits(4))
    val amount = Amount(readBits(16).toLong(), currency)
    val companionTravelled = readBits(1) == 1
    val returnTicket = readBits(1) == 1
    readBits(1) // RFU
    val noFareCharged = readBits(1) == 1
    val hasTravelFlags = formatRevision >= 2

    return TransientTicketAmountPaid(
        methodOfPayment = methodOfPayment,
        amount = amount,
        noFareCharged = noFareCharged,
        vatSalesTax = readPercentage(),
        companionTravelled = companionTravelled.takeIf { hasTravelFlags },
        returnTicket = returnTicket.takeIf { hasTravelFlags },
    )
}

private fun BitReader.readLoc2(): Loc2 {
    val bytes = readBytes(LOC2_BYTES)
    val typeCode = bytes[0].toInt() and 0xFF
    val body = bytes.substring(1)
    val location =
        when (Loc1Type.entries.find { it.code == typeCode }) {
            Loc1Type.BUS_FARE_STAGE_TYPE_1 -> {
                Loc1Payload.BusFareStageType1(body.substring(0, 3), body[3])
            }
            Loc1Type.SHORT_RAIL_NLC -> {
                Loc1Payload.ShortRailNlc(body.substring(0, LOC2_SHORT_BODY_BYTES).decodeToString())
            }
            else -> {
                Loc1Payload.RawBytes(body)
            }
        }
    return Loc2(typeCode, location)
}

// Tables 61 and 62: four 5-bit directory entry pointers, then CIPEFlags with bit 0 lowest.
private fun BitReader.readCandidateIpes(): CandidateIpes {
    val pointers = List(4) { readBits(5) }
    val flags = readBits(4)

    return CandidateIpes(
        ipePointers = pointers.filter { it != 0 },
        invalidTravel = flags and 0x01 != 0,
        inspected = flags and 0x02 != 0,
    )
}
