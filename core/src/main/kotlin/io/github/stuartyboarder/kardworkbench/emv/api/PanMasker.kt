package io.github.stuartyboarder.kardworkbench.emv.api

object PanMasker {

    // 13-19 digits, optionally separated by single spaces or dashes
    private val PAN_CANDIDATE = Regex("""\b\d(?:[ -]?\d){12,18}\b""")

    fun mask(input: String): String =
        PAN_CANDIDATE.replace(input) { match ->
            val digits = match.value.filter(Char::isDigit)
            if (digits.length in 13..19 && luhnValid(digits)) {
                maskKeepingSeparators(match.value)
            } else {
                match.value // not a PAN, leave untouched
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
