package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
internal fun statusBar(
    isBusy: Boolean,
    logCount: Int,
    messages: List<UserMessage>,
    selectedSeverity: MessageSeverity?,
    onSelectSeverity: (MessageSeverity) -> Unit,
    onDismissAll: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Kard Workbench ${AppVersion.current}")
        Spacer(Modifier.width(12.dp))
        Text("COMPOSE DESKTOP")
        Spacer(Modifier.weight(1f))
        MessageSeverity.entries.forEach { severity ->
            val count = messages.count { it.severity == severity }
            if (count == 0) return@forEach
            val selected = selectedSeverity == severity
            Surface(
                modifier =
                    Modifier
                        .testTag(
                            "notification-badge-${severity.name}",
                        ).clickable { onSelectSeverity(severity) },
                shape = RoundedCornerShape(999.dp),
//                color = if (selected) severity.color.copy(alpha = 0.2f) else AppTheme.colors.surface,
                border = BorderStroke(1.dp, severity.color.copy(alpha = 0.55f)),
//                elevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        severity.badge,
//                        style = MaterialTheme.typography.button,
                        color = severity.color,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        count.toString(),
//                        style = MaterialTheme.typography.overline,
//                        color = AppTheme.colors.text
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
        }
        if (messages.isNotEmpty()) {
            Text(
                "DISMISS ALL",
//                style = MaterialTheme.typography.overline.copy(color = AppTheme.colors.muted),
                modifier =
                    Modifier
                        .testTag("notification-dismiss-all")
                        .clickable { onDismissAll() }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        if (isBusy) {
            CircularProgressIndicator(Modifier.size(12.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                "WORKING",
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.colors.warning,
            )
        } else {
            Text(
                "IDLE",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
