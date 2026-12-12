package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.stuartyboarder.kardworkbench.api.LogItem

@Composable
internal fun actionRail(
    enabled: Boolean,
    logSettings: Map<LogItem, Boolean>,
    themeToggle: ThemeToggle,
    send: (KardReaderIntent) -> Unit,
) {
    Box(Modifier.width(132.dp).fillMaxHeight().background(AppTheme.colors.sunken)) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                railGroup("ITSO", AppTheme.colors.primary) {
                    railAction("C2", "Read CMD2", AppTheme.colors.primary, enabled) {
                        send(KardReaderIntent.ReadShellCmd2)
                    }
                    railAction("C7", "Read CMD7", AppTheme.colors.primary, enabled) {
                        send(KardReaderIntent.ReadShellCmd7)
                    }
                }
                railGroup("EMV", AppTheme.colors.secondary) {
                    railAction("RD", "Read Card", AppTheme.colors.secondary, enabled) {
                        send(KardReaderIntent.ReadEmvCard)
                    }
                }
                railGroup("LOG", AppTheme.colors.success) {
                    LogItem.entries.forEach { item ->
                        val logEnabled = logSettings[item] == true
                        railToggle(item.name, logEnabled, AppTheme.colors.success) {
                            send(KardReaderIntent.SetLogSetting(item, !logEnabled))
                        }
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                railAction(
                    shortcut = themeToggle.shortcut,
                    label = themeToggle.label,
                    accent = AppTheme.colors.muted,
                    enabled = true,
                ) {
                    send(KardReaderIntent.ToggleTheme)
                }
                railAction("AB", "About", AppTheme.colors.muted, true) {
                    send(KardReaderIntent.OpenAbout)
                }
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(AppTheme.colors.primaryDeep),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("KW", style = MaterialTheme.typography.button, color = Color.White)
                }
                Text("Kard Workbench", style = MaterialTheme.typography.overline)
            }
        }
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .width(1.dp)
                .fillMaxHeight()
                .background(AppTheme.colors.borderSoft),
        )
    }
}

@Composable
private fun railGroup(
    title: String,
    accent: Color,
    actions: @Composable ColumnScope.() -> Unit,
) {
    Column {
        Text(title, style = MaterialTheme.typography.overline.copy(color = accent))
        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), content = actions)
    }
}

@Composable
private fun railAction(
    shortcut: String,
    label: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (enabled) AppTheme.colors.raised else AppTheme.colors.sunken)
            .border(
                1.dp,
                if (enabled) AppTheme.colors.border else AppTheme.colors.borderSoft,
                RoundedCornerShape(10.dp),
            ).clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(accent.copy(alpha = if (enabled) 0.18f else 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                shortcut,
                style = MaterialTheme.typography.button.copy(fontSize = 9.sp),
                color = if (enabled) accent else AppTheme.colors.faint,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.button.copy(fontSize = 10.sp),
            color = if (enabled) AppTheme.colors.text else AppTheme.colors.faint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun railToggle(
    label: String,
    enabled: Boolean,
    accent: Color,
    onToggle: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(
                RoundedCornerShape(8.dp),
            ).background(if (enabled) AppTheme.colors.raised else AppTheme.colors.sunken)
            .border(
                1.dp,
                if (enabled) accent.copy(alpha = 0.5f) else AppTheme.colors.borderSoft,
                RoundedCornerShape(8.dp),
            ).clickable(onClick = onToggle)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(16.dp)
                .clip(
                    RoundedCornerShape(5.dp),
                ).background(if (enabled) accent.copy(alpha = 0.2f) else Color.Transparent)
                .border(
                    1.dp,
                    if (enabled) accent else AppTheme.colors.border,
                    RoundedCornerShape(5.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (enabled) {
                Text("✓", style = MaterialTheme.typography.button.copy(fontSize = 10.sp), color = accent)
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.button.copy(fontSize = 10.sp),
            color = if (enabled) AppTheme.colors.text else AppTheme.colors.faint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
