package io.github.stuartyboarder.kardworkbench.emv.internal

import com.github.devnied.emvnfccard.model.EmvCard
import io.github.stuartyboarder.kardworkbench.emv.api.EmvApplicationSummary
import io.github.stuartyboarder.kardworkbench.emv.api.EmvCardSummary
import io.github.stuartyboarder.kardworkbench.emv.api.PanMasker
import kotlinx.datetime.LocalDate
import java.time.ZoneOffset

internal fun EmvCard.toSummary(readTimeMs: Long): EmvCardSummary =
    EmvCardSummary(
        maskedPan = PanMasker.mask(cardNumber),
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
