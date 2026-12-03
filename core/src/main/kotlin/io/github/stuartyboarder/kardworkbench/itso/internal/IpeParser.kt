package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordDataGroup
import io.github.stuartyboarder.kardworkbench.util.BitReader
import kotlinx.io.bytestring.ByteString

private val logger = KotlinLogging.logger {}

// TYP 16 and TYP23 have typed parsers; every other TYP keeps its raw payload. A typed IPE that
// cannot be parsed is also returned as unparsed data so callers still see the original bytes.
internal fun parseIpeData(
    entryIndex: Int,
    entry: ItsoDirectoryEntry.Ipe,
    payload: List<ByteString>,
): IpeData =
    runCatching {
        when (entry.type) {
            16 -> {
                parseIpeTyp16(entryIndex, entry, payload.first())
            }
            23 -> {
                parseIpeTyp23(entryIndex, entry, payload)
            }
            else -> {
                logger.warn { "Unknown IPE type: ${entry.type}" }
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
    payload: ByteString,
): ValueRecordDataGroup {
    val reader = BitReader(payload)
    val header = reader.readIpeHeader()
    val bitMap = ValueRecordBitMap.fromInt(header.bitMap)
    val valueRecords = mutableListOf<ValueRecord>()
    repeat(bitMap.numValueRecord) {
        val valueRecordData = reader.readBytes(15)
        valueRecords.add(parseValueRecord(entry, valueRecordData))
    }
    return ValueRecordDataGroup(
        header = header,
        valueRecords = valueRecords,
    )
}

internal fun parseValueRecord(
    entry: ItsoDirectoryEntry.Ipe,
    data: ByteString,
): ValueRecord =
    when (entry.type) {
        23 -> parseIpeTyp23ValueRecord(data)
        else -> ValueRecord.UnparsedValueRecord(data)
    }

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
