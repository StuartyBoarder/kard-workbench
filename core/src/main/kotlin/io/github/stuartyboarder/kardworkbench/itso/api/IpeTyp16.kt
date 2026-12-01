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
) : IpeData {
    internal class Builder(
        private val entryIndex: Int,
        private val entry: ItsoDirectoryEntry.Ipe,
    ) {
        var formatRevision: Int? = null
        var ipeLengthBlocks: Int? = null
        var ipeBitMap: IpeTyp16BitMap? = null
        var removeDate: Int? = null
        var cpicc: Int? = null
        var idFlags: IpeTyp16IdFlags? = null
        var roundingFlagsEnable: Boolean? = null
        var passbackTimeMinutes: Int? = null
        var dateOfBirth: DateOfBirth? = null
        var language: Language? = null
        var holderId: Long? = null
        var roundingFlag: Boolean? = null
        var roundingValueFlag: Boolean? = null
        var entitlementStartDate: ItsoDate? = null
        var entitlementExpiryDate: ItsoDate? = null
        var depositMethodOfPayment: PaymentMethod? = null
        var depositVatSalesTax: Percentage? = null
        var shellDepositMethodOfPayment: PaymentMethod? = null
        var shellDepositVatSalesTax: Percentage? = null
        var depositCurrency: Currency? = null
        var shellDepositCurrency: Currency? = null
        var depositAmount: Int? = null
        var shellDepositAmount: Int? = null
        var entitlementCode: Int? = null
        var concessionaryClass: Int? = null
        var secondaryHolderId: Long? = null
        var forenameLength: Int? = null
        var forename: String? = null
        var surnameLength: Int? = null
        var surname: String? = null
        var halfDayOfWeek: Int? = null
        var validAtOrFrom: String? = null
        var validTo: String? = null
        var iin: String? = null

        fun build(): IpeTyp16 =
            IpeTyp16(
                entryIndex = entryIndex,
                entry = entry,
                formatRevision = required("formatRevision", formatRevision),
                ipeLengthBlocks = required("ipeLengthBlocks", ipeLengthBlocks),
                ipeBitMap = required("ipeBitMap", ipeBitMap),
                removeDate = required("removeDate", removeDate),
                cpicc = required("cpicc", cpicc),
                idFlags = required("idFlags", idFlags),
                roundingFlagsEnable = required("roundingFlagsEnable", roundingFlagsEnable),
                passbackTimeMinutes = required("passbackTimeMinutes", passbackTimeMinutes),
                dateOfBirth = dateOfBirth,
                language = language,
                holderId = required("holderId", holderId),
                roundingFlag = required("roundingFlag", roundingFlag),
                roundingValueFlag = required("roundingValueFlag", roundingValueFlag),
                entitlementStartDate = entitlementStartDate,
                entitlementExpiryDate = required("entitlementExpiryDate", entitlementExpiryDate),
                depositMethodOfPayment =
                    required("depositMethodOfPayment", depositMethodOfPayment),
                depositVatSalesTax = required("depositVatSalesTax", depositVatSalesTax),
                shellDepositMethodOfPayment =
                    required("shellDepositMethodOfPayment", shellDepositMethodOfPayment),
                shellDepositVatSalesTax =
                    required("shellDepositVatSalesTax", shellDepositVatSalesTax),
                depositCurrency = required("depositCurrency", depositCurrency),
                shellDepositCurrency = required("shellDepositCurrency", shellDepositCurrency),
                depositAmount = required("depositAmount", depositAmount),
                shellDepositAmount = required("shellDepositAmount", shellDepositAmount),
                entitlementCode = required("entitlementCode", entitlementCode),
                concessionaryClass = required("concessionaryClass", concessionaryClass),
                secondaryHolderId = secondaryHolderId,
                forenameLength = forenameLength,
                forename = forename,
                surnameLength = surnameLength,
                surname = surname,
                halfDayOfWeek = halfDayOfWeek,
                validAtOrFrom = validAtOrFrom,
                validTo = validTo,
                iin = iin,
            )

        private fun <T> required(
            name: String,
            value: T?,
        ): T = requireNotNull(value) { "$name must be set before building ItsoIpeTyp16" }
    }
}

internal fun ipeBuilder(
    entryIndex: Int,
    entry: ItsoDirectoryEntry.Ipe,
    configure: IpeTyp16.Builder.() -> Unit,
): IpeTyp16.Builder = IpeTyp16.Builder(entryIndex, entry).apply(configure)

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
