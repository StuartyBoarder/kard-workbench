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
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.AppTheme
import io.github.stuartyboarder.kardworkbench.app.common.MessageSeverity
import io.github.stuartyboarder.kardworkbench.app.common.UserMessage
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.app_version
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.dismiss_all
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.status_idle
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.status_working
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun statusBar(
    isBusy: Boolean,
    messages: List<UserMessage>,
    onSelectSeverity: (MessageSeverity) -> Unit,
    onDismissAll: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(30.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
            Text(stringResource(Res.string.app_version, AppVersion.current))
            Spacer(Modifier.weight(1f))
            MessageSeverity.entries.forEach { severity ->
                val count = messages.count { it.severity == severity }
                if (count == 0) return@forEach
                Surface(
                    modifier = Modifier.clickable { onSelectSeverity(severity) },
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, severity.color.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(severity.badge, color = severity.color)
                        Spacer(Modifier.width(4.dp))
                        Text(count.toString())
                    }
                }
                Spacer(Modifier.width(8.dp))
            }
            if (messages.isNotEmpty()) {
                Text(
                    stringResource(Res.string.dismiss_all),
                    modifier =
                        Modifier
                            .clickable { onDismissAll() }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            if (isBusy) {
                CircularProgressIndicator(
                    Modifier.size(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(Res.string.status_working),
                    color = AppTheme.colors.warning,
                )
            } else {
                Text(
                    stringResource(Res.string.status_idle),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
