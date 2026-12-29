package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.FrameWindowScope
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderUiState
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderViewModel
import io.github.stuartyboarder.kardworkbench.app.common.LocalAppColors
import io.github.stuartyboarder.kardworkbench.app.common.MessageSeverity
import io.github.stuartyboarder.kardworkbench.app.common.appMaterial3Colors
import io.github.stuartyboarder.kardworkbench.app.common.card.ApduCard
import io.github.stuartyboarder.kardworkbench.app.common.card.CardDetailsCard
import io.github.stuartyboarder.kardworkbench.app.common.card.LogCard
import io.github.stuartyboarder.kardworkbench.app.common.card.QuickApduCard
import io.github.stuartyboarder.kardworkbench.app.common.card.ReaderCard
import io.github.stuartyboarder.kardworkbench.app.common.card.ScriptCard
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.load_script_title
import io.github.stuartyboarder.kardworkbench.app.common.paletteFor
import io.github.stuartyboarder.kardworkbench.pcsc.api.smartCardIOReaderManager
import io.github.stuartyboarder.kardworkbench.ui.components.pickScriptFile
import io.github.stuartyboarder.kardworkbench.ui.dialog.aboutDialog
import io.github.stuartyboarder.kardworkbench.ui.notification.notificationCenter
import org.jetbrains.compose.resources.stringResource
import java.awt.Dimension

@Composable
fun FrameWindowScope.kardReaderApp() {
    val viewModel = remember { KardReaderViewModel(readerManager = smartCardIOReaderManager()) }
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

    LaunchedEffect(window) {
        window.minimumSize = Dimension(1180, 740)
    }

    LaunchedEffect(viewModel) { viewModel.onIntent(KardReaderIntent.RefreshReaders) }

    val loadScriptTitle = stringResource(Res.string.load_script_title)

    fun loadScript() {
        val path = pickScriptFile(loadScriptTitle) ?: return
        viewModel.onIntent(KardReaderIntent.LoadScript(path))
    }

    val palette = paletteFor(state.themeMode)

    MaterialTheme(
        colorScheme = appMaterial3Colors(palette),
    ) {
        CompositionLocalProvider(
            LocalAppColors provides palette,
        ) {
            Surface(Modifier.fillMaxSize()) {
                Box {
                    Column(Modifier.fillMaxSize()) {
                        Row(Modifier.weight(1f)) {
                            actionRail(!state.isBusy, state.logSettings, state.themeMode, viewModel::onIntent)
                            workspace(
                                state = state,
                                send = viewModel::onIntent,
                                loadScript = ::loadScript,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        statusBar(
                            isBusy = state.isBusy,
                            messages = state.messages,
                            onSelectSeverity = { severity ->
                                selectedSeverity = if (selectedSeverity == severity) null else severity
                            },
                            onDismissAll = { viewModel.onIntent(KardReaderIntent.DismissAllMessages) },
                        )
                    }
                    notificationCenter(
                        messages = state.messages,
                        selectedSeverity = selectedSeverity,
                        send = viewModel::onIntent,
                        onNewNotification = { selectedSeverity = null },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 40.dp),
                    )
                    aboutDialog(state.isAboutVisible, viewModel::onIntent)
                }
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
    Row(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            Modifier
                .width(340.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ReaderCard(state.readerState, !state.isBusy, send)
            ApduCard(state.apduState, !state.isBusy, send)
            ScriptCard(state.scriptState, !state.isBusy, send, loadScript)
        }
        Column(
            Modifier
                .width(370.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QuickApduCard(
                selectFileState = state.selectFileState,
                readBinaryState = state.readBinaryState,
                readRecordState = state.readRecordState,
                readFileState = state.readFileState,
                enabled = !state.isBusy,
                send = send,
            )
            CardDetailsCard(
                modifier = Modifier.weight(1f),
                itsoShellResult = state.itsoShellResult,
                emvCardResult = state.emvCardResult,
            )
        }
        LogCard(
            state.logMessages,
            send,
            Modifier
                .weight(1f)
                .fillMaxHeight(),
            enabled = !state.isBusy,
        )
    }
}
