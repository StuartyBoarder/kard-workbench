package io.github.stuartyboarder.kardworkbench.app.android

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.android.api.AndroidReaderManager
import io.github.stuartyboarder.kardworkbench.android.api.androidReaderManager
import io.github.stuartyboarder.kardworkbench.app.common.HexKeyboard
import io.github.stuartyboarder.kardworkbench.app.common.HexPadState
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderViewModel
import io.github.stuartyboarder.kardworkbench.app.common.LocalAppColors
import io.github.stuartyboarder.kardworkbench.app.common.ThemeMode
import io.github.stuartyboarder.kardworkbench.app.common.appMaterial3Colors
import io.github.stuartyboarder.kardworkbench.app.common.card.ApduCard
import io.github.stuartyboarder.kardworkbench.app.common.card.CardDetailsCard
import io.github.stuartyboarder.kardworkbench.app.common.card.LogCard
import io.github.stuartyboarder.kardworkbench.app.common.card.QuickApduCard
import io.github.stuartyboarder.kardworkbench.app.common.card.ReaderCard
import io.github.stuartyboarder.kardworkbench.app.common.card.ScriptCard
import io.github.stuartyboarder.kardworkbench.app.common.dialog.aboutDialog
import io.github.stuartyboarder.kardworkbench.app.common.notification.NotificationCenter
import io.github.stuartyboarder.kardworkbench.app.common.paletteFor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    readerManager: AndroidReaderManager,
) {
    val viewModel = remember(readerManager) { KardReaderViewModel(readerManager = readerManager) }
    val state by viewModel.uiState.collectAsState()
    val tabs = listOf("Reader", "APDU", "Quick APDU", "Script", "Details", "Log")
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()
    val hexPadState = remember { HexPadState() }
    val focusManager = LocalFocusManager.current
    var showNotifications by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val aboutInfo by produceState(initialValue = AboutInfo()) {
        value = loadAboutInfo(context)
    }

    // Swiping to another page should dismiss the keypad with the field that owned it.
    LaunchedEffect(pagerState.currentPage) {
        focusManager.clearFocus(force = true)
        hexPadState.clear()
    }

    // The simulator has no card to tap, so read it when the Details page is showing.
    LaunchedEffect(pagerState.currentPage, state.readerState.isSimulator) {
        if (pagerState.currentPage == 4 && state.readerState.isSimulator) {
            viewModel.onIntent(KardReaderIntent.ReadCard)
        }
    }

    // Refresh on launch and on return to the app, as NFC may have been switched on or off.
    val isWindowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(viewModel, isWindowFocused) {
        if (isWindowFocused) viewModel.onIntent(KardReaderIntent.RefreshReaders)
    }

    // TODO remove hard coding
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage == 4) {
            readerManager.register {
                viewModel.onIntent(KardReaderIntent.ReadCard)
            }
        } else {
            readerManager.register { }
        }
    }

    // Android has no theme switch of its own, so follow the system setting.
    val palette = paletteFor(if (isSystemInDarkTheme()) ThemeMode.DARK else ThemeMode.LIGHT)

    CompositionLocalProvider(LocalAppColors provides palette) {
        MaterialTheme(
            colorScheme = appMaterial3Colors(palette),
        ) {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = { Text("Kard Workbench") },
                        actions = {
                            IconButton(
                                onClick = { showNotifications = !showNotifications },
                                enabled = state.messages.isNotEmpty(),
                            ) {
                                Icon(
                                    painter =
                                        painterResource(
                                            if (state.messages.isEmpty()) {
                                                R.drawable.ic_notifications
                                            } else {
                                                R.drawable.ic_notifications_unread
                                            },
                                        ),
                                    contentDescription = "Notifications",
                                )
                            }
                            IconButton(onClick = { viewModel.onIntent(KardReaderIntent.OpenAbout) }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_info),
                                    contentDescription = "About",
                                )
                            }
                        },
                    )
                },
                bottomBar = {
                    if (hexPadState.active) {
                        HexKeyboard(
                            state = hexPadState,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding(),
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
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    // Visual indicator + tap-to-switch support
                    PrimaryScrollableTabRow(
                        selectedTabIndex = pagerState.currentPage,
                        edgePadding = 0.dp,
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = pagerState.currentPage == index,
                                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                                text = { Text(title) },
                            )
                        }
                    }

                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                        ) { page ->
                            Column(Modifier.fillMaxSize()) {
                                when (page) {
                                    0 -> {
                                        ReaderCard(state.readerState, !state.isBusy, viewModel::onIntent)
                                    }
                                    1 -> {
                                        ApduCard(
                                            apduState = state.apduState,
                                            enabled = !state.isBusy,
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
                                                enabled = !state.isBusy,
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
                                        ScriptCard(state.scriptState, !state.isBusy, viewModel::onIntent, {})
                                        Spacer(Modifier.height(10.dp))
                                        LogCard(
                                            logMessages = state.logMessages,
                                            send = viewModel::onIntent,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    4 -> {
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

                        NotificationCenter(
                            messages = state.messages,
                            selectedSeverity = null,
                            send = viewModel::onIntent,
                            onNewNotification = { showNotifications = false },
                            showAll = showNotifications,
                            modifier =
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 8.dp),
                        )
                        aboutDialog(
                            isVisible = state.isAboutVisible,
                            version = aboutInfo.version,
                            appLicense = aboutInfo.appLicense,
                            librariesJson = aboutInfo.librariesJson,
                            send = viewModel::onIntent,
                        )
                    }
                }
            }
        }
    }
}

private data class AboutInfo(
    val version: String = "",
    val appLicense: String = "",
    val librariesJson: String = "{}",
)

private fun loadAboutInfo(context: android.content.Context): AboutInfo {
    val version =
        runCatching {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
                .orEmpty()
        }.getOrDefault("")
    val appLicense = readAsset(context, "kard-workbench-license.txt")
    val librariesJson = readAsset(context, "aboutlibraries.json").ifBlank { "{}" }
    return AboutInfo(version = version, appLicense = appLicense, librariesJson = librariesJson)
}

private fun readAsset(
    context: android.content.Context,
    name: String,
): String =
    runCatching {
        context.assets
            .open(name)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
    }.getOrDefault("")

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    MainScreen(
        readerManager = androidReaderManager(),
    )
}
