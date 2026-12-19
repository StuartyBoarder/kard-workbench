package io.github.stuartyboarder.kardworkbench.app.common.itso

// Short labels derived from ITSO TS 1000-5:2025-03, Table 1 (Definition of TYP codes).
internal fun Int.itsoTypeLabel(): String =
    when (this) {
        0 -> "Private"
        2 -> "Travel rights"
        3 -> "Loyalty 1"
        4 -> "CTA 1"
        5 -> "CTA 2"
        14 -> "Entitlement"
        16 -> "ITSO ID"
        17 -> "Loyalty 2"
        22 -> "Area ticket"
        23 -> "Journey ticket"
        24 -> "Reserved journey"
        25 -> "Voucher"
        26 -> "Tolling"
        27 -> "Period ticket"
        28 -> "Carnet"
        29 -> "Multi-journey"
        else -> "Unknown type"
    }
