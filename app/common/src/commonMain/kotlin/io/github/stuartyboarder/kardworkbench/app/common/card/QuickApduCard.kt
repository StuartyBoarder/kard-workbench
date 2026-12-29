package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.CodeField
import io.github.stuartyboarder.kardworkbench.app.common.HexPadState
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.KeypadMode
import io.github.stuartyboarder.kardworkbench.app.common.OutlineButton
import io.github.stuartyboarder.kardworkbench.app.common.QuickFieldId
import io.github.stuartyboarder.kardworkbench.app.common.ReadBinaryState
import io.github.stuartyboarder.kardworkbench.app.common.ReadFileState
import io.github.stuartyboarder.kardworkbench.app.common.ReadRecordState
import io.github.stuartyboarder.kardworkbench.app.common.SectionCard
import io.github.stuartyboarder.kardworkbench.app.common.SelectFileState
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.binary
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.quick_apdus
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.read
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.read_binary
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.read_caps
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.read_file
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.read_record
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.record
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.record_field
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.select
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.select_file
import org.jetbrains.compose.resources.stringResource

private data class QuickField(
    val label: String,
    val value: String,
    val mode: KeypadMode,
    val id: QuickFieldId,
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
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    hexPadState: HexPadState? = null,
) {
    SectionCard(stringResource(Res.string.quick_apdus), "Q", modifier = modifier) {
        val tiles =
            listOf<@Composable (Modifier) -> Unit>(
                { tileModifier ->
                    QuickTile(
                        title = stringResource(Res.string.select_file),
                        fields =
                            listOf(
                                QuickField(
                                    "FID",
                                    selectFileState.fid,
                                    KeypadMode.HEX,
                                    QuickFieldId.SELECT_FID,
                                ) { send(KardReaderIntent.SetQuickField(QuickFieldId.SELECT_FID, it)) },
                            ),
                        actionLabel = stringResource(Res.string.select),
                        enabled = enabled,
                        onClick = { send(KardReaderIntent.SelectFile) },
                        modifier = tileModifier,
                        hexPadState = hexPadState,
                    )
                },
                { tileModifier ->
                    QuickTile(
                        title = stringResource(Res.string.read_binary),
                        fields =
                            listOf(
                                QuickField(
                                    "P1P2",
                                    readBinaryState.p1p2,
                                    KeypadMode.HEX,
                                    QuickFieldId.BINARY_P1P2,
                                ) { send(KardReaderIntent.SetQuickField(QuickFieldId.BINARY_P1P2, it)) },
                                QuickField(
                                    "LE",
                                    readBinaryState.le,
                                    KeypadMode.HEX,
                                    QuickFieldId.BINARY_LE,
                                ) { send(KardReaderIntent.SetQuickField(QuickFieldId.BINARY_LE, it)) },
                            ),
                        actionLabel = stringResource(Res.string.read),
                        enabled = enabled,
                        onClick = { send(KardReaderIntent.ReadBinary) },
                        modifier = tileModifier,
                        hexPadState = hexPadState,
                    )
                },
                { tileModifier ->
                    QuickTile(
                        title = stringResource(Res.string.read_record),
                        fields =
                            listOf(
                                QuickField(
                                    stringResource(Res.string.record_field),
                                    readRecordState.record,
                                    KeypadMode.DECIMAL,
                                    QuickFieldId.RECORD_NUM,
                                ) {
                                    send(
                                        KardReaderIntent.SetQuickField(
                                            QuickFieldId.RECORD_NUM,
                                            it,
                                        ),
                                    )
                                },
                                QuickField(
                                    "SFI",
                                    readRecordState.sfi,
                                    KeypadMode.DECIMAL,
                                    QuickFieldId.RECORD_SFI,
                                ) {
                                    send(KardReaderIntent.SetQuickField(QuickFieldId.RECORD_SFI, it))
                                },
                            ),
                        actionLabel = stringResource(Res.string.read),
                        enabled = enabled,
                        onClick = { send(KardReaderIntent.ReadRecord) },
                        modifier = tileModifier,
                        hexPadState = hexPadState,
                    )
                },
                { tileModifier ->
                    QuickTile(
                        title = stringResource(Res.string.read_file),
                        fields =
                            listOf(
                                QuickField(
                                    "FID",
                                    readFileState.fileId,
                                    KeypadMode.HEX,
                                    QuickFieldId.READ_FILE_FID,
                                ) { send(KardReaderIntent.SetQuickField(QuickFieldId.READ_FILE_FID, it)) },
                                QuickField(
                                    "SFI",
                                    readFileState.sfi,
                                    KeypadMode.DECIMAL,
                                    QuickFieldId.READ_FILE_SFI,
                                ) { send(KardReaderIntent.SetQuickField(QuickFieldId.READ_FILE_SFI, it)) },
                            ),
                        actionLabel = stringResource(Res.string.read_caps),
                        enabled = enabled,
                        onClick = { },
                        modifier = tileModifier,
                        hexPadState = hexPadState,
                        buttons = {
                            OutlineButton(stringResource(Res.string.binary), enabled) {
                                send(KardReaderIntent.ReadBinaryFile)
                            }
                            OutlineButton(stringResource(Res.string.record), enabled) {
                                send(KardReaderIntent.ReadRecordFile)
                            }
                        },
                    )
                },
            )

        if (compact) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tiles.forEach { tile -> tile(Modifier.fillMaxWidth()) }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tiles.chunked(2).forEach { rowTiles ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowTiles.forEach { tile -> tile(Modifier.weight(1f)) }
                    }
                }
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
    hexPadState: HexPadState? = null,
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
                fields.forEach { (label, value, mode, id, onChange) ->
                    CodeField(
                        label = label,
                        value = value,
                        onValueChange = onChange,
                        modifier = Modifier.weight(1f),
                        keypadMode = mode,
                        hexPadState = hexPadState,
                        maxLength = id.maxLength,
                    )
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

@Preview
@Composable
fun QuickApduCardPreview() {
    QuickApduCard(
        SelectFileState(),
        ReadBinaryState(),
        ReadRecordState(),
        ReadFileState(),
        true,
        {},
        compact = true,
    )
}
