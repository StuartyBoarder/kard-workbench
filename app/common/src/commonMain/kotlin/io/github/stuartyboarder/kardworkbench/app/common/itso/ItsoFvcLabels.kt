package io.github.stuartyboarder.kardworkbench.app.common.itso

// Media names derived from ITSO TS 1000-10:2025-03 for the CMDs this app supports.
internal fun String.itsoFvcLabel(): String =
    when (trim().uppercase().toIntOrNull(16)) {
        2 -> "Generic micro-processor"
        7 -> "MIFARE DESFire"
        else -> "Unsupported FVC"
    }
