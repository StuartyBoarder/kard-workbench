package io.github.stuartyboarder.kardworkbench.itso.api

import java.time.LocalDate

// ITSO TS 1000-5:2025-03, clause 2.7, Tables 22, 22a, 23 and 24: the typed contents of the
// ITSO ID and entitlement IPE. Optional elements are null when their IPEBitMap or IDFlags bit is
// absent; raw coded values are kept alongside decoded values where the spec does not define a
// portable presentation (for example two-digit birth years and network-specific location codes).
data class ItsoIpeTyp16(
    override val entryIndex: Int,
    override val entry: ItsoDirectoryEntry.Ipe,
    val formatRevision: Int,
    val ipeLengthBlocks: Int,
    val ipeBitMap: ItsoIpeTyp16BitMap,
    val removeDate: Int,
    val cpicc: Int,
    val idFlags: ItsoIpeTyp16IdFlags,
    val roundingFlagsEnable: Boolean,
    val roundingFlagsRfu: Boolean,
    val passbackTimeMinutes: Int,
    val dateOfBirth: ItsoDateOfBirth?,
    val language: ItsoLanguage?,
    val holderId: Long,
    val roundingFlag: Boolean,
    val roundingValueFlag: Boolean,
    val entitlementStartDate: ItsoDate?,
    val entitlementExpiryDate: ItsoDate,
    val formatRfu: Int?,
    val depositMethodOfPayment: ItsoPaymentMethod,
    val depositVatSalesTax: ItsoPercentage,
    val shellDepositMethodOfPayment: ItsoPaymentMethod,
    val shellDepositVatSalesTax: ItsoPercentage,
    val depositCurrency: ItsoCurrency,
    val shellDepositCurrency: ItsoCurrency,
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
    val paddingBytes: Int,
) : ItsoIpeData {
    internal class Builder(
        private val entryIndex: Int,
        private val entry: ItsoDirectoryEntry.Ipe,
    ) {
        var formatRevision: Int? = null
        var ipeLengthBlocks: Int? = null
        var ipeBitMap: ItsoIpeTyp16BitMap? = null
        var removeDate: Int? = null
        var cpicc: Int? = null
        var idFlags: ItsoIpeTyp16IdFlags? = null
        var roundingFlagsEnable: Boolean? = null
        var roundingFlagsRfu: Boolean? = null
        var passbackTimeMinutes: Int? = null
        var dateOfBirth: ItsoDateOfBirth? = null
        var language: ItsoLanguage? = null
        var holderId: Long? = null
        var roundingFlag: Boolean? = null
        var roundingValueFlag: Boolean? = null
        var entitlementStartDate: ItsoDate? = null
        var entitlementExpiryDate: ItsoDate? = null
        var formatRfu: Int? = null
        var depositMethodOfPayment: ItsoPaymentMethod? = null
        var depositVatSalesTax: ItsoPercentage? = null
        var shellDepositMethodOfPayment: ItsoPaymentMethod? = null
        var shellDepositVatSalesTax: ItsoPercentage? = null
        var depositCurrency: ItsoCurrency? = null
        var shellDepositCurrency: ItsoCurrency? = null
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
        var paddingBytes: Int? = null

        fun build(): ItsoIpeTyp16 =
            ItsoIpeTyp16(
                entryIndex = entryIndex,
                entry = entry,
                formatRevision = required("formatRevision", formatRevision),
                ipeLengthBlocks = required("ipeLengthBlocks", ipeLengthBlocks),
                ipeBitMap = required("ipeBitMap", ipeBitMap),
                removeDate = required("removeDate", removeDate),
                cpicc = required("cpicc", cpicc),
                idFlags = required("idFlags", idFlags),
                roundingFlagsEnable = required("roundingFlagsEnable", roundingFlagsEnable),
                roundingFlagsRfu = required("roundingFlagsRfu", roundingFlagsRfu),
                passbackTimeMinutes = required("passbackTimeMinutes", passbackTimeMinutes),
                dateOfBirth = dateOfBirth,
                language = language,
                holderId = required("holderId", holderId),
                roundingFlag = required("roundingFlag", roundingFlag),
                roundingValueFlag = required("roundingValueFlag", roundingValueFlag),
                entitlementStartDate = entitlementStartDate,
                entitlementExpiryDate = required("entitlementExpiryDate", entitlementExpiryDate),
                formatRfu = formatRfu,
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
                paddingBytes = required("paddingBytes", paddingBytes),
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
    configure: ItsoIpeTyp16.Builder.() -> Unit,
): ItsoIpeTyp16.Builder = ItsoIpeTyp16.Builder(entryIndex, entry).apply(configure)

data class ItsoIpeTyp16BitMap(
    val raw: Int,
    val iinPresent: Boolean,
    val secondaryHolderIdPresent: Boolean,
    val holderNamePresent: Boolean,
    val validityAreaPresent: Boolean,
    val validToPresent: Boolean,
)

data class ItsoIpeTyp16IdFlags(
    val raw: Int,
    val personalised: Boolean,
    val gender: ItsoGender,
    val uri: Boolean,
    val companionAllowed: Boolean,
    val printTicket: Boolean,
    val depositRefundable: Boolean,
    val shellDepositRefundable: Boolean,
)

enum class ItsoGender {
    NotKnown,
    Male,
    Female,
    NotSpecified,
}

data class ItsoDateOfBirth(
    val year: Int,
    val month: Int,
    val day: Int,
    val rawBcd: String,
) {
    val localDate: LocalDate get() = LocalDate.of(year, month, day)

    override fun toString(): String = "%04d-%02d-%02d".format(year, month, day)
}

data class ItsoLanguage(
    val code: Int,
    val isoCode: String?,
) {
    override fun toString(): String = isoCode?.let { "$it ($code)" } ?: "unknown language ($code)"

    companion object {
        // ITSO TS 1000-5:2025-03, Annex A.24: ITSO code 1 starts the list; 0 and 187..255 are RFU.
        private const val ISO_CODES =
            "ab,om,aa,af,ak,sq,am,ar,hy,as,av,ae,ay,az,bm,ba,eu,be,bn,dz,bh,bi,bs,br,bg,my,km," +
                "es,ca,ch,ce,ny,zh,za,,cv,kw,co,cr,hr,cs,da,ni,en,eo,et,ee,fo,fj,fi,fr,fy,ff,gd," +
                "gi,lg,ka,de,ki,kl,gn,gu,ha,he,hz,hi,ho,hu,is,ig,,id,ie,ga,it,ja,jv,kn,kr,ks,kk," +
                "ki,rw,rn,sw,kv,kg,ko,ku,kj,ky,lo,la,lv,ln,lt,ia,iu,ik,lu,lg,lb,mk,mg,ms,ml,dv," +
                "mt,gv,mi,mr,mh,el,mo,mn,na,nv,ng,ne,nd,se,no,nb,nn,oc,oj,or,os,pi,ps,fa,pl,pt," +
                "pa,qu,rm,ro,ru,rw,sm,sg,sa,sc,sr,sh,st,tn,sn,sd,si,sk,sl,so,nr,es,su,sw,ss,sv," +
                "tl,ty,tg,ta,tt,te,th,bo,ti,to,ts,tr,tk,tw,ug,uk,ur,uz,ve,vi,vo,wa,cy,wo,xh,yi,yo"

        private val isoCodes = ISO_CODES.split(',')

        fun fromCode(code: Int): ItsoLanguage =
            ItsoLanguage(
                code = code,
                isoCode = isoCodes.getOrNull(code - 1)?.takeIf { it.isNotEmpty() },
            )
    }
}

sealed interface ItsoPaymentMethod {
    val code: Int

    enum class Known(
        override val code: Int,
    ) : ItsoPaymentMethod {
        Unspecified(0),
        Cash(1),
        Cheque(2),
        CreditDebitCard(3),
        Iep(4),
        Cta(5),
        DirectDebitOffline(6),
        Invoicing(7),
        StoredTravelRights(8),
        LoyaltyRedemption(9),
        Token(10),
        MembershipBenefit(11),
        AutoRenew(12),
        Warrant(13),
        Voucher(14),
    }

    data class Unknown(
        override val code: Int,
    ) : ItsoPaymentMethod

    companion object {
        fun fromCode(code: Int): ItsoPaymentMethod = Known.entries.firstOrNull { it.code == code } ?: Unknown(code)
    }
}

data class ItsoPercentage(
    val hundredths: Int,
) {
    override fun toString(): String = "${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')}%"
}

data class ItsoCurrency(
    val raw: Int,
    val type: Type,
    val scale: Scale,
) {
    enum class Type {
        Local,
        Global,
        Tokens,
        ProductOwnerTokens,
    }

    enum class Scale(
        val multiplier: Int,
    ) {
        One(1),
        Ten(10),
        Hundred(100),
        Thousand(1000),
    }

    companion object {
        fun fromNibble(nibble: Int): ItsoCurrency {
            require(nibble in 0..0x0F)
            return ItsoCurrency(
                raw = nibble,
                type = Type.entries[nibble and 0x03],
                scale = Scale.entries[(nibble shr 2) and 0x03],
            )
        }
    }
}
