package io.github.stuartyboarder.kardworkbench.ui.card

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.ui.KardReaderUiState
import io.github.stuartyboarder.kardworkbench.ui.Palette
import io.github.stuartyboarder.kardworkbench.ui.components.sectionBadge
import io.github.stuartyboarder.kardworkbench.ui.monoStyle

@Composable
internal fun logCard(
    state: KardReaderUiState,
    modifier: Modifier = Modifier.Companion,
) {
    var query by remember { mutableStateOf("") }
    val visibleLines =
        remember(query, state.logMessages) {
            if (query.isBlank()) {
                state.logMessages
            } else {
                state.logMessages.filter {
                    it.contains(
                        query,
                        ignoreCase = true,
                    )
                }
            }
        }
    val listState = rememberLazyListState()

    LaunchedEffect(visibleLines.size) {
        if (visibleLines.isNotEmpty()) {
            listState.animateScrollToItem(visibleLines.lastIndex)
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        backgroundColor = Palette.Surface,
        contentColor = Palette.Text,
        border = BorderStroke(1.dp, Palette.BorderSoft),
        elevation = 6.dp,
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                sectionBadge("L", Palette.Primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Live Log", style = MaterialTheme.typography.subtitle1)
                    Text("${state.logMessages.size} entries", style = MaterialTheme.typography.overline)
                }
                searchField(query) { query = it }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.BorderSoft))
            Box(Modifier.fillMaxSize().background(Palette.Sunken).padding(8.dp)) {
                if (visibleLines.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            if (query.isBlank()) "Log output will appear here" else "No matching log entries",
                            style = MaterialTheme.typography.body2,
                            color = Palette.Faint,
                        )
                    }
                } else {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(visibleLines) { _, line ->
                            logLine(line)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun searchField(
    value: String,
    onValueChange: (String) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier
            .width(150.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Palette.Sunken)
            .border(
                1.dp,
                if (focused) Palette.Primary else Palette.BorderSoft,
                RoundedCornerShape(8.dp),
            ).padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            singleLine = true,
            textStyle = monoStyle(11, Palette.Text),
            cursorBrush = SolidColor(Palette.Secondary),
        )
        if (value.isEmpty()) {
            Text("Filter…", style = monoStyle(11, Palette.Faint))
        }
    }
}

@Composable
private fun logLine(line: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text("›", style = monoStyle(11, Palette.Primary))
        Spacer(Modifier.width(6.dp))
        Text(line, style = monoStyle(11, logLineColor(line)))
    }
}

private fun logLineColor(line: String): Color =
    when {
        line.contains("error", ignoreCase = true) || line.contains("exception", ignoreCase = true) -> Palette.Error
        line.contains("warn", ignoreCase = true) -> Palette.Warning
        line.contains("apdu", ignoreCase = true) || line.trimStart().startsWith(">") -> Palette.Primary
        line.contains("atr", ignoreCase = true) -> Palette.Secondary
        else -> Palette.Muted
    }
