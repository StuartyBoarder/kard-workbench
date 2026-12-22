package io.github.stuartyboarder.kardworkbench.ui.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.ui.AppVersion
import io.github.stuartyboarder.kardworkbench.app.common.dialog.aboutDialog as commonAboutDialog

@Composable
internal fun aboutDialog(
    isVisible: Boolean,
    send: (KardReaderIntent) -> Unit,
) {
    val appLicense = remember { OpenSourceLicenses.appLicense() }
    val librariesJson = remember { OpenSourceLicenses.librariesJson() }
    commonAboutDialog(
        isVisible = isVisible,
        version = AppVersion.current,
        appLicense = appLicense,
        librariesJson = librariesJson,
        send = send,
    )
}
