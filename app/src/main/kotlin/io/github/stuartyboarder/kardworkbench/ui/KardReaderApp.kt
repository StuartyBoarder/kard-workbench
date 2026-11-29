package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Shapes
import androidx.compose.material.Text
import androidx.compose.material.Typography
import androidx.compose.material.darkColors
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.rememberDialogState
import com.mikepenz.aboutlibraries.ui.compose.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.LibraryDefaults
import com.mikepenz.aboutlibraries.ui.compose.chipColors
import com.mikepenz.aboutlibraries.ui.compose.libraryColors
import com.mikepenz.aboutlibraries.ui.compose.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.style.DefaultLibraryActionBadges
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

private object Palette {
    val Background = Color(0xFF070B16)
    val Glow = Color(0x332B4DFF)
    val Surface = Color(0xFF111A2E)
    val Raised = Color(0xFF16223A)
    val Sunken = Color(0xFF0B1222)
    val Border = Color(0xFF2A3A5F)
    val BorderSoft = Color(0xFF1D2942)
    val Primary = Color(0xFF7C9CFF)
    val PrimaryDeep = Color(0xFF4F6FE8)
    val Secondary = Color(0xFF45D6E8)
    val Success = Color(0xFF5FD6A3)
    val Warning = Color(0xFFFFC86B)
    val Error = Color(0xFFFF6F7D)
    val Text = Color(0xFFE9EEFF)
    val Muted = Color(0xFF9AA8C9)
    val Faint = Color(0xFF63729A)
}

private val AppSelectionColors =
    TextSelectionColors(
        handleColor = Palette.Secondary,
        backgroundColor = Palette.Secondary.copy(alpha = 0.35f),
    )

private val DarkColors =
    darkColors(
        primary = Palette.Primary,
        primaryVariant = Palette.PrimaryDeep,
        secondary = Palette.Secondary,
        background = Palette.Background,
        surface = Palette.Surface,
        error = Palette.Error,
        onPrimary = Palette.Background,
        onSecondary = Palette.Background,
        onBackground = Palette.Text,
        onSurface = Palette.Text,
        onError = Color.White,
    )

private val AppTypography =
    Typography(
        h6 =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Palette.Text,
            ),
        subtitle1 =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Palette.Text,
            ),
        body1 = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, color = Palette.Text),
        body2 = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, color = Palette.Muted),
        button = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, fontWeight = FontWeight.Bold),
        caption = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Palette.Muted),
        overline =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = Palette.Faint,
            ),
    )

private val AppShapes =
    Shapes(
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(14.dp),
        large = RoundedCornerShape(20.dp),
    )

