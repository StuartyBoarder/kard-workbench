package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.FrameWindowScope
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.ui.card.apduCard
import io.github.stuartyboarder.kardworkbench.ui.card.cardDetailsCard
import io.github.stuartyboarder.kardworkbench.ui.card.logCard
import io.github.stuartyboarder.kardworkbench.ui.card.quickApduCard
import io.github.stuartyboarder.kardworkbench.ui.card.readerCard
import io.github.stuartyboarder.kardworkbench.ui.card.scriptCard
import io.github.stuartyboarder.kardworkbench.ui.dialog.aboutDialog
import io.github.stuartyboarder.kardworkbench.ui.dialog.errorDialog
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
fun FrameWindowScope.kardReaderApp() {
    var readerMode by remember { mutableStateOf(ReaderMode.SIMULATED) }
    val viewModel = remember(readerMode) { KardReaderViewModel(mode = readerMode) }
    val state by viewModel.uiState.collectAsState()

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

    MaterialTheme(colors = DarkColors, typography = AppTypography, shapes = AppShapes) {
        CompositionLocalProvider(LocalTextSelectionColors provides AppSelectionColors) {
            Box(Modifier.fillMaxSize().background(Palette.Background)) {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.radialGradient(
                            colors = listOf(Palette.Glow, Color.Transparent),
                            center = Offset(0f, 0f),
                            radius = 900f,
                        ),
                    ),
                )

                Row(Modifier.fillMaxSize()) {
                    actionRail(state, viewModel::onIntent)
                    Column(Modifier.weight(1f)) {
                        workspace(
                            state = state,
                            send = viewModel::onIntent,
                            loadScript = ::loadScript,
                            onReaderModeChange = { readerMode = it },
                            modifier = Modifier.weight(1f),
                        )
                        statusBar(state)
                    }
                }

                errorDialog(state, viewModel::onIntent)
                aboutDialog(state, viewModel::onIntent)
            }
        }
    }
}

@Composable
private fun workspace(
    state: KardReaderUiState,
    send: (KardReaderIntent) -> Unit,
    loadScript: () -> Unit,
    onReaderModeChange: (ReaderMode) -> Unit,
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
                readerCard(state.readerState, !state.isBusy, send, onReaderModeChange, Modifier.weight(0.8f))
                apduCard(state.apduState, !state.isBusy, send, Modifier.weight(1.1f))
                scriptCard(state.scriptState, !state.isBusy, send, loadScript, Modifier.weight(0.8f))
            }
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                quickApduCard(state, send, Modifier.weight(1.4f))
                cardDetailsCard(state, Modifier.weight(1.3f))
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                logCard(state, Modifier.fillMaxHeight())
            }
        }
    }
}

@Composable
internal fun sectionCard(
    title: String,
    subtitle: String,
    badge: String,
    accent: Color,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        backgroundColor = Palette.Surface,
        contentColor = Palette.Text,
        border = BorderStroke(1.dp, Palette.BorderSoft),
        elevation = 6.dp,
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                sectionBadge(badge, accent)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.subtitle1)
                    Text(subtitle, style = MaterialTheme.typography.overline)
                }
                action?.invoke()
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
internal fun sectionBadge(
    badge: String,
    accent: Color,
) {
    Box(
        Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(badge, style = MaterialTheme.typography.button, color = accent)
    }
}

@Composable
internal fun primaryButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.height(34.dp),
        shape = RoundedCornerShape(10.dp),
        colors =
            ButtonDefaults.buttonColors(
                backgroundColor = Palette.Primary,
                contentColor = Palette.Background,
                disabledBackgroundColor = Palette.BorderSoft,
                disabledContentColor = Palette.Faint,
            ),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        Text(text)
    }
}

@Composable
internal fun outlineButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.height(32.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (enabled) Palette.Border else Palette.BorderSoft),
        colors =
            ButtonDefaults.outlinedButtonColors(
                contentColor = if (enabled) Palette.Text else Palette.Faint,
                disabledContentColor = Palette.Faint,
            ),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Text(text)
    }
}

@Composable
internal fun miniField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.overline, color = if (focused) Palette.Primary else Palette.Faint)
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Palette.Sunken)
                .border(1.dp, if (focused) Palette.Primary else Palette.BorderSoft, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                singleLine = true,
                textStyle = monoStyle(12, Palette.Text),
                cursorBrush = SolidColor(Palette.Secondary),
            )
        }
    }
}

private fun FrameWindowScope.pickScriptFile(): String? {
    val dialog =
        FileDialog(window as Frame, "Load APDU script", FileDialog.LOAD).apply {
            directory = File(".").absolutePath
        }
    dialog.isVisible = true

    val fileName = dialog.file ?: return null
    val directory = dialog.directory ?: return null
    return File(directory, fileName).absolutePath
}

@Composable
internal fun detailRow(
    label: String,
    value: String,
    valueColor: Color,
    labelColor: Color = Palette.Faint,
    wrapValue: Boolean = false,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .testTag("detail-row-$label")
            .clip(RoundedCornerShape(10.dp))
            .background(Palette.Sunken)
            .padding(10.dp),
        verticalAlignment = if (wrapValue) Alignment.Top else Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.overline, color = labelColor)
        Spacer(Modifier.width(8.dp))
        Text(
            value,
            modifier = if (wrapValue) Modifier.weight(1f) else Modifier.Companion,
            style = monoStyle(11, valueColor),
            maxLines = if (wrapValue) Int.MAX_VALUE else 1,
            overflow = if (wrapValue) TextOverflow.Clip else TextOverflow.Ellipsis,
        )
    }
}
