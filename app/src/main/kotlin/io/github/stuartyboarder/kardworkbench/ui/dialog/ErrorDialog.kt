package io.github.stuartyboarder.kardworkbench.ui.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import io.github.stuartyboarder.kardworkbench.ui.AppSelectionColors
import io.github.stuartyboarder.kardworkbench.ui.AppShapes
import io.github.stuartyboarder.kardworkbench.ui.AppTypography
import io.github.stuartyboarder.kardworkbench.ui.DarkColors
import io.github.stuartyboarder.kardworkbench.ui.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.ui.KardReaderUiState
import io.github.stuartyboarder.kardworkbench.ui.Palette
import io.github.stuartyboarder.kardworkbench.ui.components.primaryButton
import io.github.stuartyboarder.kardworkbench.ui.components.sectionBadge

@Composable
internal fun errorDialog(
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
