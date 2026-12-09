package io.github.stuartyboarder.kardworkbench.emv.internal

import com.github.devnied.emvnfccard.model.EmvCard
import io.github.stuartyboarder.kardworkbench.emv.api.EmvApplicationSummary
import io.github.stuartyboarder.kardworkbench.emv.api.EmvCardSummary
import kotlinx.datetime.LocalDate
import java.time.ZoneOffset

private const val PAN_VISIBLE_PREFIX = 6
private const val PAN_VISIBLE_SUFFIX = 4
private const val MASK = "*"

/**
 * Keeps the first six and last four digits and masks the rest. A PAN too short to keep
 * both ends is masked entirely. Returns null when there is no PAN.
 */
internal fun maskPan(pan: String?): String? {
    val digits = pan?.filter { it.isDigit() }?.takeIf { it.isNotEmpty() } ?: return null
    val hidden = digits.length - PAN_VISIBLE_PREFIX - PAN_VISIBLE_SUFFIX
    return if (hidden < 1) {
        MASK.repeat(digits.length)
    } else {
        digits.take(PAN_VISIBLE_PREFIX) + MASK.repeat(hidden) + digits.takeLast(PAN_VISIBLE_SUFFIX)
    }
}

internal fun EmvCard.toSummary(readTimeMs: Long): EmvCardSummary =
    EmvCardSummary(
        maskedPan = maskPan(cardNumber),
        type = type?.name,
        expiryDate =
            expireDate
                ?.toInstant()
                ?.atZone(ZoneOffset.UTC)
                ?.toLocalDate()
                ?.let { LocalDate(it.year, it.monthValue, it.dayOfMonth) },
        applications =
            applications.orEmpty().map { application ->
                EmvApplicationSummary(
                    label = application.applicationLabel,
                    aid = application.aid?.joinToString("") { "%02X".format(it) },
                )
            },
        readTimeMs = readTimeMs,
    )
