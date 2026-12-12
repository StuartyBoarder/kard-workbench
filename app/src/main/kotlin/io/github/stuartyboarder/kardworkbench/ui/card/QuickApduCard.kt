package io.github.stuartyboarder.kardworkbench.ui.card

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.ui.AppTheme
import io.github.stuartyboarder.kardworkbench.ui.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.ui.QuickFieldId
import io.github.stuartyboarder.kardworkbench.ui.ReadBinaryState
import io.github.stuartyboarder.kardworkbench.ui.ReadFileState
import io.github.stuartyboarder.kardworkbench.ui.ReadRecordState
import io.github.stuartyboarder.kardworkbench.ui.SelectFileState
import io.github.stuartyboarder.kardworkbench.ui.components.codeField
import io.github.stuartyboarder.kardworkbench.ui.components.outlineButton
import io.github.stuartyboarder.kardworkbench.ui.components.sectionCard
import io.github.stuartyboarder.kardworkbench.ui.monoStyle

private data class QuickField(
    val label: String,
    val value: String,
    val onChange: (String) -> Unit,
)

@Composable
internal fun quickApduCard(
    selectFileState: SelectFileState,
    readBinaryState: ReadBinaryState,
    readRecordState: ReadRecordState,
    readFileState: ReadFileState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier.Companion,
) {
    sectionCard("Quick APDUs", "One-tap card commands", "Q", AppTheme.colors.secondary, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                quickTile(
                    index = "01",
                    title = "SELECT FILE",
                    accent = AppTheme.colors.primary,
                    fields =
                        listOf(
                            QuickField(
                                "FID",
                                selectFileState.fid,
                            ) { send(KardReaderIntent.SetQuickField(QuickFieldId.FID_SELECT, it)) },
                        ),
                    actionLabel = "SELECT",
                    enabled = enabled,
                    onClick = { send(KardReaderIntent.SelectFile) },
                    modifier = Modifier.weight(1f),
                )
                quickTile(
                    index = "02",
                    title = "READ BINARY",
                    accent = AppTheme.colors.secondary,
                    fields =
                        listOf(
                            QuickField(
                                "P1P2",
                                readBinaryState.p1p2,
                            ) { send(KardReaderIntent.SetQuickField(QuickFieldId.P1P2, it)) },
                            QuickField(
                                "LE",
                                readBinaryState.le,
                            ) { send(KardReaderIntent.SetQuickField(QuickFieldId.QUICK_LE, it)) },
                        ),
                    actionLabel = "READ",
                    enabled = enabled,
                    onClick = { send(KardReaderIntent.ReadBinary) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                quickTile(
                    index = "03",
                    title = "READ RECORD",
                    accent = AppTheme.colors.warning,
                    fields =
                        listOf(
                            QuickField("RECORD", readRecordState.record) {
                                send(
                                    KardReaderIntent.SetQuickField(
                                        QuickFieldId.RECORD,
                                        it,
                                    ),
                                )
                            },
                            QuickField("SFI", readRecordState.sfi) {
                                send(KardReaderIntent.SetQuickField(QuickFieldId.SFI, it))
                            },
                        ),
                    actionLabel = "READ",
                    enabled = enabled,
                    onClick = { send(KardReaderIntent.ReadRecord) },
                    modifier = Modifier.weight(1f),
                )
                fileReaderTile(readFileState, enabled, send, Modifier.weight(1f))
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
    modifier: Modifier = Modifier.Companion,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(AppTheme.colors.sunken)
            .border(
                1.dp,
                AppTheme.colors.borderSoft,
                androidx.compose.foundation.shape
                    .RoundedCornerShape(12.dp),
            ).padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(index, style = monoStyle(10, accent))
            Spacer(Modifier.width(6.dp))
            Text(title, style = MaterialTheme.typography.overline.copy(color = AppTheme.colors.muted))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            fields.forEach { field ->
                codeField(field.label, field.value, field.onChange, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
        outlineButton(actionLabel, enabled, onClick)
    }
}

@Composable
private fun fileReaderTile(
    input: ReadFileState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier.Companion,
) {
    Column(
        modifier
            .clip(
                androidx.compose.foundation.shape
                    .RoundedCornerShape(12.dp),
            ).background(AppTheme.colors.sunken)
            .border(
                1.dp,
                AppTheme.colors.borderSoft,
                androidx.compose.foundation.shape
                    .RoundedCornerShape(12.dp),
            ).padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("04", style = monoStyle(10, AppTheme.colors.success))
            Spacer(Modifier.width(6.dp))
            Text("FILE READER", style = MaterialTheme.typography.overline.copy(color = AppTheme.colors.muted))
        }
        Spacer(Modifier.height(8.dp))
        codeField("BIN FID", input.binaryFileId, {
            send(KardReaderIntent.SetQuickField(QuickFieldId.BINARY_FILE_ID, it))
        }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            codeField("REC FID", input.recordFileId, {
                send(KardReaderIntent.SetQuickField(QuickFieldId.RECORD_FILE_ID, it))
            }, Modifier.weight(1f))
            codeField("SFI", input.recordFileSfi, {
                send(KardReaderIntent.SetQuickField(QuickFieldId.RECORD_FILE_SFI, it))
            }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            outlineButton("BINARY", enabled) { send(KardReaderIntent.ReadBinaryFile) }
            outlineButton("RECORD", enabled) { send(KardReaderIntent.ReadRecordFile) }
        }
    }
}
