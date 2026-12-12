package io.github.stuartyboarder.kardworkbench.ui.notification

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.ui.AppTheme
import io.github.stuartyboarder.kardworkbench.ui.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.ui.MessageSeverity
import io.github.stuartyboarder.kardworkbench.ui.UserMessage
import io.github.stuartyboarder.kardworkbench.ui.color
import io.github.stuartyboarder.kardworkbench.ui.components.sectionBadge
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private const val DEFAULT_AUTO_HIDE_MILLIS = 2_000L

@Composable
internal fun notificationCenter(
    messages: List<UserMessage>,
    selectedSeverity: MessageSeverity?,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier,
    autoHideMillis: Long = DEFAULT_AUTO_HIDE_MILLIS,
    onNewNotification: () -> Unit = {},
) {
    if (messages.isEmpty()) return

    val latest = messages.lastOrNull()
    var latestVisible by remember { mutableStateOf(false) }
    var lastShownCount by remember { mutableStateOf(0) }
    val currentOnNewNotification by rememberUpdatedState(onNewNotification)

    LaunchedEffect(messages.size, autoHideMillis) {
        when {
            messages.size > lastShownCount -> {
                lastShownCount = messages.size
                latestVisible = true
                currentOnNewNotification()
                if (autoHideMillis > 0) {
                    delay(autoHideMillis.milliseconds)
                    latestVisible = false
                }
            }
            messages.size < lastShownCount -> {
                lastShownCount = messages.size
                latestVisible = false
            }
        }
    }

    val visibleMessages =
        selectedSeverity?.let { severity -> messages.filter { it.severity == severity } }
            ?: listOfNotNull(latest?.takeIf { latestVisible })

    if (visibleMessages.isEmpty()) return

    Column(
        modifier = modifier.testTag("notification-center").widthIn(max = 380.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.End,
    ) {
        visibleMessages.forEachIndexed { index, message ->
            notificationCard(index, message, send)
        }
    }
}

@Composable
private fun notificationCard(
    index: Int,
    message: UserMessage,
    send: (KardReaderIntent) -> Unit,
) {
    val accent = message.severity.color
    Card(
        modifier = Modifier.fillMaxWidth().testTag("notification-${message.id.name}"),
        shape = RoundedCornerShape(14.dp),
        backgroundColor = AppTheme.colors.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        elevation = 12.dp,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            sectionBadge(message.severity.badge, accent)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    message.severity.title,
                    style = MaterialTheme.typography.subtitle1,
                    color = accent,
                )
                Spacer(Modifier.height(4.dp))
                Text(message.message, style = MaterialTheme.typography.body2, color = AppTheme.colors.text)
            }
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = { send(KardReaderIntent.DismissMessage(index)) },
                modifier = Modifier.testTag("notification-dismiss-${message.id.name}"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = AppTheme.colors.muted),
            ) {
                Text("DISMISS", style = MaterialTheme.typography.button)
            }
        }
    }
}
