@file:UseSerializers(ByteStringHexSerializer::class)

package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

// ITSO TS 1000-5:2025-03, clause 2.10, Tables 31, 31a, 31b and 32, 32a, 32b: the typed contents
// of the TYP 23 IPE. Optional elements are null when their IPEBitMap bit is absent.
@Serializable
data class IpeTyp23(
    override val entryIndex: Int,
    override val entry: ItsoDirectoryEntry.Ipe,
    val ipeHeader: IpeHeader,
    val removeDate: Int,
    val productRetailer: Int,
    val typ23Flags: Int,
    val passbackTimeMinutes: Int,
    val issueDate: ItsoDate,
    val validityStartDts: ItsoDateTime?,
    val validityCode: Int,
    val expiryTime: Int,
    val classCode: Int,
    val partySizeAdult: Int,
    val partySizeChild: Int,
    val partySizeConcession: Int,
    val amountPaid: PaymentAmount,
    val photocardNumber: Long,
    val promotionCode: Int,
    val cpicc: Int,
    val autoRenewQuantity: Int?,
    val typ23Mode: Int?,
    val maxTransfers: Int?,
    val timeLimit: Int?,
    val valueOfRideJourney: Long?,
    val valueOfRideJourneyCurrencyCode: Currency?,
    val routeCode: ByteString?,
    val origin1: Loc1?,
    val destination1: Loc1?,
    val iin: String?,
    val valueRecordDataGroups: List<ValueRecordDataGroup>?,
) : IpeData {
    /**
     * The TYP 23 value records across every parsed VRDG copy, newest first.
     *
     * The current copy is first in the SCT chain (ITSO TS 1000-2:2025-03, clause 5.1.5.3.3) and
     * TS# increases by one per record, rolling over from 0xFFF to 0x000. The current copy's highest
     * TS# anchors the 12-bit sequence window so records either side of the rollover sort correctly.
     * Records with the same TS# keep their group and dataset order.
     */
    val valueRecords: List<IpeTyp23ValueRecord>
        get() {
            val recordsByGroup =
                valueRecordDataGroups
                    .orEmpty()
                    .filterIsInstance<ValueRecordDataGroup.Parsed>()
                    .map { group -> group.valueRecords.filterIsInstance<IpeTyp23ValueRecord>() }
            val currentCopy = recordsByGroup.firstOrNull { it.isNotEmpty() } ?: return emptyList()
            val currentSequenceNumber = currentCopy.highestSequenceNumber() ?: return emptyList()
            val nextSequenceNumber = (currentSequenceNumber + 1) and VALUE_RECORD_SEQUENCE_MASK

            return recordsByGroup
                .flatten()
                .sortedBy {
                    (nextSequenceNumber - it.transactionSequenceNumber) and VALUE_RECORD_SEQUENCE_MASK
                }
        }
}

private const val VALUE_RECORD_SEQUENCE_MASK = 0xFFF

private fun List<IpeTyp23ValueRecord>.highestSequenceNumber(): Int? {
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

@Serializable
data class IpeTyp23ValueRecord(
    val transactionType: Int,
    val transactionSequenceNumber: Int,
    val dateTimeStamp: ItsoDateTime,
    val isamIdModifier: ByteString,
    val actionSequenceNumber: Int,
    val countRemainingRidesJourneys: Int,
    val countTransfers: Int,
    val typ23ValueFlags: Int,
) : ValueRecord
