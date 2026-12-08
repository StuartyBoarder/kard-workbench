package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordParseFailureReason
import io.github.stuartyboarder.kardworkbench.util.BitReader
import kotlinx.io.bytestring.ByteString

private val logger = KotlinLogging.logger {}

// TYP 16, TYP 22 and TYP 23 have typed parsers; every other TYP keeps its raw payload. A typed
// IPE that cannot be parsed is also returned as unparsed data so callers still see the original
// bytes.
internal fun parseIpeData(
    entryIndex: Int,
    entry: ItsoDirectoryEntry.Ipe,
    payload: List<ByteString>,
): IpeData =
    runCatching {
        when (entry.typ) {
            16 -> {
                parseIpeTyp16(entryIndex, entry, payload.first())
            }
            22 -> {
                parseIpeTyp22(entryIndex, entry, payload)
            }
            23 -> {
                parseIpeTyp23(entryIndex, entry, payload)
            }
            else -> {
                logger.warn { "Unknown IPE type: ${entry.typ}" }
                IpeData.UnparsedIpeData(
                    entryIndex = entryIndex,
                    entry = entry,
                    payload = payload.first(),
                    reason = IpeParseFailureReason.UnsupportedTyp,
                )
            }
        }
    }.getOrElse {
        logger.error { "Error parsing IpeData: $it" }
        IpeData.UnparsedIpeData(
            entryIndex = entryIndex,
            entry = entry,
            payload = payload.first(),
            reason = IpeParseFailureReason.MalformedData,
        )
    }

internal fun parseValueRecordDataGroup(
    entry: ItsoDirectoryEntry.Ipe,
    expectedFormatRevision: Int,
    payload: ByteString,
): ValueRecordDataGroup =
    runCatching {
        val reader = BitReader(payload)
        val header = reader.readValueGroupHeader()
        require(header.formatRevision == expectedFormatRevision) {
            "unsupported VGFormatRevision ${header.formatRevision}"
        }
        val bitMap = ValueRecordBitMap.fromInt(header.bitMap)
        val valueRecords =
            buildList {
                repeat(bitMap.numValueRecord) {
                    add(parseValueRecord(entry, reader.readBytes(15)))
                }
            }
        ValueRecordDataGroup.Parsed(
            header = header,
            valueRecords = valueRecords,
        )
    }.getOrElse {
        ValueRecordDataGroup.Unparsed(
            payload = payload,
            reason = ValueRecordParseFailureReason.MalformedData,
        )
    }

internal fun parseValueRecord(
    entry: ItsoDirectoryEntry.Ipe,
    data: ByteString,
): ValueRecord =
    when (entry.typ) {
        22 -> parseIpeTyp22ValueRecord(data)
        23 -> parseIpeTyp23ValueRecord(data)
        else -> ValueRecord.UnparsedValueRecord(data)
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
            return ValueRecordBitMap(
                numValueRecord = presence.countOneBits(),
                vgxPresent = raw and 0x01 == 0x01,
            )
        }
    }
}
