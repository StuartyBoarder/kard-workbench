package io.github.stuartyboarder.kardworkbench.androidapp

import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult

internal fun formatNfcReadResult(result: ReadEmvCardResult): String =
    when (result) {
        is ReadEmvCardResult.Success -> {
            val card = result.card
            val application =
                card.applications
                    .firstOrNull()
                    ?.let { app -> listOfNotNull(app.label, app.aid?.let { "($it)" }).joinToString(" ") }
            listOfNotNull(
                "PAN: ${card.maskedPan ?: "n/a"}",
                "Type: ${card.type ?: "n/a"}",
                "Expiry: ${card.expiryDate ?: "n/a"}",
                application?.let { "App: $it" },
            ).joinToString("\n")
        }
        ReadEmvCardResult.NotConnected -> {
            "No card connected."
        }
        is ReadEmvCardResult.Failure -> {
            "Read failed: ${result.error}"
        }
    }
