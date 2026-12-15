package io.github.stuartyboarder.kardworkbench.script.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.Iso7816Operations
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadBinaryResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordsResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SendApduResult
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory
import io.github.stuartyboarder.kardworkbench.script.api.LoadScriptResult
import io.github.stuartyboarder.kardworkbench.script.api.ScriptOperations
import io.github.stuartyboarder.kardworkbench.script.api.ScriptRunResult
import io.github.stuartyboarder.kardworkbench.script.api.ScriptStepOutcome
import io.github.stuartyboarder.kardworkbench.script.api.ScriptStepResult
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileNotFoundException

internal class ScriptOperationsAdapter(
    private val iso7816Operations: Iso7816Operations,
    private val log: CardLog,
    private val readerManager: ReaderManager = ReaderManagerFactory.readerManager(log),
) : ScriptOperations {
    private var currentIndex = 0
    private var lines = listOf<ScriptStep>()

    override val currentLine: String
        get() =
            when {
                lines.isEmpty() -> ""
                currentIndex >= lines.size -> "END"
                else -> "${currentIndex + 1}: ${lines[currentIndex].displayString}"
            }

    override fun loadScript(path: String): LoadScriptResult =
        try {
            val script = Json.decodeFromString<List<ScriptStep>>(File(path).readText())
            validate(script)
            lines = script
            currentIndex = 0
            LoadScriptResult.Success
        } catch (e: IllegalArgumentException) {
            LoadScriptResult.InvalidScript(e.message.orEmpty())
        } catch (e: FileNotFoundException) {
            LoadScriptResult.InvalidScript(e.message.orEmpty())
        }

    private val hexByte = Regex("[0-9A-Fa-f]{2}")
    private val hexBytes = Regex("([0-9A-Fa-f]{2})*")

    private fun requireHexByte(
        name: String,
        value: String,
    ) = require(hexByte.matches(value)) {
        "An apdu step's $name must be one hex byte, got '$value'"
    }

    private fun validate(steps: List<ScriptStep>) {
        steps.filterIsInstance<ScriptStep.ReadRecords>().forEach {
            require((it.fid == null) != (it.sfi == null)) {
                "A readRecords step must specify exactly one of fid or sfi"
            }
        }
        steps.filterIsInstance<ScriptStep.Apdu>().forEach { apdu ->
            requireHexByte("cla", apdu.cla)
            requireHexByte("ins", apdu.ins)
            requireHexByte("p1", apdu.p1)
            requireHexByte("p2", apdu.p2)
            apdu.le?.let { requireHexByte("le", it) }
            apdu.data?.let { data ->
                require(hexBytes.matches(data)) {
                    "An apdu step's data must be an even number of hex digits, got '$data'"
                }
                require(data.length / 2 <= 255) {
                    "An apdu step's data must be at most 255 bytes, got ${data.length / 2}"
                }
            }
        }
    }

    override fun executeScript(): ScriptRunResult {
        if (lines.isEmpty()) return ScriptRunResult.Success(emptyList())
        currentIndex = 0
        val completedSteps = mutableListOf<ScriptStepResult>()
        lines.forEach { line ->
            val step = line.execute()
            if (step.outcome.isFailure) return step.toFailure(completedSteps)
            completedSteps.add(step)
            currentIndex++
        }
        return ScriptRunResult.Success(completedSteps)
    }

    override fun stepScript(): ScriptRunResult {
        if (lines.isEmpty() || currentIndex >= lines.size) return ScriptRunResult.Success(emptyList())
        val step = lines[currentIndex].execute()
        if (step.outcome.isFailure) return step.toFailure()
        currentIndex++
        return ScriptRunResult.Success(listOf(step))
    }

    private fun ScriptStep.execute(): ScriptStepResult {
        this.label?.let {
            log.logIfNoBlank(LogItem.COMMENTS) { line("// $it") }
        }
        val outcome =
            when (this) {
                is ScriptStep.Reset -> {
                    ScriptStepOutcome.Reset(readerManager.reset())
                }
                is ScriptStep.Apdu -> {
                    ScriptStepOutcome.Apdu(
                        iso7816Operations.sendApdu(
                            cla = cla.trim(),
                            ins = this.ins.trim(),
                            p1 = this.p1.trim(),
                            p2 = this.p2.trim(),
                            data = this.data?.trim(),
                            le = this.le?.trim(),
                        ),
                    )
                }
                is ScriptStep.ReadRecords -> {
                    ScriptStepOutcome.ReadRecords(
                        fid?.let { iso7816Operations.readAllRecords(it) }
                            ?: iso7816Operations.readAllRecords(checkNotNull(sfi)),
                    )
                }
                is ScriptStep.ReadBinary -> {
                    ScriptStepOutcome.ReadBinary(iso7816Operations.readBinaryFile(fid))
                }
            }
        return ScriptStepResult(displayString, outcome)
    }

    private val ScriptStepOutcome.isFailure: Boolean
        get() =
            when (this) {
                is ScriptStepOutcome.Reset -> {
                    result is CardConnectionResult.NoCardPresent
                }
                is ScriptStepOutcome.Apdu -> {
                    result is SendApduResult.Failure
                }
                is ScriptStepOutcome.ReadRecords -> {
                    result is ReadRecordsResult.Failure || result is ReadRecordsResult.FileNotFound
                }
                is ScriptStepOutcome.ReadBinary -> {
                    result is ReadBinaryResult.Failure || result is ReadBinaryResult.FileNotFound
                }
            }
}

private fun ScriptStepResult.toFailure(completedSteps: List<ScriptStepResult> = emptyList()): ScriptRunResult.Failure =
    ScriptRunResult.Failure(this, completedSteps.toList())

internal val ScriptStep.displayString: String
    get() =
        label ?: when (this) {
            is ScriptStep.Apdu -> {
                buildList {
                    add(cla)
                    add(ins)
                    add(p1)
                    add(p2)
                    data?.let {
                        add("xx")
                        add(it)
                    }
                    le?.let(::add)
                }.joinToString(" ")
            }
            else -> {
                this.javaClass.simpleName
            }
        }
