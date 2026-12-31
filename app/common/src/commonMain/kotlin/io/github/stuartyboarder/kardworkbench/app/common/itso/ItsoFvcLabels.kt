package io.github.stuartyboarder.kardworkbench.app.common.itso

import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.fvc_desfire
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.fvc_desfire_iso
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.fvc_generic
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.fvc_unsupported
import org.jetbrains.compose.resources.StringResource

// Media names derived from ITSO TS 1000-10:2025-03 for the CMDs this app supports.
internal fun String.itsoFvcLabel(): StringResource =
    when (trim().uppercase().toIntOrNull(16)) {
        2 -> Res.string.fvc_generic
        7 -> Res.string.fvc_desfire
        12 -> Res.string.fvc_desfire_iso
        else -> Res.string.fvc_unsupported
    }
