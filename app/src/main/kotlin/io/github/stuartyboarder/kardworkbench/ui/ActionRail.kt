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
    state: KardReaderUiState,
    send: (KardReaderIntent) -> Unit,
) {
    Box(Modifier.width(132.dp).fillMaxHeight().background(Palette.Sunken)) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                railGroup("ITSO", Palette.Primary) {
                    railAction("C2", "Read CMD2", Palette.Primary, !state.isBusy) {
                        send(KardReaderIntent.ReadShellCmd2)
                    }
                    railAction("C7", "Read CMD7", Palette.Primary, !state.isBusy) {
                        send(KardReaderIntent.ReadShellCmd7)
                    }
                }
                railGroup("EMV", Palette.Secondary) {
                    railAction("RD", "Read Card", Palette.Secondary, !state.isBusy) {
                        send(KardReaderIntent.ReadEmvCard)
                    }
                }
                railGroup("LOG", Palette.Success) {
                    LogItem.entries.forEach { item ->
                        val enabled = state.logSettings[item] == true
                        railToggle(item.name, enabled, Palette.Success) {
                            send(KardReaderIntent.SetLogSetting(item, !enabled))
                        }
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                railAction("AB", "About", Palette.Muted, true) {
                    send(KardReaderIntent.OpenAbout)
                }
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Palette.PrimaryDeep),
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
                .background(Palette.BorderSoft),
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
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
            .background(if (enabled) Palette.Raised else Palette.Sunken)
            .border(
                1.dp,
                if (enabled) Palette.Border else Palette.BorderSoft,
                androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(7.dp))
                .background(accent.copy(alpha = if (enabled) 0.18f else 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                shortcut,
                style = MaterialTheme.typography.button.copy(fontSize = 9.sp),
                color = if (enabled) accent else Palette.Faint,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.button.copy(fontSize = 10.sp),
            color = if (enabled) Palette.Text else Palette.Faint,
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
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .background(if (enabled) Palette.Raised else Palette.Sunken)
            .border(
                1.dp,
                if (enabled) accent.copy(alpha = 0.5f) else Palette.BorderSoft,
                androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(16.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(5.dp))
                .background(if (enabled) accent.copy(alpha = 0.2f) else Color.Transparent)
                .border(
                    1.dp,
                    if (enabled) accent else Palette.Border,
                    androidx.compose.foundation.shape.RoundedCornerShape(5.dp)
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
            color = if (enabled) Palette.Text else Palette.Faint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
