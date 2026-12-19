package io.github.stuartyboarder.kardworkbench.ui

import java.awt.Desktop
import java.awt.desktop.AboutHandler

internal interface AboutHandlerHost {
    fun isAboutSupported(): Boolean

    fun setAboutHandler(handler: AboutHandler?)
}

internal object AwtAboutHandlerHost : AboutHandlerHost {
    override fun isAboutSupported(): Boolean =
        Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.APP_ABOUT)

    override fun setAboutHandler(handler: AboutHandler?) {
        Desktop.getDesktop().setAboutHandler(handler)
    }
}

internal fun installSystemAboutHandler(
    host: AboutHandlerHost,
    onAbout: () -> Unit,
): AutoCloseable? {
    if (!host.isAboutSupported()) return null

    val handler = AboutHandler { onAbout() }
    host.setAboutHandler(handler)

    return AutoCloseable { host.setAboutHandler(null) }
}
