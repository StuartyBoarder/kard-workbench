@file:UseSerializers(ByteStringHexSerializer::class)

package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

// ITSO TS 1000-2:2025-03, clause 5.1.5.2, Tables 9 and 10: an IPE is reached through the
// Sector Chain Table; Table 9 codes the directory entry carried here and Table 10 codes its dataset.
@Serializable
sealed interface IpeData {
    val entryIndex: Int
    val entry: DirectoryEntry

    // The cyclic log is not an IPE, but it has a directory entry and records like one, so it is
    // listed with them. Records are newest first, with unparsed ones last.
    @Serializable
    data class TransientTicketLog(
        override val entryIndex: Int,
        override val entry: DirectoryEntry.Log,
        val records: List<TransientTicketRecord>,
    ) : IpeData

    @Serializable
    data class UnparsedIpeData(
        override val entryIndex: Int,
        override val entry: DirectoryEntry.Ipe,
        val payload: ByteString,
        val reason: IpeParseFailureReason,
    ) : IpeData

    @Serializable
    data class Failure(
        override val entryIndex: Int,
        override val entry: DirectoryEntry.Ipe,
        val reason: IpeFailureReason,
        val detail: String,
    ) : IpeData
}

@Serializable
sealed interface ValueRecordDataGroup {
    @Serializable
    data class Parsed(
        val header: ValueGroupHeader,
        val valueRecords: List<ValueRecord>,
        // Set when VGBitMap flags a Value Group Extension (ITSO TS 1000-2, clause 7.5).
        val extension: ValueGroupExtension? = null,
    ) : ValueRecordDataGroup

    @Serializable
    data class Unparsed(
        val payload: ByteString,
        val reason: ValueRecordParseFailureReason,
    ) : ValueRecordDataGroup
}

enum class ValueRecordParseFailureReason {
    MalformedData,
}

@Serializable
sealed interface ValueRecord {
    @Serializable
    data class UnparsedValueRecord(
        val data: ByteString,
    ) : ValueRecord
}

// Every value record starts with these fields, defined by ITSO TS 1000-1/1000-2. Declaring them
// on the interface lets callers handle any decoded value record generically, while each record
// keeps its flat serialized shape.
@Serializable
sealed interface ParsedValueRecord : ValueRecord {
    val transactionType: TransactionType
    val transactionSequenceNumber: Int
    val dateTimeStamp: ItsoDateTime
    val isamIdModifier: ByteString
    val actionSequenceNumber: Int
}

// The current VRDG copy is first in the SCT chain (ITSO TS 1000-2:2025-03, clause 5.1.5.3.3) and
// TS# increases by one per record, rolling over from 0xFFF to 0x000. The current copy's highest
// TS# anchors the 12-bit sequence window so records either side of the rollover sort correctly.
// Records with the same TS# keep their group and dataset order.
internal inline fun <reified T : ParsedValueRecord> List<ValueRecordDataGroup>?.orderedValueRecords(): List<T> {
    val recordsByGroup =
        orEmpty()
            .filterIsInstance<ValueRecordDataGroup.Parsed>()
            .map { group -> group.valueRecords.filterIsInstance<T>() }
    val currentCopy = recordsByGroup.firstOrNull { it.isNotEmpty() } ?: return emptyList()
    val currentSequenceNumber = currentCopy.highestSequenceNumber() ?: return emptyList()
    val nextSequenceNumber = (currentSequenceNumber + 1) and VALUE_RECORD_SEQUENCE_MASK

    return recordsByGroup
        .flatten()
        .sortedBy {
            (nextSequenceNumber - it.transactionSequenceNumber) and VALUE_RECORD_SEQUENCE_MASK
        }
}

private const val VALUE_RECORD_SEQUENCE_MASK = 0xFFF

private fun List<ParsedValueRecord>.highestSequenceNumber(): Int? {
    // A copy holds a small window of consecutive TS# values, so the largest empty gap on the
    // 12-bit ring marks the rollover; the value before that gap is the highest in the window.
    val sequenceNumbers = map { it.transactionSequenceNumber and VALUE_RECORD_SEQUENCE_MASK }.sorted()
    if (sequenceNumbers.isEmpty()) return null

    var highest = sequenceNumbers.last()
    var largestGap = -1
    sequenceNumbers.forEachIndexed { index, sequenceNumber ->
        val next = sequenceNumbers[(index + 1) % sequenceNumbers.size]
        val gap = (next - sequenceNumber) and VALUE_RECORD_SEQUENCE_MASK
        if (gap > largestGap) {
            largestGap = gap
            highest = sequenceNumber
        }
    }
    return highest
}

enum class IpeFailureReason {
    MissingTableEntry,
    OutOfRangeSector,
    Cycle,
    IncompleteChain,
    MalformedData,
}

enum class IpeParseFailureReason {
    UnsupportedTyp,
    MalformedData,
}
