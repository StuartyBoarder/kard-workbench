package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

private const val BLOCK_SIZE = 4

@Serializable
data class IpeHeader(
    val length: Int,
    val bitMap: Int,
    val formatRevision: Int,
) {
    val byteLength = length * BLOCK_SIZE
}

// ITSO TS 1000-2:2025-03, clause 7.2, Table 13: the value header shared by every Value Record
// Data Group. VGLength and VGFormatRevision have different meanings from their IPE counterparts.
@Serializable
data class ValueGroupHeader(
    val length: Int,
    val bitMap: Int,
    val formatRevision: Int,
) {
    val byteLength = length * BLOCK_SIZE
}

// ITSO TS 1000-5:2025-03, Table 24/24a: Gender1/Gender2 are IDFlags flag IDs 1 and 2
// (bit 1 = Gender1, bit 2 = Gender2). Encoded value is (Gender2, Gender1): 0=not known,
// 1=male, 2=female, 3=not specified.
enum class Gender {
    NotKnown,
    Male,
    Female,
    NotSpecified,
    ;

    companion object {
        fun fromCode(code: Int): Gender =
            when (code) {
                0x01 -> Male
                0x02 -> Female
                0x03 -> NotSpecified
                else -> NotKnown
            }
    }
}

@Serializable(with = PaymentMethodSerializer::class)
sealed interface PaymentMethod {
    val code: Int

    @Serializable
    enum class Known(
        override val code: Int,
    ) : PaymentMethod {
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

    @Serializable
    data class Unknown(
        override val code: Int,
    ) : PaymentMethod

    companion object {
        fun fromCode(code: Int): PaymentMethod = Known.entries.firstOrNull { it.code == code } ?: Unknown(code)
    }
}

@Serializable
data class DateOfBirth(
    val year: Int,
    val month: Int,
    val day: Int,
    val rawBcd: String,
) {
    val localDate: LocalDate get() = LocalDate(year, month, day)
}

@Serializable
data class Language(
    val code: Int,
    val isoCode: String?,
) {
    companion object {
        // ITSO TS 1000-5:2025-03, Annex A.24: ITSO code 1 starts the list; 0 and 188..255 are RFU.
        private const val ISO_CODES =
            "ab,om,aa,af,ak,sq,am,ar,hy,as,av,ae,ay,az,bm,ba,eu,be,bn,dz,bh,bi,bs,br,bg,my,km," +
                "es,ca,ch,ce,ny,zh,za,cu,cv,kw,co,cr,hr,cs,da,nl,en,eo,et,ee,fo,fj,fi,fr,fy,ff,gd," +
                "gl,lg,ka,de,ki,kl,gn,gu,ha,he,hz,hi,ho,hu,is,io,ig,id,ie,ga,it,ja,jv,kn,kr,ks,kk," +
                "ki,rw,rn,sw,kv,kg,ko,ku,kj,ky,lo,la,lv,ln,lt,ia,iu,ik,lu,lg,lb,mk,mg,ms,ml,dv," +
                "mt,gv,mi,mr,mh,el,mo,mn,na,nv,ng,ne,nd,se,no,nb,nn,oc,oj,or,os,pi,ps,fa,pl,pt," +
                "pa,qu,rm,ro,ru,rw,sm,sg,sa,sc,sr,sh,st,tn,sn,sd,si,sk,sl,so,nr,es,su,sw,ss,sv," +
                "tl,ty,tg,ta,tt,te,th,bo,ti,to,ts,tr,tk,tw,ug,uk,ur,uz,ve,vi,vo,wa,cy,wo,xh,yi,yo,zu"

        private val isoCodes = ISO_CODES.split(',')

        fun fromCode(code: Int): Language =
            Language(
                code = code,
                isoCode = isoCodes.getOrNull(code - 1)?.takeIf { it.isNotEmpty() },
            )
    }
}

@Serializable
data class Percentage(
    val hundredths: Int,
)

@Serializable
data class Currency(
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
        fun fromNibble(nibble: Int): Currency {
            require(nibble in 0..0x0F)
            return Currency(
                raw = nibble,
                type = Type.entries[nibble and 0x03],
                scale = Scale.entries[(nibble shr 2) and 0x03],
            )
        }
    }
}

/**
 * An ITSO DATE data element, used by the shell and IPE expiry fields.
 *
 * ITSO TS 1000-2:2025-03, Tables 1 and 9, code these fields as 14-bit DATE values.
 * EN 1545-1:2015 clause 6.16 defines DateStamp as days relative to 1 January
 * 1997 (day 0), so values 1..16383 decode to 2 January 1997..9 November 2041.
 *
 * ITSO TS 1000-1:2025-03, Table 3, overrides zero to mean 10 November 2041 - a
 * far-future sentinel rather than a usable expiry. That sentinel, and any value
 * outside the 14-bit range, is represented as [Invalid] with its raw bits kept.
 */
