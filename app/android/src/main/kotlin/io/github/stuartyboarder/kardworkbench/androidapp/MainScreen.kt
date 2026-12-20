package io.github.stuartyboarder.kardworkbench.androidapp

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.android.api.AndroidReaderManager
import io.github.stuartyboarder.kardworkbench.android.api.androidReaderManager
import io.github.stuartyboarder.kardworkbench.app.common.HexKeyboard
import io.github.stuartyboarder.kardworkbench.app.common.HexPadState
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderViewModel
import io.github.stuartyboarder.kardworkbench.app.common.PrimaryButton
import io.github.stuartyboarder.kardworkbench.app.common.appMaterial3Colors
import io.github.stuartyboarder.kardworkbench.app.common.card.ApduCard
import io.github.stuartyboarder.kardworkbench.app.common.card.CardDetailsCard
import io.github.stuartyboarder.kardworkbench.app.common.card.LogCard
import io.github.stuartyboarder.kardworkbench.app.common.card.QuickApduCard
import io.github.stuartyboarder.kardworkbench.app.common.card.ReaderCard
import io.github.stuartyboarder.kardworkbench.app.common.card.ScriptCard
import io.github.stuartyboarder.kardworkbench.app.common.paletteFor
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    context: Context = LocalContext.current,
    readerManager: AndroidReaderManager,
) {
    val viewModel = remember(readerManager) { KardReaderViewModel(readerManager = readerManager) }
    val state by viewModel.uiState.collectAsState()
    val tabs = listOf("Reader", "APDU", "Quick APDU", "Script", "Details", "Log")
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()
    val hexPadState = remember { HexPadState() }
    val focusManager = LocalFocusManager.current

    val latestMessage = state.messages.lastOrNull()

    LaunchedEffect(latestMessage) {
        if (latestMessage != null) {
            Toast.makeText(context, latestMessage.message, Toast.LENGTH_SHORT).show()
        }
    }

    // Swiping to another page should dismiss the keypad with the field that owned it.
    LaunchedEffect(pagerState.currentPage) {
        focusManager.clearFocus(force = true)
        hexPadState.clear()
    }

    MaterialTheme(
        colorScheme = appMaterial3Colors(paletteFor(state.themeMode)),
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            bottomBar = {
                if (hexPadState.active) {
                    HexKeyboard(
                        state = hexPadState,
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                        onDone = { focusManager.clearFocus(force = true) },
                    )
                }
            },
        ) { innerPadding ->
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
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
                    Column(Modifier.fillMaxSize()) {
                        when (page) {
                            0 -> {
                                ReaderCard(state.readerState, true, viewModel::onIntent)
                            }
                            1 -> {
                                ApduCard(
                                    apduState = state.apduState,
                                    enabled = true,
                                    send = viewModel::onIntent,
                                    hexPadState = hexPadState,
                                )
                                Spacer(Modifier.height(10.dp))
                                LogCard(
                                    logMessages = state.logMessages,
                                    send = viewModel::onIntent,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            2 -> {
                                Column(Modifier.verticalScroll(rememberScrollState())) {
                                    QuickApduCard(
                                        selectFileState = state.selectFileState,
                                        readBinaryState = state.readBinaryState,
                                        readRecordState = state.readRecordState,
                                        readFileState = state.readFileState,
                                        enabled = true,
                                        send = viewModel::onIntent,
                                        compact = true,
                                        hexPadState = hexPadState,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    LogCard(
                                        logMessages = state.logMessages,
                                        send = viewModel::onIntent,
                                        modifier = Modifier.height(500.dp),
                                    )
                                }
                            }
                            3 -> {
                                ScriptCard(state.scriptState, true, viewModel::onIntent, {})
                                Spacer(Modifier.height(10.dp))
                                LogCard(
                                    logMessages = state.logMessages,
                                    send = viewModel::onIntent,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            4 -> {
                                Button(
                                    onClick = { viewModel.onIntent(KardReaderIntent.ReadShellCmd2) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Read ITSO CMD2")
                                }
                                Button(
                                    onClick = { viewModel.onIntent(KardReaderIntent.ReadShellCmd7) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Read ITSO CMD7")
                                }
                                Button(
                                    onClick = { viewModel.onIntent(KardReaderIntent.ReadEmvCard) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Read EMV Card")
                                }
                                Spacer(Modifier.height(10.dp))
                                CardDetailsCard(
                                    modifier = Modifier.weight(1f),
                                    itsoShellResult = state.itsoShellResult,
                                    emvCardResult = state.emvCardResult,
                                )
                            }
                            5 -> {
                                LogCard(
                                    logMessages = state.logMessages,
                                    send = viewModel::onIntent,
                                    modifier = Modifier.fillMaxSize(),
                                )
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
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    MainScreen(
        readerManager = androidReaderManager(),
    )
}
