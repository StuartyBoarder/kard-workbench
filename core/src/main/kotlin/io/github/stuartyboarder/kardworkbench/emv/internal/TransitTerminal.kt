package io.github.stuartyboarder.kardworkbench.emv.internal

import com.github.devnied.emvnfccard.iso7816emv.EmvTags
import com.github.devnied.emvnfccard.iso7816emv.ITerminal
import com.github.devnied.emvnfccard.iso7816emv.TagAndLength
import com.github.devnied.emvnfccard.model.enums.CountryCodeEnum
import com.github.devnied.emvnfccard.model.enums.CurrencyEnum
import com.github.devnied.emvnfccard.model.enums.TransactionTypeEnum
import fr.devnied.bitlib.BytesUtils
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date

internal class TransitTerminal : ITerminal {
    override fun constructValue(pTagAndLength: TagAndLength): ByteArray {
        val tag = pTagAndLength.tag
        val length = pTagAndLength.length
        val value =
            when (tag) {
                EmvTags.TERMINAL_TRANSACTION_QUALIFIERS -> {
                    byteArrayOf(0x27, 0x80.toByte(), 0x40, 0x00)
                }
                EmvTags.TERMINAL_COUNTRY_CODE -> {
                    numericValue(countryCode.numeric, length)
                }
                EmvTags.TRANSACTION_CURRENCY_CODE -> {
                    numericValue(CurrencyEnum.find(countryCode, CurrencyEnum.GBP).isoCodeNumeric, length)
                }
                EmvTags.TRANSACTION_DATE -> {
                    BytesUtils.fromString(SimpleDateFormat("yyMMdd").format(Date()))
                }
                EmvTags.TRANSACTION_TYPE, EmvTags.TERMINAL_TRANSACTION_TYPE -> {
                    byteArrayOf(TransactionTypeEnum.PURCHASE.key.toByte())
                }
                EmvTags.AMOUNT_AUTHORISED_NUMERIC, EmvTags.AMOUNT_OTHER_NUMERIC -> {
                    BytesUtils.fromString("00")
                }
                EmvTags.UNPREDICTABLE_NUMBER -> {
                    ByteArray(length).also(random::nextBytes)
                }
                else -> {
                    ByteArray(0)
                }
            }
        return rightAlign(value, length)
    }

    private fun numericValue(
        number: Int,
        length: Int,
    ): ByteArray = BytesUtils.fromString(number.toString().padStart(length * 2, '0'))

    private fun rightAlign(
        value: ByteArray,
        length: Int,
    ): ByteArray =
        ByteArray(length).also { result ->
            val size = minOf(value.size, length)
            value.copyInto(result, destinationOffset = length - size, endIndex = size)
        }

    companion object {
        private val random = SecureRandom()
        private val countryCode = CountryCodeEnum.GB
    }
}
