package io.github.stuartyboarder.kardworkbench.app.common.storedapdu

import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res

/** Platform-specific user override file (e.g. ~/.kardworkbench/apdu.json on Desktop, filesDir on Android). */
expect fun readUserOverrideApduJson(): String?

suspend fun loadStoredApduJson(): String? {
    // 1. Check platform user override first
    readUserOverrideApduJson()?.let { return it }

    // 2. Fall back to bundled Compose Multiplatform resource
    return runCatching {
        Res.readBytes("files/data/apdu.json").decodeToString()
    }.getOrNull()
}
