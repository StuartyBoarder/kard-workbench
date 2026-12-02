package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.io.bytestring.ByteString

// ITSO TS 1000-5:2025-03, clause 2.10, Tables 31, 31a, 31b and 32, 32a, 32b: the typed contents
// of the TYP 23 IPE. Optional elements are null when their IPEBitMap bit is absent.
data class IpeTyp23(
    override val entryIndex: Int,
    override val entry: ItsoDirectoryEntry.Ipe,
    val formatRevision: Int,
    val ipeLengthBlocks: Int,
    val ipeBitMap: IpeTyp23BitMap,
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
    val amountPaidCurrencyCode: Currency,
    val amountPaid: Long,
    val amountPaidMethodOfPayment: PaymentMethod,
    val amountPaidVatSalesTax: Percentage,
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
) : IpeData

data class IpeTyp23BitMap(
    val raw: Int,
    val iinPresent: Boolean,
    val destination1Present: Boolean,
    val origin1Present: Boolean,
    val routeCodePresent: Boolean,
    val optionalGroupPresent: Boolean,
) {
    companion object {
        internal fun decode(
            raw: Int,
            ifr: Int,
        ) = IpeTyp23BitMap(
            raw = raw,
            iinPresent = raw and 0x01 != 0,
            destination1Present = raw and 0x02 != 0,
            origin1Present =
                if (ifr == 1) {
                    raw and 0x04 != 0
                } else {
                    raw and 0x02 != 0
                },
            routeCodePresent =
                if (ifr == 1) {
                    false
                } else {
                    raw and 0x02 != 0
                },
            optionalGroupPresent = raw and 0x08 != 0,
        )
    }
}