@Serializable
sealed interface ItsoDate {
    val rawBits: Int

    val rawHex: String
        get() = rawBits.toString(16).uppercase().padStart(4, '0')

    @Serializable
    data class Valid(
        val date: LocalDate,
        override val rawBits: Int,
    ) : ItsoDate {
        override fun toString(): String = "$date"
    }

    data object NeverExpires : ItsoDate {
        override val rawBits: Int
            get() = 0

        override fun toString() = "Never expires"
    }

    @Serializable
    data class Invalid(
        override val rawBits: Int,
    ) : ItsoDate {
        override fun toString(): String = "invalid ($rawHex)"
    }
}

/**
 * An ITSO DTS (DateTimeStamp) data element, used by the directory log entry.
 *
 * ITSO TS 1000-2:2025-03, Table 16, codes this field as a three-byte DTS value.
 * ITSO TS 1000-1:2025-03, clause 6 and Annex A, define DTS as a signed 24-bit
 * count of minutes from 24 November 2028 at 20:16. Negative values use two's
 * complement and every 24-bit value is a valid timestamp; [Invalid] is only
 * reached if a caller supplies a value wider than 24 bits.
 */
@Serializable
sealed interface ItsoDateTime {
    val rawBits: Int

    val rawHex: String
        get() = rawBits.toString(16).uppercase().padStart(6, '0')

    @Serializable
    data class Valid(
        val value: LocalDateTime,
        override val rawBits: Int,
    ) : ItsoDateTime {
        override fun toString(): String = "$value"
    }

    @Serializable
    data class Invalid(
        override val rawBits: Int,
    ) : ItsoDateTime {
        override fun toString(): String = "invalid ($rawHex)"
    }
}

@Serializable
data class Name(
    val length: Int,
    val value: String,
)

@Serializable
data class PaymentAmount(
    val amount: Long,
    val currency: Currency,
    val methodOfPayment: PaymentMethod,
    val vatSalesTax: Percentage,
)

@Serializable
data class Amount(
    val amount: Long,
    val currency: Currency,
) {
    override fun toString(): String {
        // 1. Scale up to total minor units (pence), using BigDecimal to avoid Long overflow
        val totalMinorUnits =
            BigDecimal
                .valueOf(amount)
                .multiply(BigDecimal.valueOf(currency.scale.multiplier.toLong()))

        // 2. Convert minor units (pence) to major units (pounds) by shifting 2 decimal places
        val majorAmount = totalMinorUnits.movePointLeft(2)

        return when (currency.type) {
            Currency.Type.Local -> NumberFormat.getCurrencyInstance(Locale.UK).format(majorAmount)
            Currency.Type.Global -> NumberFormat.getCurrencyInstance(Locale.US).format(majorAmount)
            Currency.Type.Tokens -> "${majorAmount.stripTrailingZeros().toPlainString()} Tokens"
            Currency.Type.ProductOwnerTokens -> "${majorAmount.stripTrailingZeros().toPlainString()} PO Tokens"
        }
    }
}

// ITSO TS 1000-5:2025-03, A.20: TransactionType = EventTypeCode (ENUMERATED, 0..31).
// Entries are declared in spec order, so each ordinal is its encoded value.
enum class TransactionType {
    NotSpecified, // 0
    Sale, // 1
    ValidationOutwardJourneyIfReturnTicket, // 2
    UndoPreviousEventWithoutRefund, // 3
    StrLoad, // 4
    StrAutoload, // 5
    ValidationReturnJourney, // 6
    StrDebit, // 7
    Exchange, // 8
    RedeemLoyaltyPoints, // 9
    UndoPreviousEventWithRefund, // 10
    CheckIn, // 11
    CheckOut, // 12
    ActivateStoredTicket, // 13
    RecordOfMultipleLegJourney, // 14
    CtaPaymentReceived, // 15
    CheckInTransfer, // 16
    BeInTransfer, // 17
    UserModification, // 18
    Consumed, // 19
    MarkedAsBlocked, // 20
    UndoBlocking, // 21
    BeIn, // 22
    BeOut, // 23
    Interruption, // 24
    RefundAuthorised, // 25
    RfuCen1, // 26
    RfuCen2, // 27
    RfuCen3, // 28
    NetworkIdSpecific1, // 29
    NetworkIdSpecific2, // 30
    NetworkIdSpecific3, // 31
    ;

    companion object {
        fun fromCode(code: Int): TransactionType = entries.getOrElse(code) { NotSpecified }
    }
}
