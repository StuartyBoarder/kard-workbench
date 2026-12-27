package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordParseFailureReason
import io.github.stuartyboarder.kardworkbench.util.BitReader
import kotlinx.io.bytestring.ByteString

private val logger = KotlinLogging.logger {}

// ITSO TS 1000-2, clause 7.2: a 2-byte value group header followed by 15-byte value records.
// A Value Group Extension is at least its 2-byte VGXLength and VGXRef (clause 7.5).
private const val VALUE_GROUP_HEADER_BYTES = 2
internal const val VALUE_RECORD_BYTES = 15
private const val MIN_VALUE_GROUP_EXTENSION_BYTES = 2

// TYP 2, TYP 14, TYP 16, TYP 22 and TYP 23 have typed parsers; every other TYP keeps its raw
// payload. A typed IPE that cannot be parsed is also returned as unparsed data so callers still
// see the original bytes.
internal fun List<ByteString>.parseIpeData(
    entryIndex: Int,
    entry: DirectoryEntry.Ipe,
): IpeData =
    runCatching {
        when (entry.typ) {
            2 -> {
                parseIpeTyp2(entryIndex, entry)
            }
            14 -> {
                first().parseIpeTyp14(entryIndex, entry)
            }
            16 -> {
                first().parseIpeTyp16(entryIndex, entry)
            }
            22 -> {
                parseIpeTyp22(entryIndex, entry)
            }
            23 -> {
                parseIpeTyp23(entryIndex, entry)
            }
            else -> {
                logger.warn { "Unknown IPE type: ${entry.typ}" }
                IpeData.UnparsedIpeData(
                    entryIndex = entryIndex,
                    entry = entry,
                    payload = first(),
                    reason = IpeParseFailureReason.UnsupportedTyp,
                )
            }
        }
    }.getOrElse {
        logger.error(it) { "Error parsing IpeData: $it" }
        IpeData.UnparsedIpeData(
            entryIndex = entryIndex,
            entry = entry,
            payload = first(),
            reason = IpeParseFailureReason.MalformedData,
        )
    }

// The groups following the IPE Data Group, in SCT order. The directory entry's VGP flag decides
// whether they are value groups; a disagreement with the chain is logged and the IPE is kept.
internal fun List<ByteString>.parseValueRecordDataGroups(
    entry: DirectoryEntry.Ipe,
    expectedFormatRevision: Int,
): List<ValueRecordDataGroup>? {
    val groups = drop(1)
    if (!entry.valueGroupPresent) {
        if (groups.isNotEmpty()) {
            logger.warn { "TYP ${entry.typ} IPE has no value group flag, ignoring ${groups.size} trailing groups" }
        }
        return null
    }
    if (groups.isEmpty()) {
        logger.warn { "TYP ${entry.typ} IPE has the value group flag set but no value groups" }
    }
    return groups.map { it.parseValueRecordDataGroup(entry, expectedFormatRevision) }
}

internal fun ByteString.parseValueRecordDataGroup(
    entry: DirectoryEntry.Ipe,
    expectedFormatRevision: Int,
): ValueRecordDataGroup =
    runCatching {
        val reader = BitReader(this)
        val header = reader.readValueGroupHeader()
        require(header.formatRevision == expectedFormatRevision) {
            "unsupported VGFormatRevision ${header.formatRevision}"
        }
        val bitMap = ValueRecordBitMap.fromInt(header.bitMap)
        val recordsEnd = VALUE_GROUP_HEADER_BYTES + bitMap.numValueRecord * VALUE_RECORD_BYTES
        require(recordsEnd <= header.byteLength) {
            "${bitMap.numValueRecord} value records do not fit in VGLength of ${header.byteLength} bytes"
        }
        require(header.byteLength <= size) {
            "VGLength of ${header.byteLength} bytes exceeds the $size bytes available"
        }
        val valueRecords =
            buildList {
                repeat(bitMap.numValueRecord) {
                    add(reader.readBytes(VALUE_RECORD_BYTES).parseValueRecord(entry))
                }
            }
        val remainder = reader.readBytes(header.byteLength - recordsEnd)
        val extension =
            if (bitMap.vgxPresent) {
                require(remainder.size >= MIN_VALUE_GROUP_EXTENSION_BYTES) {
                    "VGX flag set but VGLength leaves no room for an extension"
                }
                remainder
            } else {
                require((0 until remainder.size).all { remainder[it] == 0.toByte() }) {
                    "Non-zero value group padding"
                }
                null
            }
        ValueRecordDataGroup.Parsed(
            header = header,
            valueRecords = valueRecords,
            extension = extension,
            // A bad extension must not cost the caller the value records, so it only loses the typed form.
            decodedExtension =
                extension?.let { bytes ->
                    runCatching { bytes.parseValueGroupExtension() }
                        .onFailure { logger.warn(it) { "Error parsing Value Group Extension" } }
                        .getOrNull()
                },
        )
    }.getOrElse {
        logger.error(it) { "Error parsing ValueRecordDataGroup: $it" }
        ValueRecordDataGroup.Unparsed(
            payload = this,
            reason = ValueRecordParseFailureReason.MalformedData,
        )
    }

internal fun ByteString.parseValueRecord(entry: DirectoryEntry.Ipe): ValueRecord =
    when (entry.typ) {
        2 -> parseIpeTyp2ValueRecord()
        22 -> parseIpeTyp22ValueRecord()
        23 -> parseIpeTyp23ValueRecord()
        else -> ValueRecord.UnparsedValueRecord(this)
    }

// ITSO TS 1000-2:2025-03, clause 7.2.3, Table 14: every value record begins with the same fields.
internal data class ValueRecordCommonFields(
    val transactionType: Int,
    val transactionSequenceNumber: Int,
    val dateTimeStamp: ItsoDateTime,
    val isamIdModifier: ByteString,
    val actionSequenceNumber: Int,
)

internal fun BitReader.readValueRecordCommon(): ValueRecordCommonFields =
    ValueRecordCommonFields(
        transactionType = readBits(4),
        transactionSequenceNumber = readBits(12),
        dateTimeStamp = readItsoDateTime(),
        isamIdModifier = readBytes(4),
        actionSequenceNumber = readByte().toInt() and 0xFF,
    )

private data class ValueRecordBitMap(
    val numValueRecord: Int,
    val vgxPresent: Boolean,
) {
    companion object {
        fun fromInt(raw: Int): ValueRecordBitMap {
            val presence = (raw shr 1) and 0x1F
            // Records are marked by a run of leading ones: 00000, 10000, 11000 ... 11111.
            val numValueRecord = presence.countOneBits()
            require(presence == (0x1F shl (5 - numValueRecord)) and 0x1F) {
                "invalid VGBitMap ${raw.toString(2).padStart(6, '0')}"
            }
            return ValueRecordBitMap(
                numValueRecord = numValueRecord,
                vgxPresent = raw and 0x01 == 0x01,
            )
        }
    }
}
