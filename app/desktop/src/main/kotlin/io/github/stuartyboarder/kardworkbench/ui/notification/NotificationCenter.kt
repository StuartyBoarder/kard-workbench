package io.github.stuartyboarder.kardworkbench.ui.notification

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.MessageSeverity
import io.github.stuartyboarder.kardworkbench.app.common.UserMessage
import io.github.stuartyboarder.kardworkbench.app.common.notification.NotificationCenter as CommonNotificationCenter

@Composable
internal fun notificationCenter(
    messages: List<UserMessage>,
    selectedSeverity: MessageSeverity?,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier,
    autoHideMillis: Long = 2_000L,
    onNewNotification: () -> Unit = {},
) {
    CommonNotificationCenter(
        messages = messages,
        selectedSeverity = selectedSeverity,
        send = send,
        modifier = modifier,
        autoHideMillis = autoHideMillis,
        onNewNotification = onNewNotification,
    )
}