private data class QuickField(
    val label: String,
    val value: String,
    val onChange: (String) -> Unit,
)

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
private fun actionRail(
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
            .clip(RoundedCornerShape(10.dp))
            .background(if (enabled) Palette.Raised else Palette.Sunken)
            .border(1.dp, if (enabled) Palette.Border else Palette.BorderSoft, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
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
            .clip(RoundedCornerShape(8.dp))
            .background(if (enabled) Palette.Raised else Palette.Sunken)
            .border(1.dp, if (enabled) accent.copy(alpha = 0.5f) else Palette.BorderSoft, RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (enabled) accent.copy(alpha = 0.2f) else Color.Transparent)
                .border(1.dp, if (enabled) accent else Palette.Border, RoundedCornerShape(5.dp)),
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
                readerCard(state, send, onReaderModeChange, Modifier.weight(0.8f))
                apduCard(state, send, Modifier.weight(1.1f))
                scriptCard(state, send, loadScript, Modifier.weight(0.8f))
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
private fun sectionCard(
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
private fun sectionBadge(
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
private fun readerCard(
    state: KardReaderUiState,
    send: (KardReaderIntent) -> Unit,
    onReaderModeChange: (ReaderMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    sectionCard(
        title = "Reader",
        subtitle = "PC/SC device",
        badge = "R",
        accent = Palette.Secondary,
        modifier = modifier,
        action = { readerModeToggle(state, onReaderModeChange) },
    ) {
        val connected = state.selectedReaderName.isNotBlank()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(10.dp).clip(CircleShape).background(if (connected) Palette.Success else Palette.Warning),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (connected) "READER READY" else "NO READER DETECTED",
                    style = MaterialTheme.typography.body1.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    state.selectedReaderName.ifBlank { "Insert a card or connect a reader" },
                    style = MaterialTheme.typography.body2,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        selectField(
            label = "AVAILABLE READERS",
            items = state.readers,
            selected = state.selectedReaderName.takeIf { it.isNotBlank() },
            placeholder = "No readers detected",
            onSelect = { send(KardReaderIntent.SelectReader(it)) },
        )
        Spacer(Modifier.height(8.dp))
        primaryButton("CONNECT READER", !state.isBusy) { send(KardReaderIntent.Connect) }
    }
}

@Composable
private fun readerModeToggle(
    state: KardReaderUiState,
    onReaderModeChange: (ReaderMode) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        ReaderMode.entries.forEach { mode ->
            val active = state.readerMode == mode
            Button(
                onClick = { onReaderModeChange(mode) },
                modifier = Modifier.height(26.dp),
                enabled = !state.isBusy,
                shape = RoundedCornerShape(8.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        backgroundColor = if (active) Palette.Secondary.copy(alpha = 0.18f) else Palette.Sunken,
                        contentColor = if (active) Palette.Secondary else Palette.Faint,
                        disabledBackgroundColor = Palette.Sunken,
                        disabledContentColor = Palette.Faint,
                    ),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Text(
                    if (mode == ReaderMode.SIMULATED) "SIM" else "REAL",
                    style = MaterialTheme.typography.button.copy(fontSize = 9.sp),
                )
            }
        }
    }
}

@Composable
private fun apduCard(
    state: KardReaderUiState,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    sectionCard(
        title = "APDU",
        subtitle = "Command builder",
        badge = "A",
        accent = Palette.Primary,
        modifier = modifier,
        action = { storedApduPicker(state, send) },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            miniField("CLA", state.cla, { send(KardReaderIntent.SetApduField(ApduField.CLA, it)) }, Modifier.weight(1f))
            miniField("INS", state.ins, { send(KardReaderIntent.SetApduField(ApduField.INS, it)) }, Modifier.weight(1f))
            miniField("P1", state.p1, { send(KardReaderIntent.SetApduField(ApduField.P1, it)) }, Modifier.weight(1f))
            miniField("P2", state.p2, { send(KardReaderIntent.SetApduField(ApduField.P2, it)) }, Modifier.weight(1f))
            miniField("LE", state.le, { send(KardReaderIntent.SetApduField(ApduField.LE, it)) }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        multiField("DATA (HEX)", state.data) { send(KardReaderIntent.SetApduField(ApduField.DATA, it)) }
        Spacer(Modifier.height(8.dp))
        val preview =
            listOf(state.cla, state.ins, state.p1, state.p2, state.data, state.le)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
                .ifBlank { "Awaiting command…" }
        detailRow("PREVIEW", preview, Palette.Primary)
        Spacer(Modifier.height(8.dp))
        primaryButton("SEND APDU", !state.isBusy) { send(KardReaderIntent.SendApdu) }
    }
}

@Composable
private fun storedApduPicker(
    state: KardReaderUiState,
    send: (KardReaderIntent) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        smallButton(
            text = state.selectedStoredApdu.ifBlank { "STORED" },
            color = Palette.Primary,
            onClick = { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            state.storedApduNames.forEach { name ->
                DropdownMenuItem(
                    onClick = {
                        send(KardReaderIntent.ApplyStoredApdu(name))
                        expanded = false
                    },
                ) {
                    Text(name.ifBlank { "Clear selection" }, style = MaterialTheme.typography.body2)
                }
            }
        }
    }
}

@Composable
private fun scriptCard(
    state: KardReaderUiState,
    send: (KardReaderIntent) -> Unit,
    loadScript: () -> Unit,
    modifier: Modifier = Modifier,
) {
    sectionCard("Script", "APDU sequence runner", "S", Palette.Warning, modifier = modifier) {
        detailRow(
            label = "FILE",
            value = state.scriptFile.ifBlank { "No script loaded" },
            valueColor = if (state.scriptFile.isBlank()) Palette.Faint else Palette.Text,
            labelColor = Palette.Warning,
        )
        Spacer(Modifier.height(6.dp))
        detailRow(
            label = "CURRENT",
            value = state.scriptLine.ifBlank { "No active line" },
            valueColor = if (state.scriptLine.isBlank()) Palette.Faint else Palette.Warning,
            labelColor = Palette.Warning,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            outlineButton("LOAD", !state.isBusy, loadScript)
            outlineButton("STEP", !state.isBusy) { send(KardReaderIntent.StepScript) }
            primaryButton("RUN", !state.isBusy) { send(KardReaderIntent.RunScript) }
            outlineButton("CLEAR", enabled = true) { send(KardReaderIntent.ClearLog) }
        }
    }
}

@Composable
internal fun cardDetailsCard(
    state: KardReaderUiState,
    modifier: Modifier = Modifier,
) {
    sectionCard(
        title = "Card Details",
        subtitle = "ITSO shell",
        badge = "D",
        accent = Palette.Primary,
        modifier = modifier,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            detailRow(
                label = "ISRN",
                value =
                    state.itsoShellResult
                        ?.shellEnvironment
                        ?.isrn
                        ?.value ?: "No ITSO card read yet",
                valueColor = if (state.itsoShellResult == null) Palette.Faint else Palette.Text,
                labelColor = Palette.Primary,
            )
            detailRow(
                label = "FVC",
                value =
                    state.itsoShellResult
                        ?.shellEnvironment
                        ?.fvc
                        ?.itsoFvcLabel() ?: "—",
                valueColor = if (state.itsoShellResult == null) Palette.Faint else Palette.Text,
                labelColor = Palette.Primary,
            )
            detailRow(
                label = "Shell EXP",
                value =
                    state.itsoShellResult
                        ?.shellEnvironment
                        ?.expiryDate
                        ?.toString() ?: "—",
                valueColor = if (state.itsoShellResult == null) Palette.Faint else Palette.Text,
                labelColor = Palette.Primary,
                wrapValue = true,
            )
            val ipeEntries =
                state.itsoShellResult
                    ?.directory
                    ?.entries
                    ?.filterIsInstance<ItsoDirectoryEntry.Ipe>()
                    .orEmpty()
            if (ipeEntries.isEmpty()) {
                detailRow(
                    label = "IPE",
                    value = "No IPE entries",
                    valueColor = Palette.Faint,
                    labelColor = Palette.Primary,
                )
            } else {
                ipeEntries.forEachIndexed { index, entry ->
                    detailRow(
                        label = "IPE ${index + 1}",
                        value = ipeLabel(entry),
                        valueColor = Palette.Text,
                        labelColor = Palette.Primary,
                        wrapValue = true,
                    )
                }
            }
        }
    }
}

private fun ipeLabel(entry: ItsoDirectoryEntry.Ipe) =
    buildString {
        append("OID ")
        append(entry.oid)
        append(" · ")
        append(entry.type.itsoTypeLabel())
        append(" · PTYP ")
        append(entry.subType)
        append(" · EXP ")
        append(entry.expiryDate)
    }

@Composable
private fun detailRow(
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
            modifier = if (wrapValue) Modifier.weight(1f) else Modifier,
            style = monoStyle(11, valueColor),
            maxLines = if (wrapValue) Int.MAX_VALUE else 1,
            overflow = if (wrapValue) TextOverflow.Clip else TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun quickApduCard(
    state: KardReaderUiState,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    sectionCard("Quick APDUs", "One-tap card commands", "Q", Palette.Secondary, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                quickTile(
                    index = "01",
                    title = "SELECT FILE",
                    accent = Palette.Primary,
                    fields =
                        listOf(
                            QuickField(
                                "FID",
                                state.fidSelect,
                            ) { send(KardReaderIntent.SetQuickField(QuickFieldId.FID_SELECT, it)) },
                        ),
                    actionLabel = "SELECT",
                    enabled = !state.isBusy,
                    onClick = { send(KardReaderIntent.SelectFile) },
                    modifier = Modifier.weight(1f),
                )
                quickTile(
                    index = "02",
                    title = "READ BINARY",
                    accent = Palette.Secondary,
                    fields =
                        listOf(
                            QuickField(
                                "P1P2",
                                state.p1p2,
                            ) { send(KardReaderIntent.SetQuickField(QuickFieldId.P1P2, it)) },
                            QuickField(
                                "LE",
                                state.quickLe,
                            ) { send(KardReaderIntent.SetQuickField(QuickFieldId.QUICK_LE, it)) },
                        ),
                    actionLabel = "READ",
                    enabled = !state.isBusy,
                    onClick = { send(KardReaderIntent.ReadBinary) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                quickTile(
                    index = "03",
                    title = "READ RECORD",
                    accent = Palette.Warning,
                    fields =
                        listOf(
                            QuickField("RECORD", state.record) {
                                send(
                                    KardReaderIntent.SetQuickField(
                                        QuickFieldId.RECORD,
                                        it,
                                    ),
                                )
                            },
                            QuickField("SFI", state.sfi) {
                                send(KardReaderIntent.SetQuickField(QuickFieldId.SFI, it))
                            },
                        ),
                    actionLabel = "READ",
                    enabled = !state.isBusy,
                    onClick = { send(KardReaderIntent.ReadRecord) },
                    modifier = Modifier.weight(1f),
                )
                fileReaderTile(state, send, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun quickTile(
    index: String,
    title: String,
    accent: Color,
    fields: List<QuickField>,
    actionLabel: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Palette.Sunken)
            .border(1.dp, Palette.BorderSoft, RoundedCornerShape(12.dp))
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(index, style = monoStyle(10, accent))
            Spacer(Modifier.width(6.dp))
            Text(title, style = MaterialTheme.typography.overline.copy(color = Palette.Muted))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            fields.forEach { field ->
                miniField(field.label, field.value, field.onChange, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
        outlineButton(actionLabel, enabled, onClick)
    }
}

@Composable
private fun fileReaderTile(
    state: KardReaderUiState,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Palette.Sunken)
            .border(1.dp, Palette.BorderSoft, RoundedCornerShape(12.dp))
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("04", style = monoStyle(10, Palette.Success))
            Spacer(Modifier.width(6.dp))
            Text("FILE READER", style = MaterialTheme.typography.overline.copy(color = Palette.Muted))
        }
        Spacer(Modifier.height(8.dp))
        miniField("BIN FID", state.binaryFileId, {
            send(KardReaderIntent.SetQuickField(QuickFieldId.BINARY_FILE_ID, it))
        }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            miniField("REC FID", state.recordFileId, {
                send(KardReaderIntent.SetQuickField(QuickFieldId.RECORD_FILE_ID, it))
            }, Modifier.weight(1f))
            miniField("SFI", state.recordFileSfi, {
                send(KardReaderIntent.SetQuickField(QuickFieldId.RECORD_FILE_SFI, it))
            }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            outlineButton("BINARY", !state.isBusy) { send(KardReaderIntent.ReadBinaryFile) }
            outlineButton("RECORD", !state.isBusy) { send(KardReaderIntent.ReadRecordFile) }
        }
    }
}

@Composable
private fun logCard(
    state: KardReaderUiState,
    modifier: Modifier = Modifier,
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
            .border(1.dp, if (focused) Palette.Primary else Palette.BorderSoft, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp),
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

@Composable
private fun statusBar(state: KardReaderUiState) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(Palette.Sunken)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Kard Workbench ${AppVersion.current}", style = MaterialTheme.typography.overline)
        Spacer(Modifier.width(12.dp))
        Text("COMPOSE DESKTOP", style = MaterialTheme.typography.overline)
        Spacer(Modifier.weight(1f))
        if (state.isBusy) {
            CircularProgressIndicator(Modifier.size(12.dp), color = Palette.Primary, strokeWidth = 2.dp)
            Spacer(Modifier.width(6.dp))
            Text("WORKING", style = MaterialTheme.typography.overline.copy(color = Palette.Warning))
        } else {
            Text("IDLE", style = MaterialTheme.typography.overline.copy(color = Palette.Success))
        }
        Spacer(Modifier.width(16.dp))
        Text("LOG ${state.logMessages.size}", style = MaterialTheme.typography.overline)
    }
}

@Composable
private fun aboutDialog(
    state: KardReaderUiState,
    send: (KardReaderIntent) -> Unit,
) {
    if (!state.isAboutVisible) return

    val appLicense = remember { OpenSourceLicenses.appLicense() }
    val libraries by produceLibraries { OpenSourceLicenses.librariesJson() }

    DialogWindow(
        onCloseRequest = { send(KardReaderIntent.DismissAbout) },
        state = rememberDialogState(width = 860.dp, height = 680.dp),
        title = "About Kard Workbench",
    ) {
        MaterialTheme(colors = DarkColors, typography = AppTypography, shapes = AppShapes) {
            CompositionLocalProvider(LocalTextSelectionColors provides AppSelectionColors) {
                Column(
                    Modifier.fillMaxSize().background(Palette.Background).padding(20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        sectionBadge("i", Palette.Primary)
                        Spacer(Modifier.width(10.dp))
                        Text("About Kard Workbench", style = MaterialTheme.typography.subtitle1)
                        Spacer(Modifier.weight(1f))
                        primaryButton("CLOSE", onClick = { send(KardReaderIntent.DismissAbout) })
                    }
                    Spacer(Modifier.height(14.dp))
                    Card(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(18.dp),
                        backgroundColor = Palette.Surface,
                        border = BorderStroke(1.dp, Palette.Border),
                        elevation = 8.dp,
                    ) {
                        LibrariesContainer(
                            libraries = libraries,
                            modifier = Modifier.fillMaxSize(),
                            colors =
                                LibraryDefaults.libraryColors(
                                    libraryBackgroundColor = Palette.Surface,
                                    libraryContentColor = Palette.Text,
                                    versionChipColors =
                                        LibraryDefaults.chipColors(
                                            containerColor = Palette.PrimaryDeep,
                                            contentColor = Color.White,
                                        ),
                                    licenseChipColors =
                                        LibraryDefaults.chipColors(
                                            containerColor = Palette.Success.copy(alpha = 0.18f),
                                            contentColor = Palette.Success,
                                        ),
                                    fundingChipColors =
                                        LibraryDefaults.chipColors(
                                            containerColor = Palette.Secondary.copy(alpha = 0.18f),
                                            contentColor = Palette.Secondary,
                                        ),
                                    dialogBackgroundColor = Palette.Surface,
                                    dialogContentColor = Palette.Text,
                                    dialogConfirmButtonColor = Palette.Primary,
                                ),
                            actionLabels = DefaultLibraryActionBadges.copy(sourceEnabled = false),
                            header = {
                                item {
                                    Column(Modifier.padding(18.dp)) {
                                        Text(
                                            "Kard Workbench ${AppVersion.current}",
                                            style = MaterialTheme.typography.subtitle1,
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "MIT License",
                                            style = MaterialTheme.typography.overline.copy(color = Palette.Primary),
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Text(appLicense, style = MaterialTheme.typography.body2)
                                        Spacer(Modifier.height(18.dp))
                                        Text(
                                            "Open-source dependencies",
                                            style = MaterialTheme.typography.subtitle1,
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun errorDialog(
    state: KardReaderUiState,
    send: (KardReaderIntent) -> Unit,
) {
    val message = state.errorMessage ?: return
    DialogWindow(onCloseRequest = { send(KardReaderIntent.DismissError) }, title = "Kard Workbench") {
        MaterialTheme(colors = DarkColors, typography = AppTypography, shapes = AppShapes) {
            CompositionLocalProvider(LocalTextSelectionColors provides AppSelectionColors) {
                Box(
                    Modifier.fillMaxSize().background(Palette.Background).padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        backgroundColor = Palette.Surface,
                        border = BorderStroke(1.dp, Palette.Error.copy(alpha = 0.4f)),
                        elevation = 12.dp,
                    ) {
                        Column(Modifier.padding(24.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                sectionBadge("!", Palette.Error)
                                Spacer(Modifier.width(10.dp))
                                Text("Something went wrong", style = MaterialTheme.typography.subtitle1)
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(message, style = MaterialTheme.typography.body1)
                            Spacer(Modifier.height(24.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                primaryButton("DISMISS", onClick = { send(KardReaderIntent.DismissError) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun primaryButton(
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
private fun outlineButton(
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
private fun smallButton(
    text: String,
    color: Color,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier.height(30.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(backgroundColor = color.copy(alpha = 0.14f), contentColor = color),
        contentPadding = PaddingValues(horizontal = 10.dp),
    ) {
        Text(text, style = MaterialTheme.typography.button.copy(fontSize = 10.sp))
    }
}

@Composable
private fun selectField(
    label: String,
    items: List<String>,
    selected: String?,
    placeholder: String,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.overline)
        Spacer(Modifier.height(4.dp))
        Box {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Palette.Sunken)
                    .border(1.dp, Palette.BorderSoft, RoundedCornerShape(10.dp))
                    .clickable { expanded = true }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    selected ?: placeholder,
                    style = monoStyle(12, if (selected == null) Palette.Faint else Palette.Text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                items.forEach { item ->
                    DropdownMenuItem(
                        onClick = {
                            onSelect(item)
                            expanded = false
                        },
                    ) {
                        Text(item.ifBlank { placeholder }, style = MaterialTheme.typography.body2)
                    }
                }
            }
        }
    }
}

@Composable
private fun miniField(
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

@Composable
private fun multiField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.overline, color = if (focused) Palette.Primary else Palette.Faint)
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Palette.Sunken)
                .border(1.dp, if (focused) Palette.Primary else Palette.BorderSoft, RoundedCornerShape(10.dp))
                .padding(10.dp),
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxSize().onFocusChanged { focused = it.isFocused },
                textStyle = monoStyle(12, Palette.Text),
                cursorBrush = SolidColor(Palette.Secondary),
                maxLines = 3,
            )
        }
    }
}

private fun monoStyle(
    size: Int = 12,
    color: Color = Palette.Text,
) = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = size.sp,
    color = color,
)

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
