package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.itso.api.CapAccumulator
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1
import io.github.stuartyboarder.kardworkbench.itso.api.ParsedValueGroupExtension
import io.github.stuartyboarder.kardworkbench.itso.api.ValueGroupExtension
import io.github.stuartyboarder.kardworkbench.itso.api.ValueGroupExtensionParseFailureReason
import io.github.stuartyboarder.kardworkbench.util.BitReader
import kotlinx.io.bytestring.ByteString

private val logger = KotlinLogging.logger {}

private const val BLOCK_BYTES = 4
private const val CAP_ACCUMULATOR_SETS = 4

// ITSO TS 1000-2:2025-03, clause 7.5: VGXLength (6 bits, in blocks, including itself and its
// padding) then VGXRef (10 bits). A bad extension must not cost the caller the value records,
// so it is returned as unparsed rather than failing the group.
internal fun ByteString.parseValueGroupExtension(): ValueGroupExtension =
    runCatching {
        parseCapExtension() ?: unparsed(ValueGroupExtensionParseFailureReason.UnsupportedReference)
    }.getOrElse {
        logger.warn(it) { "Error parsing Value Group Extension" }
        unparsed(ValueGroupExtensionParseFailureReason.MalformedData)
    }

private fun ByteString.unparsed(reason: ValueGroupExtensionParseFailureReason) =
    ValueGroupExtension.Unparsed(payload = this, reason = reason)

// Null for a reference this library does not decode, including the extended and ASN.1 codings
// flagged by the top two bits of VGXRef.
private fun ByteString.parseCapExtension(): ParsedValueGroupExtension? {
    val header = BitReader(this)
    val length = header.readBits(6) * BLOCK_BYTES
    val reference = header.readBits(10)
    if (reference != 1 && reference != 2) return null

    require(length <= size) { "VGXLength of $length bytes exceeds the $size bytes available" }
    require((length until size).all { this[it] == 0.toByte() }) { "Non-zero value group padding" }

    // Bounded to VGXLength so that a short extension cannot read into the group padding.
    val reader = BitReader(substring(0, length))
    reader.readBits(16) // VGXLength and VGXRef
    val capStrategyCode = reader.readBits(16)
    val extension =
        if (reference == 1) {
            val accumulators = List(CAP_ACCUMULATOR_SETS) { reader.readReducedCapAccumulator() }
            ParsedValueGroupExtension.ComplexCappingReduced(capStrategyCode, accumulators, reader.readCapLocation())
        } else {
            reader.readFullCapExtension(capStrategyCode)
        }

    val padding = reader.readBytes(length - reader.currentByteOffset())
    require((0 until padding.size).all { padding[it] == 0.toByte() }) { "Non-zero VGX padding" }
    return extension
}

// Table AD1: each set is 9 bytes.
private fun BitReader.readReducedCapAccumulator() =
    CapAccumulator(
        rule = readBits(4),
        lastFarePaidTransactionType = readBits(4),
        uncapped = readBits(16),
        dayCap = readBits(16),
        multidayCap = readBits(16),
        dayCount = readBits(16),
    )

// Table AD2: four 11-byte sets, followed by a location and time for each set in turn.
private fun BitReader.readFullCapExtension(capStrategyCode: Int): ParsedValueGroupExtension.ComplexCappingFull {
    val sets =
        List(CAP_ACCUMULATOR_SETS) {
            CapAccumulator(
                rule = readBits(4),
                lastFarePaid = readBits(16),
                lastFarePaidTransactionType = readBits(4),
                uncapped = readBits(16),
                dayCap = readBits(16),
                multidayCap = readBits(16),
                dayCount = readBits(16),
            )
        }
    return ParsedValueGroupExtension.ComplexCappingFull(
        capStrategyCode = capStrategyCode,
        accumulators = sets.map { it.copy(location = readCapLocation(), dateTimeStamp = readItsoDateTime()) },
    )
}

// An unused location is taken to be zero filled: type 0 with length 0.
private fun BitReader.readCapLocation(): Loc1? {
    val start = currentByteOffset()
    if (readBits(16) == 0) return null
    seek(start)
    return readLoc1()
}
