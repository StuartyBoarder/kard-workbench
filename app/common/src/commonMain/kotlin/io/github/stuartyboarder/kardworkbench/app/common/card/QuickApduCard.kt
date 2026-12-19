package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.QuickFieldId
import io.github.stuartyboarder.kardworkbench.app.common.ReadBinaryState
import io.github.stuartyboarder.kardworkbench.app.common.ReadFileState
import io.github.stuartyboarder.kardworkbench.app.common.ReadRecordState
import io.github.stuartyboarder.kardworkbench.app.common.SelectFileState
import io.github.stuartyboarder.kardworkbench.app.common.CodeField
import io.github.stuartyboarder.kardworkbench.app.common.OutlineButton
import io.github.stuartyboarder.kardworkbench.app.common.SectionCard

private data class QuickField(
    val label: String,
    val value: String,
    val onChange: (String) -> Unit,
)

@Composable
fun QuickApduCard(
    selectFileState: SelectFileState,
    readBinaryState: ReadBinaryState,
    readRecordState: ReadRecordState,
    readFileState: ReadFileState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier.Companion,
) {
    SectionCard("Quick APDUs", "Q", modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickTile(
                    title = "Select File",
                    fields =
                        listOf(
                            QuickField(
                                "FID",
                                selectFileState.fid,
                            ) { send(KardReaderIntent.SetQuickField(QuickFieldId.SELECT_FID, it)) },
                        ),
                    actionLabel = "Select",
                    enabled = enabled,
                    onClick = { send(KardReaderIntent.SelectFile) },
                    modifier = Modifier.weight(1f),
                )
                QuickTile(
                    title = "Read Binary",
                    fields =
                        listOf(
                            QuickField(
                                "P1P2",
                                readBinaryState.p1p2,
                            ) { send(KardReaderIntent.SetQuickField(QuickFieldId.BINARY_P1P2, it)) },
                            QuickField(
                                "LE",
                                readBinaryState.le,
                            ) { send(KardReaderIntent.SetQuickField(QuickFieldId.BINARY_LE, it)) },
                        ),
                    actionLabel = "Read",
                    enabled = enabled,
                    onClick = { send(KardReaderIntent.ReadBinary) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickTile(
                    title = "Read Record",
                    fields =
                        listOf(
                            QuickField("RECORD", readRecordState.record) {
                                send(
                                    KardReaderIntent.SetQuickField(
                                        QuickFieldId.RECORD_NUM,
                                        it,
                                    ),
                                )
                            },
                            QuickField("SFI", readRecordState.sfi) {
                                send(KardReaderIntent.SetQuickField(QuickFieldId.RECORD_SFI, it))
                            },
                        ),
                    actionLabel = "Read",
                    enabled = enabled,
                    onClick = { send(KardReaderIntent.ReadRecord) },
                    modifier = Modifier.weight(1f),
                )
                QuickTile(
                    title = "Read File",
                    fields =
                        listOf(
                            QuickField(
                                "FID",
                                readFileState.fileId,
                            ) { send(KardReaderIntent.SetQuickField(QuickFieldId.READ_FILE_FID, it)) },
                            QuickField(
                                "SFI",
                                readFileState.sfi,
                            ) { send(KardReaderIntent.SetQuickField(QuickFieldId.READ_FILE_SFI, it)) },
                        ),
                    actionLabel = "READ",
                    enabled = enabled,
                    onClick = { },
                    modifier = Modifier.weight(1f),
                    buttons = {
                        OutlineButton("Binary", enabled) { send(KardReaderIntent.ReadBinaryFile) }
                        OutlineButton("Record", enabled) { send(KardReaderIntent.ReadRecordFile) }
                    },
                )
            }
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    fields: List<QuickField>,
    actionLabel: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttons: @Composable RowScope.() -> Unit = {
        OutlineButton(actionLabel, enabled, onClick = onClick)
    },
) {
    OutlinedCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(10.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fields.forEach { (label, value, onChange) ->
                    CodeField(label, value, onChange, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = buttons,
            )
        }
    }
}
