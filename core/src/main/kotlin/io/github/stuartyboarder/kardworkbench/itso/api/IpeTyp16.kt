package io.github.stuartyboarder.kardworkbench.itso.api

// ITSO TS 1000-5:2025-03, clause 2.7, Tables 22, 22a, 23 and 24: the typed contents of the
// ITSO ID and entitlement IPE. Optional elements are null when their IPEBitMap or IDFlags bit is
// absent; raw coded values are kept alongside decoded values where the spec does not define a
// portable presentation (for example two-digit birth years and network-specific location codes).
data class IpeTyp16(
    override val entryIndex: Int,
    override val entry: ItsoDirectoryEntry.Ipe,
    val formatRevision: Int,
    val ipeLengthBlocks: Int,
    val ipeBitMap: IpeTyp16BitMap,
    val removeDate: Int,
    val cpicc: Int,
    val idFlags: IpeTyp16IdFlags,
    val roundingFlagsEnable: Boolean,
    val passbackTimeMinutes: Int,
    val dateOfBirth: DateOfBirth?,
    val language: Language?,
    val holderId: Long,
    val roundingFlag: Boolean,
    val roundingValueFlag: Boolean,
    val entitlementStartDate: ItsoDate?,
    val entitlementExpiryDate: ItsoDate,
    val depositMethodOfPayment: PaymentMethod,
    val depositVatSalesTax: Percentage,
    val shellDepositMethodOfPayment: PaymentMethod,
    val shellDepositVatSalesTax: Percentage,
    val depositCurrency: Currency,
    val shellDepositCurrency: Currency,
    val depositAmount: Int,
    val shellDepositAmount: Int,
    val entitlementCode: Int,
    val concessionaryClass: Int,
    val secondaryHolderId: Long?,
    val forenameLength: Int?,
    val forename: String?,
    val surnameLength: Int?,
    val surname: String?,
    val halfDayOfWeek: Int?,
    val validAtOrFrom: String?,
    val validTo: String?,
    val iin: String?,
) : IpeData

data class IpeTyp16BitMap(
    val raw: Int,
    val iinPresent: Boolean,
    val secondaryHolderIdPresent: Boolean,
    val holderNamePresent: Boolean,
    val validityAreaPresent: Boolean,
    val validToPresent: Boolean,
)

data class IpeTyp16IdFlags(
    val raw: Int,
    val personalised: Boolean,
    val gender: Gender,
    val uri: Boolean,
    val companionAllowed: Boolean,
    val printTicket: Boolean,
    val depositRefundable: Boolean,
    val shellDepositRefundable: Boolean,
)
