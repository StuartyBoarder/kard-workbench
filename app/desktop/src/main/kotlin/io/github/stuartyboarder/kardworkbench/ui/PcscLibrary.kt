package io.github.stuartyboarder.kardworkbench.ui

// Only macOS needs an override. Elsewhere the JRE finds winscard or libpcsclite itself.
internal fun pcscLibraryPath(osName: String): String? =
    if (osName.startsWith("Mac")) {
        "/System/Library/Frameworks/PCSC.framework/Versions/Current/PCSC"
    } else {
        null
    }
