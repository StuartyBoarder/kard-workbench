package io.github.stuartyboarder.kardworkbench.app.common.notification

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.AppTheme
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.MessageSeverity
import io.github.stuartyboarder.kardworkbench.app.common.SectionBadge
import io.github.stuartyboarder.kardworkbench.app.common.UserMessage
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private const val DEFAULT_AUTO_HIDE_MILLIS = 2_000L

@Composable
fun NotificationCenter(
    messages: List<UserMessage>,
    selectedSeverity: MessageSeverity?,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier,
    autoHideMillis: Long = DEFAULT_AUTO_HIDE_MILLIS,
    onNewNotification: () -> Unit = {},
) {
    if (messages.isEmpty()) return

    val latestIndex = messages.lastIndex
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

    val visibleMessages: List<IndexedValue<UserMessage>> =
        selectedSeverity?.let { severity ->
            messages.withIndex().filter { it.value.severity == severity }.toList()
        } ?: if (latestVisible && latestIndex >= 0) {
            listOf(IndexedValue(latestIndex, messages[latestIndex]))
        } else {
            emptyList()
        }

    if (visibleMessages.isEmpty()) return

    Column(
        modifier = modifier.widthIn(max = 380.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.End,
    ) {
        visibleMessages.forEach { (index, message) ->
            NotificationCard(index = index, message = message, send = send)
        }
    }
}

@Composable
fun NotificationSummaryRow(
    messages: List<UserMessage>,
    onSelectSeverity: (MessageSeverity) -> Unit,
    onDismissAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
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
                    Text(count.toString(), style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.width(8.dp))
        }
        if (messages.isNotEmpty()) {
            TextButton(
                onClick = onDismissAll,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            ) {
                Text("Dismiss All", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun NotificationCard(
    index: Int,
    message: UserMessage,
    send: (KardReaderIntent) -> Unit,
) {
    val accent = message.severity.color
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            SectionBadge(message.severity.badge, accent)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(message.severity.title, color = accent)
                Spacer(Modifier.height(4.dp))
                Text(message.message, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = { send(KardReaderIntent.DismissMessage(index)) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            ) {
                Text("DISMISS", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

val MessageSeverity.color: Color
    @Composable
    get() =
        when (this) {
            MessageSeverity.INFO -> MaterialTheme.colorScheme.primary
            MessageSeverity.WARNING -> AppTheme.colors.warning
            MessageSeverity.ERROR -> AppTheme.colors.error
        }
