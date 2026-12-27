@file:UseSerializers(ByteStringHexSerializer::class)

package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

// ITSO TS 1000-5:2025-03, clause 2.9, Tables 27, 27a, 3.27 and 28, 28a, 3.28: the typed
// contents of the TYP 22 Pre-defined Ticket (Area Based) IPE. Optional elements are null when
// their IPEBitMap bit is absent. IFR 3 replaces the single ValidityStartDTS with a DATE and a
// TIME, so the three validity start fields are mutually exclusive across revisions.
@Serializable
data class IpeTyp22(
    override val entryIndex: Int,
    override val entry: DirectoryEntry.Ipe,
    val ipeHeader: IpeHeader,
    val removeDate: Int,
    val productRetailer: Int,
    val typ22Flags: IpeTyp22Flags,
    val passbackTimeMinutes: Int,
    val issueDate: ItsoDate,
    val expiryTime: Int,
    val autoRenewQuantity: Int,
    val classCode: Int,
    val validityCode: Int,
    val validityStartDts: ItsoDateTime?,
    val validityStartDate: ItsoDate?,
    val validityStartTime: Int?,
    val promotionCode: Int,
    val validOnDayCode: Int,
    val partySizeAdult: Int,
    val partySizeChild: Int,
    val partySizeConcession: Int,
    val amountPaid: PaymentAmount,
    val cpicc: Int?,
    val passDuration: Int?,
    val passDurationCode: Int?,
    val expiryDateSpDuration: Int?,
    val routeCode: ByteString?,
    val validAtOrFrom: Loc1?,
    val validTo: Loc1?,
    val identityDocument: IpeTyp22IdentityDocument?,
    val iin: String?,
    val valueRecordDataGroups: List<ValueRecordDataGroup>?,
) : IpeData {
    /**
     * The TYP 22 value records across every parsed VRDG copy, newest first, using the shared
     * value record ordering.
     */
    val valueRecords: List<IpeTyp22ValueRecord>
        get() = valueRecordDataGroups.orderedValueRecords()
}

// ITSO TS 1000-5:2025-03, Tables 30, 30a and 3.30: TYP22Flags. Bit 7 is RFU before IFR 3,
// where it becomes TreatmentOfExpiredSP.
@Serializable
data class IpeTyp22Flags(
    val raw: Int,
    val transferable: Boolean,
    val printTicket: Boolean,
    val printReceipt: Boolean,
    val treatmentOfExpiredSp: Boolean?,
    val offPeakOnly: Boolean,
    val validAmWeekdays: Boolean,
    val validPmWeekdays: Boolean,
    val validAmSaturdays: Boolean,
    val validPmSaturdays: Boolean,
    val validAmSundays: Boolean,
    val validPmSundays: Boolean,
    val validPublicHoliday: Boolean,
)

// ITSO TS 1000-5:2025-03, Tables 29, 29a and 3.29: TYP22ValueFlags.
@Serializable
data class IpeTyp22ValueFlags(
    val raw: Int,
    val autoRenewEnabled: Boolean,
    val storedTicketsEnabled: Boolean,
)

// ITSO TS 1000-5:2025-03, Tables 29, 29a and 3.29: one TYP 22 value record.
@Serializable
data class IpeTyp22ValueRecord(
    override val transactionType: TransactionType,
    override val transactionSequenceNumber: Int,
    override val dateTimeStamp: ItsoDateTime,
    override val isamIdModifier: ByteString,
    override val actionSequenceNumber: Int,
    val numberRemainingPasses: Int,
    val typ22ValueFlags: IpeTyp22ValueFlags,
    val expiryDateSp: ItsoDate,
    val expiryDateCurrent: ItsoDate,
) : ParsedValueRecord

// ITSO TS 1000-5:2025-03, Table 3.27 and clause 2.9.3.1: IdentityDocumentIDType selects how
// IdentityDocumentID is encoded. The raw code is kept alongside the decoded type so reserved
// future codes do not lose their original value.
@Serializable
data class IpeTyp22IdentityDocument(
    val rawType: Int,
    val type: IpeTyp22IdentityDocumentType,
    val length: Int,
    val value: ByteString,
)

enum class IpeTyp22IdentityDocumentType {
    NotUsed,
    Hex,
    Ascii,
    IpeEntryNumber,
    Reserved,
    ;

    companion object {
        fun fromCode(code: Int): IpeTyp22IdentityDocumentType =
            when (code) {
                0 -> NotUsed
                1 -> Hex
                2 -> Ascii
                3 -> IpeEntryNumber
                else -> Reserved
            }
    }
}
