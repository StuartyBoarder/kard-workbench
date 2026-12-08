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
     * The TYP 23 value records across every parsed VRDG copy, newest first, using the shared
     * value record ordering.
     */
    val valueRecords: List<IpeTyp23ValueRecord>
        get() = valueRecordDataGroups.orderedValueRecords()
}

@Serializable
data class IpeTyp23ValueRecord(
    override val transactionType: Int,
    override val transactionSequenceNumber: Int,
    override val dateTimeStamp: ItsoDateTime,
    override val isamIdModifier: ByteString,
    override val actionSequenceNumber: Int,
    val countRemainingRidesJourneys: Int,
    val countTransfers: Int,
    val typ23ValueFlags: Int,
) : ParsedValueRecord
