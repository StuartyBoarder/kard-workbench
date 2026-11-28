package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() {
    System.setProperty(
        "sun.security.smartcardio.library",
        "/System/Library/Frameworks/PCSC.framework/Versions/Current/PCSC",
    )
    System.setProperty("apple.awt.application.appearance", "NSAppearanceNameDarkAqua")

    application {
        val windowState = rememberWindowState(size = DpSize(1400.dp, 900.dp))
        Window(
            onCloseRequest = ::exitApplication,
            state = windowState,
            title = "Kard Workbench",
        ) {
            kardReaderApp()
        }
    }
}
