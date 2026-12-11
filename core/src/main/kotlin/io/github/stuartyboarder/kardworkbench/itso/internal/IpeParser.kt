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
        val valueRecords =
            buildList {
                repeat(bitMap.numValueRecord) {
                    add(reader.readBytes(15).parseValueRecord(entry))
                }
            }
        ValueRecordDataGroup.Parsed(
            header = header,
            valueRecords = valueRecords,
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
            return ValueRecordBitMap(
                numValueRecord = presence.countOneBits(),
                vgxPresent = raw and 0x01 == 0x01,
            )
        }
    }
}
