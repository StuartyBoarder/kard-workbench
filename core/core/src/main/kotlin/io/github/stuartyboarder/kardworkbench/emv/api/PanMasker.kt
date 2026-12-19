package io.github.stuartyboarder.kardworkbench.emv.api

object PanMasker {
    // 13-19 digits, optionally separated by single spaces or dashes
    private val DIGIT_RUN = Regex("""\b\d(?:[ -]?\d){12,}\b""")

    fun mask(input: String): String =
        DIGIT_RUN.replace(input) { match ->
            val raw = match.value
            val digitIndices = raw.indices.filter { raw[it].isDigit() }
            val digits = digitIndices.map { raw[it] }.joinToString("")

            // Fast path: standard 13–19 digit PAN
            if (digits.length in 13..19) {
                return@replace if (isPlausiblePan(digits)) maskKeepingSeparators(raw) else raw
            }

            // Sliding window: scan longer runs (like raw hex dumps) for embedded PANs
            val chars = raw.toCharArray()
            var i = 0
            while (i <= digits.length - 13) {
                // 1. Check byte boundary BEFORE entering the inner length loop
                val isAtByteStart = (i == 0) || (raw[digitIndices[i] - 1] in charArrayOf(' ', '-'))
                if (!isAtByteStart) {
                    i++
                    continue
                }

                var matched = false
                val maxLen = minOf(19, digits.length - i)
                for (len in maxLen downTo 13) {
                    val candidate = digits.substring(i, i + len)
                    // 2. Use isPlausiblePan (BIN prefix + Luhn) to reject hex headers like 70 15 57 13
                    if (isPlausiblePan(candidate)) {
                        val subStart = digitIndices[i]
                        val subEnd = digitIndices[i + len - 1]
                        val maskedSub = maskKeepingSeparators(raw.substring(subStart, subEnd + 1))

                        maskedSub.forEachIndexed { offset, c -> chars[subStart + offset] = c }
                        i += len
                        matched = true
                        break
                    }
                }
                if (!matched) i++
            }
            String(chars)
        }

    private fun isPlausiblePan(digits: String): Boolean =
        luhnValid(digits) &&
            when (digits.length) {
                15 -> {
                    digits.startsWith("34") || digits.startsWith("37")
                } // Amex
                16 -> {
                    digits.startsWith("4") || // Visa
                        digits.take(2).toIntOrNull() in 51..55 || // Mastercard
                        digits.take(4).toIntOrNull() in 2221..2720 || // Mastercard
                        digits.startsWith("6011") || // Discover
                        digits.take(2).toIntOrNull() in 64..65 || // Discover
                        digits.take(4).toIntOrNull() in 3528..3589
                } // JCB
                13, 19 -> {
                    digits.startsWith("4")
                } // Visa 13/19-digit
                14 -> {
                    digits.take(2).toIntOrNull() in listOf(30, 36, 38, 39)
                } // Diners
                else -> {
                    false
                }
            }

    // Keeps first 6 and last 4 digits, masks the rest, preserves separators
    private fun maskKeepingSeparators(raw: String): String {
        val totalDigits = raw.count(Char::isDigit)
        var seen = 0
        return buildString {
            for (c in raw) {
                if (c.isDigit()) {
                    seen++
                    append(if (seen <= 6 || seen > totalDigits - 4) c else '*')
                } else {
                    append(c)
                }
            }
        }
    }

    private fun luhnValid(digits: String): Boolean {
        var sum = 0
        var alternate = false
        for (i in digits.indices.reversed()) {
            var n = digits[i] - '0'
            if (alternate) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            alternate = !alternate
        }
        return sum % 10 == 0
    }
}
