package io.github.stuartyboarder.kardworkbench.script.api

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadBinaryResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordsResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SendApduResult

sealed interface ScriptRunResult {
    data class Success(
        val steps: List<ScriptStepResult>,
    ) : ScriptRunResult

    data class Failure(
        val failedStep: ScriptStepResult,
        val completedSteps: List<ScriptStepResult>,
    ) : ScriptRunResult
}

data class ScriptStepResult(
    val line: String,
    val outcome: ScriptStepOutcome,
)

sealed interface ScriptStepOutcome {
    data class Reset(
        val result: CardConnectionResult,
    ) : ScriptStepOutcome

    data class Apdu(
        val result: SendApduResult,
    ) : ScriptStepOutcome

    data class ReadRecords(
        val result: ReadRecordsResult,
    ) : ScriptStepOutcome

    data class ReadBinary(
        val result: ReadBinaryResult,
    ) : ScriptStepOutcome
}
