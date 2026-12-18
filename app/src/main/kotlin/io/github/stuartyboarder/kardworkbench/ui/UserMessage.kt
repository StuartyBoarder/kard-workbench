package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import io.github.stuartyboarder.kardworkbench.app.common.AppTheme
import io.github.stuartyboarder.kardworkbench.app.common.MessageSeverity

internal val MessageSeverity.color: Color
    @Composable
    @ReadOnlyComposable
    get() =
        when (this) {
            MessageSeverity.INFO -> MaterialTheme.colorScheme.primary
            MessageSeverity.WARNING -> AppTheme.colors.warning
            MessageSeverity.ERROR -> AppTheme.colors.error
        }
