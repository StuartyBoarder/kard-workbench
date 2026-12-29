package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.AppTheme
import io.github.stuartyboarder.kardworkbench.app.common.CodeField
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.OutlineButton
import io.github.stuartyboarder.kardworkbench.app.common.SectionCard
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.clear_log
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.live_log
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.log_empty
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.log_filter_placeholder
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.log_no_matches
import io.github.stuartyboarder.kardworkbench.app.common.monoStyle
import org.jetbrains.compose.resources.stringResource

@Composable
fun LogCard(
    logMessages: List<String>,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier.Companion,
    enabled: Boolean = true,
) {
    var query by remember { mutableStateOf("") }
    val visibleLines =
        remember(query, logMessages) {
            if (query.isBlank()) {
                logMessages
            } else {
                logMessages.filter {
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

    SectionCard(
        stringResource(Res.string.live_log),
        "L",
        modifier,
        {
            OutlineButton(stringResource(Res.string.clear_log), enabled) { send(KardReaderIntent.ClearLog) }
        },
    ) {
        CodeField(
            "",
            query,
            { query = it },
            placeholder = stringResource(Res.string.log_filter_placeholder),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedCard(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Box(Modifier.fillMaxSize()) {
                if (visibleLines.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            if (query.isBlank()) {
                                stringResource(Res.string.log_empty)
                            } else {
                                stringResource(Res.string.log_no_matches)
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                } else {
                    SelectionContainer {
                        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(visibleLines) { _, line ->
                                LogLine(line)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogLine(line: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        DisableSelection {
            Text("›", style = monoStyle(11, MaterialTheme.colorScheme.primary))
        }
        Spacer(Modifier.width(6.dp))
        Text(line, style = monoStyle(11, logLineColor(line)))
    }
}

@Composable
private fun logLineColor(line: String): Color =
    when {
        line.contains(
            "error",
            ignoreCase = true,
        ) || line.contains("exception", ignoreCase = true) -> AppTheme.colors.error
        line.contains("warn", ignoreCase = true) -> AppTheme.colors.warning
        line.contains(
            "APDU",
        ) || line.contains("ATR") -> MaterialTheme.colorScheme.primary
        else -> Color.Unspecified
    }
