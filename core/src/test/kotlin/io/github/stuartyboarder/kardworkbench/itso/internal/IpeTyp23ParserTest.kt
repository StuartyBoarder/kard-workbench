package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Payload
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Type
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.io.bytestring.ByteString
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

private fun parseTyp23(payload: ByteString) = parseIpeTyp23(entryIndex = 1, entry = ipeDirEntry(23), payload = payload)

class IpeTyp23ParserTest {
    @Nested
    inner class IpeTyp23FormatRevision1 {
        @Test
        fun `parses a typ 23 ifr 1 with no optional fields`() {
            // when
            val result = parseTyp23(typ23Payload(0, 1, OptionalElements()))

            // then
            result.shouldBeTypeOf<IpeTyp23>()
            assertSoftly(result) {
                partySizeAdult shouldBe 1
                partySizeChild shouldBe 2
                partySizeConcession shouldBe 3
                origin1.shouldBeNull()
                destination1.shouldBeNull()
                routeCode.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses a typ 23 ifr 1 with all optional fields`() {
            // when
            val result =
                parseTyp23(
                    typ23Payload(
                        0x0F,
                        1,
                        OptionalElements(
                            OptionalGroup(""),
                            "CB0430303030",
                            "CB0431313131",
                            iin = "633597"
                        ),
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp23>()
            assertSoftly(result) {
                partySizeAdult shouldBe 1
                partySizeChild shouldBe 2
                partySizeConcession shouldBe 3
                origin1 shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("0000"))
                destination1 shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                routeCode.shouldBeNull()
                iin shouldBe "633597"
            }
        }
    }

    @Nested
    inner class IpeTyp23FormatRevision2 {
        @Test
        fun `parses a typ 23 ifr 2 with no optional fields`() {
            // when
            val result = parseTyp23(typ23Payload(0, 2, OptionalElements()))

            // then
            result.shouldBeTypeOf<IpeTyp23>()
            assertSoftly(result) {
                partySizeAdult shouldBe 1
                partySizeChild shouldBe 2
                partySizeConcession shouldBe 3
                origin1.shouldBeNull()
                destination1.shouldBeNull()
                routeCode.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses a typ 23 ifr 2 with all optional fields`() {
            // when
            val result =
                parseTyp23(
                    typ23Payload(
                        0x0F,
                        2,
                        OptionalElements(
                            OptionalGroup(""),
                            "CB0430303030",
                            "CB0431313131",
                            "0102030405",
                            "633597"
                        ),
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp23>()
            assertSoftly(result) {
                partySizeAdult shouldBe 1
                partySizeChild shouldBe 2
                partySizeConcession shouldBe 3
                routeCode shouldBe ByteString(1, 2, 3, 4, 5)
                origin1 shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("0000"))
                destination1 shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                iin shouldBe "633597"
            }
        }
    }

    @Nested
    inner class IpeTyp23FormatRevision3 {
        @Test
        fun `parses a typ 23 ifr 3 with no optional fields`() {
            // when
            val result = parseTyp23(typ23Payload(0, 3, OptionalElements()))

            // then
            result.shouldBeTypeOf<IpeTyp23>()
            assertSoftly(result) {
                partySizeAdult shouldBe 1
                partySizeChild shouldBe 2
                partySizeConcession shouldBe 3
                origin1.shouldBeNull()
                destination1.shouldBeNull()
                routeCode.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses a typ 23 ifr 3 with all optional fields`() {
            // when
            val result =
                parseTyp23(
                    typ23Payload(
                        0x0F,
                        3,
                        OptionalElements(
                            OptionalGroup(""),
                            "CB0430303030",
                            "CB0431313131",
                            "0102030405",
                            "633597"
                        ),
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp23>()
            assertSoftly(result) {
                partySizeAdult shouldBe 1
                partySizeChild shouldBe 2
                partySizeConcession shouldBe 3
                routeCode shouldBe ByteString(1, 2, 3, 4, 5)
                origin1 shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("0000"))
                destination1 shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                iin shouldBe "633597"
            }
        }
    }

    private data class OptionalElements(
        val optionalGroup: OptionalGroup? = null,
        val origin1: String? = null,
        val destination1: String? = null,
        val routeCode: String? = null,
        val iin: String? = null,
    )

    private data class OptionalGroup(
        val dummy: String,
    )

    private fun typ23Payload(
        bitMap: Int,
        ifr: Int,
        optional: OptionalElements,
    ) = ByteString(
        IpeBuilder()
            .apply {
                if (ifr > 1) {
                    val fields = listOf(optional.routeCode, optional.destination1, optional.origin1)
                    require(fields.all { it == null } || fields.none { it == null }) {
                        "routeCode, destination1, and origin1 must all be present or all be null"
                    }
                }
                appendBits(0, 6) // IPELength
                appendBits(bitMap, 6) // IPEBitMap
                appendBits(ifr, 4) // IPEFormatRevision
                appendByte(14) // RemoveDate
                appendBytes(0x12, 0x34) // ProductRetailer
                appendByte(0) // TYP23Flags
                appendBits(0, 2) // RFU
                appendBits(0, 6) // PassbackTime
                appendBits(0, 2) // RFU
                appendBits(0, 14) // IssueDate
                if (ifr == 3) {
                    appendBytes(0, 0, 0) // ValidityStartDTS
                }
                appendBits(0, 5) // ValidityCode
                appendBits(0, 11) // ExpiryTime
                appendBits(0, 5) // RFU
                appendBits(0, 3) // Class
                appendByte(1) // PartySizeAdult
                appendByte(2) // PartySizeChild
                appendByte(3) // PartySizeConcession
                appendBits(0, 4) // RFU
                appendBits(0, 4) // AmountPaidCurrencyCode
                if (ifr == 1) {
                    appendBytes(0, 0) // AmountPaid
                } else {
                    appendWord(0) // AmountPaid
                }
                appendBits(0, 4) // AmountPaidMethodOfPayment
                appendBits(0, 12) // AmountPaidVATSalesTax
                appendWord(0) // PhotocardNumber
                appendByte(0) // PromotionCode
                appendBytes(0, 0) // CPICC
                if (ifr == 3) {
                    appendByte(0) // AutoRenewQuantity
                }
                optional.optionalGroup?.let {
                    appendBits(0, 4) // RFU
                    appendBits(0, 4) // TYP23Mode
                    appendByte(0) // MaxTransfers
                    appendByte(0) // TimeLimit
                    if (ifr == 1 || ifr == 2) {
                        appendBytes(0, 0) // ValueOfRideJourney
                    } else {
                        appendWord(0) // ValueOfRideJourney
                    }
                    appendBits(0, 4) // RFU
                    appendBits(0, 4) // ValueOfRideJourneyCurrencyCode
                }
                optional.routeCode?.let { appendHex(it) }
                optional.origin1?.let { appendHex(it) }
                optional.destination1?.let { appendHex(it) }

                val bodyBytes = (bitOffset + 7) / 8
                val unpaddedBytes = bodyBytes + if (optional.iin != null) 3 else 0
                val totalBytes = (unpaddedBytes + 3) / 4 * 4
                this.bitOffset = (totalBytes - 3) * 8

                optional.iin?.let { appendHex(it) }

                val ipeLength = totalBytes / 4
                writeBitsAt(targetBitOffset = 0, value = ipeLength, count = 6)
            }.bytes,
    )
}
