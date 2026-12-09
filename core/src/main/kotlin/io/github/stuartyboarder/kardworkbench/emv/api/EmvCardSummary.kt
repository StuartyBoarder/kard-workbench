package io.github.stuartyboarder.kardworkbench.emv.api

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/**
 * Safe summary of an EMV card read. The PAN is always masked (first six and last four
 * digits kept); the full PAN is never exposed through the API.
 */
@Serializable
data class EmvCardSummary(
    val maskedPan: String?,
    val type: String?,
    val expiryDate: LocalDate?,
    val applications: List<EmvApplicationSummary>,
    val readTimeMs: Long,
)

@Serializable
data class EmvApplicationSummary(
    val label: String?,
    val aid: String?,
)
