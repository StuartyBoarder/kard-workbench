package io.github.stuartyboarder.kardworkbench.app.common

internal fun String.hexToInt(default: Int = 0): Int = trim().takeIf { it.isNotEmpty() }?.toIntOrNull(16) ?: default

internal fun String.decimalToInt(default: Int = 0): Int = trim().takeIf { it.isNotEmpty() }?.toIntOrNull() ?: default
