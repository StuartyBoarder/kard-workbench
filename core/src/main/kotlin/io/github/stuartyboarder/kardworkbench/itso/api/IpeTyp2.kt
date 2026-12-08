@file:UseSerializers(ByteStringHexSerializer::class)

package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

// ITSO TS 1000-5:2025-03, clause 2.2, Tables 2 to 6: the typed contents of the TYP 2 Stored
// Travel Rights (STR) IPE. Only IPEFormatRevision 1 (VGFormatRevision 9) is defined. The IIN is
// null when its IPEBitMap bit is absent.
//
// Threshold, TopUpAmount, MaxValue2, MaximumNegativeAmount and the value records' Value and
// CumulativeFare are expressed in the currency given by each value record's ValueCurrencyCode.
// MaximumNegativeAmount is stored as a positive amount giving the permitted overdraw.
@Serializable
data class IpeTyp2(
    override val entryIndex: Int,
    override val entry: ItsoDirectoryEntry.Ipe,
    val ipeHeader: IpeHeader,
    val removeDate: Int,
    val productRetailer: Int,
    val typ2Flags: IpeTyp2Flags,
    val threshold: Int,
    val topUpAmount: Int,
    val maxValue2: Int,
    val maximumNegativeAmount: Int,
    val deposit: PaymentAmount,
    val startDateAutoTopUp: ItsoDate,
    val iin: String?,
    val valueRecordDataGroups: List<ValueRecordDataGroup>?,
) : IpeData {
    /**
     * The TYP 2 value records across every parsed VRDG copy, newest first, using the shared
     * value record ordering.
     */
    val valueRecords: List<IpeTyp2ValueRecord>
        get() = valueRecordDataGroups.orderedValueRecords()
}

// ITSO TS 1000-5:2025-03, Table 5: TYP2Flags. Bits 0 to 4 and 7 are RFU.
@Serializable
data class IpeTyp2Flags(
    val raw: Int,
    val printTicket: Boolean,
    val printReceipt: Boolean,
)

// ITSO TS 1000-5:2025-03, Table 6: TYP2ValueFlags.
@Serializable
data class IpeTyp2ValueFlags(
    val raw: Int,
    val autoTopUp: Boolean,
    val ipePriorityOverride: Boolean,
    val autoTopUpInternal: Boolean,
)

// ITSO TS 1000-5:2025-03, Table 4: one TYP 2 value record. Value is a signed (VALS, two's
// complement) balance, so it is negative when the product is overdrawn.
@Serializable
data class IpeTyp2ValueRecord(
    override val transactionType: Int,
    override val transactionSequenceNumber: Int,
    override val dateTimeStamp: ItsoDateTime,
    override val isamIdModifier: ByteString,
    override val actionSequenceNumber: Int,
    val value: Int,
    val valueCurrency: Currency,
    val countJourneyLegs: Int,
    val cumulativeFare: Int,
    val typ2ValueFlags: IpeTyp2ValueFlags,
) : ParsedValueRecord
