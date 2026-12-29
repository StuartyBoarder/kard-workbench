package io.github.stuartyboarder.kardworkbench.app.common

import androidx.compose.runtime.Composable
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.log_comments
import org.jetbrains.compose.resources.stringResource

val LogItem.label: String
    @Composable
    get() = if (this == LogItem.COMMENTS) stringResource(Res.string.log_comments) else name
