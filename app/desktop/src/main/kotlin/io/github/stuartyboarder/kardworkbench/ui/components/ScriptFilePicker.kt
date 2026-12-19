package io.github.stuartyboarder.kardworkbench.ui.components

import androidx.compose.ui.window.FrameWindowScope
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

internal fun FrameWindowScope.pickScriptFile(): String? {
    val dialog =
        FileDialog(window as Frame, "Load APDU script", FileDialog.LOAD).apply {
            directory = File(".").absolutePath
        }
    dialog.isVisible = true

    val fileName = dialog.file ?: return null
    val directory = dialog.directory ?: return null
    return File(directory, fileName).absolutePath
}
