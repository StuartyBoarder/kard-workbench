package io.github.stuartyboarder.kardworkbench.androidapp

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.android.api.AndroidReaderManager
import io.github.stuartyboarder.kardworkbench.android.api.androidReaderManager
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderViewModel
import io.github.stuartyboarder.kardworkbench.app.common.appMaterial3Colors
import io.github.stuartyboarder.kardworkbench.app.common.card.apduCard
import io.github.stuartyboarder.kardworkbench.app.common.card.cardDetailsCard
import io.github.stuartyboarder.kardworkbench.app.common.card.logCard
import io.github.stuartyboarder.kardworkbench.app.common.card.quickApduCard
import io.github.stuartyboarder.kardworkbench.app.common.card.readerCard
import io.github.stuartyboarder.kardworkbench.app.common.card.scriptCard
import io.github.stuartyboarder.kardworkbench.app.common.paletteFor
import io.github.stuartyboarder.kardworkbench.app.common.primaryButton
import kotlinx.coroutines.launch

@Composable
fun mainScreen(
    context: Context = LocalContext.current,
    modifier: Modifier = Modifier,
    readerManager: AndroidReaderManager,
) {
    val viewModel = remember(readerManager) { KardReaderViewModel(readerManager = readerManager) }
    val state by viewModel.uiState.collectAsState()
    val tabs = listOf("Reader", "APDU", "Quick APDU", "Script", "Details", "Log")
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()

    val latestMessage = state.messages.lastOrNull()

    LaunchedEffect(latestMessage) {
        if (latestMessage != null) {
            Toast.makeText(context, latestMessage.message, Toast.LENGTH_SHORT).show()
        }
    }

    MaterialTheme(
        colorScheme = appMaterial3Colors(paletteFor(state.themeMode)),
    ) {
        Column(
            modifier =
                modifier
                    .fillMaxSize()
                    .padding(16.dp),
        ) {
            // Visual indicator + tap-to-switch support
            PrimaryScrollableTabRow(
                selectedTabIndex = pagerState.currentPage,
                edgePadding = 0.dp,
                modifier = Modifier.padding(vertical = 8.dp),
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                        text = { Text(title) },
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
            ) { page ->
                Column(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when (page) {
                        0 -> {
                            readerCard(state.readerState, true, viewModel::onIntent)
                        }
                        1 -> {
                            apduCard(state.apduState, true, viewModel::onIntent)
                        }
                        2 -> {
                            quickApduCard(
                                state.selectFileState,
                                state.readBinaryState,
                                state.readRecordState,
                                state.readFileState,
                                true,
                                viewModel::onIntent,
                            )
                        }
                        3 -> {
                            scriptCard(state.scriptState, true, viewModel::onIntent, {})
                        }
                        4 -> {
                            primaryButton("Read CMD2") { viewModel.onIntent(KardReaderIntent.ReadShellCmd2) }
                            primaryButton("Read CMD7") { viewModel.onIntent(KardReaderIntent.ReadShellCmd7) }
                            cardDetailsCard(state.itsoShellResult, state.emvCardResult)
                        }
                        5 -> {
                            logCard(state.logMessages, viewModel::onIntent)
                        }
                    }
                }
            }

            Text(
                text = state.messages.lastOrNull()?.message ?: "Placeholder",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun mainScreenPreview() {
    mainScreen(
        readerManager = androidReaderManager(),
    )
}
