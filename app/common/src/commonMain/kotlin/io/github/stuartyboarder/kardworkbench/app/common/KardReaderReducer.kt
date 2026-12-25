package io.github.stuartyboarder.kardworkbench.app.common

import io.github.stuartyboarder.kardworkbench.app.common.storedapdu.StoredApdu
import kotlinx.collections.immutable.persistentListOf

private const val MAX_SCRIPT_LINE_LENGTH = 40

/** Applies a pure state-change intent. Exhaustive by construction. */
internal fun KardReaderUiState.reduce(
    update: KardReaderIntent.Update,
    storedApduList: List<StoredApdu>,
): KardReaderUiState =
    when (update) {
        is KardReaderIntent.SetSimulator -> {
            if (update.enabled == readerState.isSimulator) {
                this
            } else {
                // Card details belong to the reader they came from.
                copy(
                    readerState = readerState.copy(isSimulator = update.enabled),
                    itsoShellResult = null,
                    emvCardResult = null,
                )
            }
        }
        is KardReaderIntent.SelectReader -> {
            copy(readerState = readerState.copy(selectedName = update.name))
        }
        is KardReaderIntent.SetApduField -> {
            val value = update.field.maxLength?.let { update.value.take(it) } ?: update.value
            copy(apduState = apduState.withField(update.field, value))
        }
        is KardReaderIntent.SetQuickField -> {
            reduceQuickField(update.field, update.value.take(update.field.maxLength))
        }
        is KardReaderIntent.ApplyStoredApdu -> {
            val stored = storedApduList.firstOrNull { it.name == update.name }
            if (stored == null) {
                this
            } else {
                copy(
                    apduState =
                        apduState.copy(
                            selectedStoredApdu = stored.name,
                            cla = stored.cla,
                            ins = stored.ins,
                            p1 = stored.p1,
                            p2 = stored.p2,
                            data = stored.data.orEmpty(),
                            le = stored.le.orEmpty(),
                        ),
                )
            }
        }
        is KardReaderIntent.SetLogSetting -> {
            copy(logSettings = logSettings + (update.item to update.enabled))
        }
        is KardReaderIntent.DismissMessage -> {
            dismissMessage(update.index)
        }
        KardReaderIntent.DismissAllMessages -> {
            dismissAllMessages()
        }
        KardReaderIntent.OpenAbout -> {
            copy(isAboutVisible = true)
        }
        KardReaderIntent.DismissAbout -> {
            copy(isAboutVisible = false)
        }
        KardReaderIntent.ToggleTheme -> {
            copy(themeMode = if (themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK)
        }
    }

/** Applies the state change produced by a completed action. Exhaustive by construction. */
internal fun KardReaderUiState.reduce(result: ActionResult): KardReaderUiState =
    when (result) {
        ActionResult.None -> {
            this
        }
        ActionResult.RecordNumberReset -> {
            copy(readRecordState = readRecordState.copy(record = "1"))
        }
        ActionResult.RecordNumberIncremented -> {
            copy(
                readRecordState =
                    readRecordState.copy(
                        record = (readRecordState.record.decimalToInt(default = 1) + 1).toString(),
                    ),
            )
        }
        ActionResult.LogCleared -> {
            copy(logMessages = persistentListOf())
        }
        is ActionResult.ScriptLoaded -> {
            copy(
                scriptState =
                    scriptState.copy(
                        file = result.path,
                        line = result.line.take(MAX_SCRIPT_LINE_LENGTH),
                    ),
            )
        }
        is ActionResult.ScriptLineChanged -> {
            copy(scriptState = scriptState.copy(line = result.line.take(MAX_SCRIPT_LINE_LENGTH)))
        }
        is ActionResult.ItsoShellResultLoaded -> {
            copy(itsoShellResult = result.result, emvCardResult = null)
        }
        is ActionResult.EmvCardResultLoaded -> {
            copy(emvCardResult = result.result, itsoShellResult = null)
        }
    }

private fun ApduState.withField(
    field: ApduField,
    value: String,
): ApduState =
    when (field) {
        ApduField.CLA -> copy(cla = value)
        ApduField.INS -> copy(ins = value)
        ApduField.P1 -> copy(p1 = value)
        ApduField.P2 -> copy(p2 = value)
        ApduField.DATA -> copy(data = value)
        ApduField.LE -> copy(le = value)
    }

private fun KardReaderUiState.reduceQuickField(
    field: QuickFieldId,
    value: String,
): KardReaderUiState =
    when (field) {
        QuickFieldId.SELECT_FID -> copy(selectFileState = selectFileState.copy(fid = value))
        QuickFieldId.BINARY_P1P2 -> copy(readBinaryState = readBinaryState.copy(p1p2 = value))
        QuickFieldId.BINARY_LE -> copy(readBinaryState = readBinaryState.copy(le = value))
        QuickFieldId.RECORD_NUM -> copy(readRecordState = readRecordState.copy(record = value))
        QuickFieldId.RECORD_SFI -> copy(readRecordState = readRecordState.copy(sfi = value))
        QuickFieldId.READ_FILE_FID -> copy(readFileState = readFileState.copy(fileId = value))
        QuickFieldId.READ_FILE_SFI -> copy(readFileState = readFileState.copy(sfi = value))
    }
