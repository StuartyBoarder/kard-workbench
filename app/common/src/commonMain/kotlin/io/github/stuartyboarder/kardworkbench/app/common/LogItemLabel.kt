package io.github.stuartyboarder.kardworkbench.app.common

import io.github.stuartyboarder.kardworkbench.api.LogItem

val LogItem.label: String
    get() = if (this == LogItem.COMMENTS) "Comments" else name
