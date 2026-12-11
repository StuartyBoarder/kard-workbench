package io.github.stuartyboarder.kardworkbench.script.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.iso7816.api.Iso7816Operations
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory
import io.github.stuartyboarder.kardworkbench.script.api.LoadScriptResult
import io.github.stuartyboarder.kardworkbench.script.api.ScriptOperations
import kotlinx.serialization.json.Json
import java.io.File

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
            lines = Json.decodeFromString<List<ScriptStep>>(File(path).readText())
            validate(lines)
            currentIndex = 0
            LoadScriptResult.Success
        } catch (e: IllegalArgumentException) {
            LoadScriptResult.Failure(e.message.orEmpty())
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

    override fun executeScript() {
        if (lines.isEmpty()) return
        lines.forEach { step ->
            step.execute()
            currentIndex++
        }
    }

    override fun stepScript() {
        if (lines.isEmpty() || currentIndex >= lines.size) return
        lines[currentIndex].execute()
        currentIndex++
    }

    private fun ScriptStep.execute() {
        this.label?.let {
            log.logIfNoBlank(LogItem.COMMENTS) { line("// $it") }
        }
        when (this) {
            is ScriptStep.Reset -> {
                readerManager.reset()
            }
            is ScriptStep.Apdu -> {
                iso7816Operations.sendApdu(
                    cla = cla.trim(),
                    ins = this.ins.trim(),
                    p1 = this.p1.trim(),
                    p2 = this.p2.trim(),
                    data = this.data?.trim(),
                    le = this.le?.trim(),
                )
            }
            is ScriptStep.ReadRecords -> {
                fid?.let { iso7816Operations.readAllRecords(fid) }
                    ?: iso7816Operations.readAllRecords(checkNotNull(sfi))
            }
            is ScriptStep.ReadBinary -> {
                iso7816Operations.readBinaryFile(fid)
            }
        }
    }
}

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
