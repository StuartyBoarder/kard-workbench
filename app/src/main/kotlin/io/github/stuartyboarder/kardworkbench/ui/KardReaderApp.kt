package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.FrameWindowScope
import io.github.stuartyboarder.kardworkbench.ui.card.apduCard
import io.github.stuartyboarder.kardworkbench.ui.card.cardDetailsCard
import io.github.stuartyboarder.kardworkbench.ui.card.logCard
import io.github.stuartyboarder.kardworkbench.ui.card.quickApduCard
import io.github.stuartyboarder.kardworkbench.ui.card.readerCard
import io.github.stuartyboarder.kardworkbench.ui.card.scriptCard
import io.github.stuartyboarder.kardworkbench.ui.components.pickScriptFile
import io.github.stuartyboarder.kardworkbench.ui.dialog.aboutDialog
import io.github.stuartyboarder.kardworkbench.ui.notification.notificationCenter

@Composable
fun FrameWindowScope.kardReaderApp() {
    val viewModel = remember { KardReaderViewModel() }
    val state by viewModel.uiState.collectAsState()
    var selectedSeverity by remember { mutableStateOf<MessageSeverity?>(null) }

    DisposableEffect(viewModel) {
        val systemAbout =
            installSystemAboutHandler(AwtAboutHandlerHost) {
                viewModel.onIntent(KardReaderIntent.OpenAbout)
            }
        onDispose {
            systemAbout?.close()
            viewModel.close()
        }
    }

    LaunchedEffect(viewModel) { viewModel.onIntent(KardReaderIntent.RefreshReaders) }

    fun loadScript() {
        val path = pickScriptFile() ?: return
        viewModel.onIntent(KardReaderIntent.LoadScript(path))
    }

    val palette = paletteFor(state.themeMode)
    val themeToggle = themeToggleFor(state.themeMode)

    MaterialTheme(
        colors = appMaterialColors(palette),
        typography = appTypography(palette),
        shapes = AppShapes,
    ) {
        CompositionLocalProvider(
            LocalAppColors provides palette,
            LocalTextSelectionColors provides appSelectionColors(palette),
        ) {
            Box(Modifier.fillMaxSize().background(AppTheme.colors.background)) {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.radialGradient(
                            colors = listOf(AppTheme.colors.glow, Color.Transparent),
                            center = Offset(0f, 0f),
                            radius = 900f,
                        ),
                    ),
                )

                Row(Modifier.fillMaxSize()) {
                    actionRail(!state.isBusy, state.logSettings, themeToggle, viewModel::onIntent)
                    Column(Modifier.weight(1f)) {
                        workspace(
                            state = state,
                            send = viewModel::onIntent,
                            loadScript = ::loadScript,
                            modifier = Modifier.weight(1f),
                        )
                        statusBar(
                            isBusy = state.isBusy,
                            logCount = state.logMessages.size,
                            messages = state.messages,
                            selectedSeverity = selectedSeverity,
                            onSelectSeverity = { severity ->
                                selectedSeverity = if (selectedSeverity == severity) null else severity
                            },
                            onDismissAll = { viewModel.onIntent(KardReaderIntent.DismissAllMessages) },
                        )
                    }
                }

                notificationCenter(
                    messages = state.messages,
                    selectedSeverity = selectedSeverity,
                    send = viewModel::onIntent,
                    onNewNotification = { selectedSeverity = null },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 56.dp),
                )
                aboutDialog(state.isAboutVisible, palette, viewModel::onIntent)
            }
        }
    }
}

@Composable
private fun workspace(
    state: KardReaderUiState,
    send: (KardReaderIntent) -> Unit,
    loadScript: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(
            Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                readerCard(state.readerState, !state.isBusy, send, Modifier.weight(0.8f))
                apduCard(state.apduState, !state.isBusy, send, Modifier.weight(1.1f))
                scriptCard(state.scriptState, !state.isBusy, send, loadScript, Modifier.weight(0.8f))
            }
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                quickApduCard(
                    selectFileState = state.selectFileState,
                    readBinaryState = state.readBinaryState,
                    readRecordState = state.readRecordState,
                    readFileState = state.readFileState,
                    enabled = !state.isBusy,
                    send = send,
                    modifier = Modifier.weight(1.4f),
                )
                cardDetailsCard(state.itsoShellResult, state.emvCardResult, Modifier.weight(1.3f))
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                logCard(state.logMessages, Modifier.fillMaxHeight())
            }
        }
    }
}
