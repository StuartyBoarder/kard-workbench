package io.github.stuartyboarder.kardworkbench.emv.internal

import com.github.devnied.emvnfccard.iso7816emv.EmvTags
import com.github.devnied.emvnfccard.iso7816emv.ITag
import com.github.devnied.emvnfccard.iso7816emv.TagAndLength
import io.github.stuartyboarder.kardworkbench.util.toHex
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class TransitTerminalTest {
    private val terminal = TransitTerminal()

    @ParameterizedTest(name = "{0}")
    @CsvSource(
        "terminal transaction qualifiers, TERMINAL_TRANSACTION_QUALIFIERS, 4, 27804000",
        "padded terminal country code, TERMINAL_COUNTRY_CODE, 2, 0826",
        "right-aligned terminal country code, TERMINAL_COUNTRY_CODE, 3, 000826",
        "padded transaction currency code, TRANSACTION_CURRENCY_CODE, 2, 0826",
        "unhandled tag, PAN, 4, 00000000",
        "purchase transaction type, TRANSACTION_TYPE, 1, 00",
        "zero amount, AMOUNT_AUTHORISED_NUMERIC, 2, 0000",
        "transaction type alias, TERMINAL_TRANSACTION_TYPE, 1, 00",
        "other amount alias, AMOUNT_OTHER_NUMERIC, 2, 0000",
        "truncated value, TERMINAL_TRANSACTION_QUALIFIERS, 2, 2780",
        "zero length, TERMINAL_TRANSACTION_QUALIFIERS, 0, ''",
    )
    fun `constructs the expected value for a tag and length`(
        description: String,
        tagName: String,
        length: Int,
        expected: String,
    ) {
        // when
        val value = terminal.constructValue(TagAndLength(tag(tagName), length))

        // then
        value.toHex() shouldBe expected
    }

    @Test
    fun `fills an unpredictable number with the requested number of bytes`() {
        // when
        val value = terminal.constructValue(TagAndLength(EmvTags.UNPREDICTABLE_NUMBER, 8))

        // then
        value.size shouldBe 8
    }

    private fun tag(name: String): ITag = EmvTags::class.java.getField(name).get(null) as ITag
}
