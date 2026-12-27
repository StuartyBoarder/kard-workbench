package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.CapAccumulator
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Payload
import io.github.stuartyboarder.kardworkbench.itso.api.ParsedValueGroupExtension
import io.github.stuartyboarder.kardworkbench.itso.api.ValueGroupExtension
import io.github.stuartyboarder.kardworkbench.itso.api.ValueGroupExtensionParseFailureReason
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.io.bytestring.ByteString
import org.junit.jupiter.api.Test

@OptIn(ExperimentalStdlibApi::class)
class ValueGroupExtensionParserTest {
    // Rule 1, transaction type 2, then accumulators 100, 200, 300 and a day count of 4.
    private val reducedSet = "12" + "0064" + "00C8" + "012C" + "0004"

    // Rule 1, last fare 250, transaction type 2, then the same accumulators.
    private val fullSet = "100FA2" + "0064" + "00C8" + "012C" + "0004"

    // LOC1 short rail NLC "9813".
    private val location = "CB04" + "39383133"

    private fun bytes(hex: String) = ByteString(hex.hexToByteArray())

    @Test
    fun `decodes the reduced complex capping data set`() {
        // given 12 blocks: 4 header bytes, four 9 byte sets, a 6 byte location and 2 bytes of padding
        val data = bytes("3001" + "ABCD" + reducedSet.repeat(4) + location + "0000")

        // when
        val extension = data.parseValueGroupExtension()

        // then
        val reduced = extension.shouldBeInstanceOf<ParsedValueGroupExtension.ComplexCappingReduced>()
        reduced.capStrategyCode shouldBe 0xABCD
        reduced.accumulators shouldHaveSize 4
        reduced.accumulators.last() shouldBe
            CapAccumulator(
                rule = 1,
                lastFarePaidTransactionType = 2,
                uncapped = 100,
                dayCap = 200,
                multidayCap = 300,
                dayCount = 4,
            )
        reduced.location?.locationCode shouldBe Loc1Payload.ShortRailNlc("9813")
    }

    @Test
    fun `decodes the full complex capping data set with a location and time for each set`() {
        // given 19 blocks: 48 bytes of sets, two used locations and two zero filled ones
        val used = location + "000001"
        val unused = "0000" + "000000"
        val data = bytes("4C02" + "0001" + fullSet.repeat(4) + used + used + unused + unused)

        // when
        val extension = data.parseValueGroupExtension()

        // then
        val full = extension.shouldBeInstanceOf<ParsedValueGroupExtension.ComplexCappingFull>()
        full.accumulators.map { it.lastFarePaid } shouldBe List(4) { 250 }
        full.accumulators.map { it.uncapped } shouldBe List(4) { 100 }
        full.accumulators[1].location?.locationCode shouldBe Loc1Payload.ShortRailNlc("9813")
        full.accumulators[1].dateTimeStamp?.rawBits shouldBe 1
        full.accumulators[2].location.shouldBeNull()
    }

    @Test
    fun `keeps the bytes of other references as unparsed`() {
        // expect
        listOf("04030000", "05010000").forEach {
            bytes(it).parseValueGroupExtension() shouldBe
                ValueGroupExtension.Unparsed(bytes(it), ValueGroupExtensionParseFailureReason.UnsupportedReference)
        }
    }

    @Test
    fun `keeps the bytes of a VGXLength longer than the data as unparsed`() {
        // expect
        bytes("30010000").parseValueGroupExtension() shouldBe
            ValueGroupExtension.Unparsed(bytes("30010000"), ValueGroupExtensionParseFailureReason.MalformedData)
    }

    @Test
    fun `keeps the bytes of a VGXLength too short for its data set as unparsed`() {
        // expect
        bytes("0401ABCD").parseValueGroupExtension() shouldBe
            ValueGroupExtension.Unparsed(bytes("0401ABCD"), ValueGroupExtensionParseFailureReason.MalformedData)
    }
}
