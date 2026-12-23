package io.github.stuartyboarder.kardworkbench.script.api

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.internal.CardLogAdapter
import io.github.stuartyboarder.kardworkbench.iso7816.api.SendApduResult
import io.github.stuartyboarder.kardworkbench.iso7816.internal.Iso7816OperationsAdapter
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFake
import io.github.stuartyboarder.kardworkbench.script.internal.ScriptOperationsAdapter
import io.github.stuartyboarder.kardworkbench.script.internal.ScriptStep
import io.github.stuartyboarder.kardworkbench.script.internal.displayString
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeTypeOf
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.nio.charset.StandardCharsets
import java.nio.file.Files

class ScriptOperationsTest {
    @Test
    fun `exposes no current line before a script is loaded`() {
        val operations = operations()

        // when
        val line = operations.currentLine

        // then
        line shouldBe ""
    }

    @Test
    fun `ignores run before a script is loaded`() {
        val fake = ReaderManagerFake()
        val operations = operations(fake)

        // when
        operations.executeScript()

        // then
        fake.sentCommands shouldBe emptyList()
    }

    @Test
    fun `ignores step before a script is loaded`() {
        val fake = ReaderManagerFake()
        val operations = operations(fake)

        // when
        operations.stepScript()

        // then
        fake.sentCommands shouldBe emptyList()
    }

    @Test
    fun `exposes no current line after loading an empty script`() {
        withScript("[]") { path ->
            val operations = operations()
            operations.loadScript(path)

            // when
            val line = operations.currentLine

            // then
            line shouldBe ""
        }
    }

    @Test
    fun `ignores run and step after loading an empty script`() {
        withScript("[]") { path ->
            val fake = ReaderManagerFake()
            val operations = operations(fake)
            operations.loadScript(path)

            // when
            operations.executeScript()
            operations.stepScript()

            // then
            fake.sentCommands shouldBe emptyList()
        }
    }

    @Test
    fun `exposes the next step after loading a script`() {
        withScript(twoSteps) { path ->
            val operations = operations()
            operations.loadScript(path)

            // when
            val line = operations.currentLine

            // then
            line shouldBe "1: FIRST"
        }
    }

    @Test
    fun `exposes the next step after stepping`() {
        withScript(twoSteps) { path ->
            val operations = operations(twoStepFake())
            operations.loadScript(path)

            // when
            operations.stepScript()

            // then
            operations.currentLine shouldBe "2: SECOND"
        }
    }

    @Test
    fun `stops after running all steps`() {
        withScript(twoSteps) { path ->
            val operations = operations(twoStepFake())
            operations.loadScript(path)

            // when
            operations.executeScript()

            // then
            operations.currentLine shouldBe "END"
            operations.stepScript()
        }
    }

    @Test
    fun `stops after stepping past the last step`() {
        withScript(twoSteps) { path ->
            val operations = operations(twoStepFake())
            operations.loadScript(path)

            // when
            operations.stepScript()
            operations.stepScript()

            // then
            operations.currentLine shouldBe "END"
            operations.stepScript()
        }
    }

    @Test
    fun `loads an apdu step and logs its label`() {
        withScript(
            """
            [
              {
                "type": "apdu",
                "label": "SELECT MF",
                "cla": "00",
                "ins": "A4",
                "p1": "00",
                "p2": "00",
                "data": "3F00",
                "le": "00"
              }
            ]
            """.trimIndent(),
        ) { path ->
            val fake =
                ReaderManagerFake(
                    commands = mapOf(ReaderManagerFake.select("3F00") to ReaderManagerFake.success()),
                )
            val log = CardLogAdapter()
            val received = mutableListOf<String>()
            log.setSink { received.add(it) }
            log.setEnabled(LogItem.COMMENTS, true)
            val operations = operations(fake, log)

            operations.loadScript(path)
            operations.executeScript()

            fake.sentCommands.single() shouldBe "00A40000023F0000"
            received shouldBe listOf("// SELECT MF")
        }
    }

    @Test
    fun `exposes the apdu response from a successful step`() {
        withScript(selectMfScript) { path ->
            val fake =
                ReaderManagerFake(
                    commands = mapOf("00A40000023F0000" to ReaderManagerFake.success("1122")),
                )
            val operations = operations(fake)
            operations.loadScript(path)

            // when
            val result = operations.executeScript()

            // then
            val success = result.shouldBeTypeOf<ScriptRunResult.Success>()
            val step = success.steps.single()
            assertSoftly {
                step.line shouldBe "SELECT MF"
                val outcome = step.outcome.shouldBeTypeOf<ScriptStepOutcome.Apdu>()
                outcome.result shouldBe SendApduResult.Success(StatusWord.Success, "1122")
            }
        }
    }

    @Test
    fun `stops after a failed apdu step and exposes the failure`() {
        withScript(twoSteps) { path ->
            val fake =
                ReaderManagerFake(
                    commands =
                        mapOf(
                            "00A4000000" to ReaderManagerFake.error(StatusWord.SecurityStatusNotSatisfied),
                            "00B0000000" to ReaderManagerFake.success(),
                        ),
                )
            val operations = operations(fake)
            operations.loadScript(path)

            // when
            val result = operations.executeScript()

            // then
            val failure = result.shouldBeTypeOf<ScriptRunResult.Failure>()
            assertSoftly {
                failure.failedStep.line shouldBe "FIRST"
                failure.completedSteps shouldBe emptyList()
                val outcome = failure.failedStep.outcome.shouldBeTypeOf<ScriptStepOutcome.Apdu>()
                outcome.result shouldBe SendApduResult.Failure(StatusWord.SecurityStatusNotSatisfied)
                operations.currentLine shouldBe "1: FIRST"
                fake.sentCommands shouldBe listOf("00A4000000")
            }
        }
    }

    @Test
    fun `keeps the failed step current when stepping`() {
        withScript(twoSteps) { path ->
            val fake =
                ReaderManagerFake(
                    commands =
                        mapOf(
                            "00A4000000" to ReaderManagerFake.error(StatusWord.SecurityStatusNotSatisfied),
                        ),
                )
            val operations = operations(fake)
            operations.loadScript(path)

            // when
            val result = operations.stepScript()

            // then
            val failure = result.shouldBeTypeOf<ScriptRunResult.Failure>()
            assertSoftly {
                failure.failedStep.line shouldBe "FIRST"
                failure.completedSteps shouldBe emptyList()
                operations.currentLine shouldBe "1: FIRST"
                fake.sentCommands shouldBe listOf("00A4000000")
            }
        }
    }

    @Test
    fun `stops after a failed reset and exposes the failure`() {
        withScript(
            """
            [
              { "type": "reset", "label": "RESET" },
              { "type": "apdu", "label": "SELECT MF", "cla": "00", "ins": "A4", "p1": "00", "p2": "00", "le": "00" }
            ]
            """.trimIndent(),
        ) { path ->
            val fake = ReaderManagerFake(resetResult = CardConnectionResult.NoCardPresent("Virtual Reader"))
            val log = CardLogAdapter()
            val operations = ScriptOperationsAdapter(Iso7816OperationsAdapter(log, fake), log, fake)
            operations.loadScript(path)

            // when
            val result = operations.executeScript()

            // then
            val failure = result.shouldBeTypeOf<ScriptRunResult.Failure>()
            assertSoftly {
                failure.failedStep.line shouldBe "RESET"
                failure.failedStep.outcome shouldBe
                    ScriptStepOutcome.Reset(CardConnectionResult.NoCardPresent("Virtual Reader"))
                fake.sentCommands shouldBe emptyList()
            }
        }
    }

    @Test
    fun `executes reset and read records steps`() {
        withScript(
            """
            [
              { "type": "reset", "label": "END" },
              { "type": "readRecords", "fid": "2F00", "label": "Directory" },
              { "type": "readRecords", "sfi": 1 }
            ]
            """.trimIndent(),
        ) { path ->
            val fake =
                ReaderManagerFake(
                    commands =
                        mapOf(
                            ReaderManagerFake.select("2F00") to ReaderManagerFake.success(),
                            "00B2010400" to ReaderManagerFake.success("0101"),
                            "00B2020400" to ReaderManagerFake.error(StatusWord.RecordNotFound),
                            "00B2010C00" to ReaderManagerFake.success("0202"),
                            "00B2020C00" to ReaderManagerFake.error(StatusWord.RecordNotFound),
                        ),
                )
            val operations = operations(fake)

            operations.loadScript(path)
            operations.executeScript()

            fake.sentCommands.first() shouldBe "00A40000022F0000"
            fake.sentCommands.last() shouldBe "00B2020C00"
        }
    }

    @Test
    fun `reports the current step with its label`() {
        withScript(
            """
            [
              {
                "type": "apdu",
                "label": "SELECT MF",
                "cla": "00",
                "ins": "A4",
                "p1": "00",
                "p2": "00",
                "data": "3F00",
                "le": "00"
              }
            ]
            """.trimIndent(),
        ) { path ->
            val operations = operations(ReaderManagerFake())

            // when
            val result = operations.loadScript(path)

            // then
            result shouldBe LoadScriptResult.Success
            operations.currentLine shouldBe "1: SELECT MF"
        }
    }

    @Test
    fun `rejects a read records step without fid or sfi`() {
        val file = Files.createTempFile("kardreader-script", ".json")
        try {
            // given
            Files.write(file, "[{\"type\":\"readRecords\"}]".toByteArray(StandardCharsets.UTF_8))
            val operations = operations(ReaderManagerFake())

            // when
            val result = operations.loadScript(file.toString())

            // then
            assertSoftly {
                result.shouldBeTypeOf<LoadScriptResult.InvalidScript>()
                result.error shouldBe "A readRecords step must specify exactly one of fid or sfi"
                operations.currentLine shouldBe ""
                operations.stepScript() shouldBe ScriptRunResult.Success(emptyList())
            }
        } finally {
            Files.deleteIfExists(file)
        }
    }

    @Test
    fun `rejects a script with invalid hex`() {
        val file = Files.createTempFile("kardreader-script", ".json")
        try {
            // given
            Files.write(file, invalidHex.toByteArray(StandardCharsets.UTF_8))
            val operations = operations(ReaderManagerFake())

            // when
            val result = operations.loadScript(file.toString())

            // then
            assertSoftly {
                result.shouldBeTypeOf<LoadScriptResult.InvalidScript>()
                result.error shouldBe "An apdu step's cla must be one hex byte, got '0G'"
                operations.currentLine shouldBe ""
                operations.stepScript() shouldBe ScriptRunResult.Success(emptyList())
            }
        } finally {
            Files.deleteIfExists(file)
        }
    }

    @Test
    fun `fails when the script file does not exist`() {
        // given
        val operations = operations(ReaderManagerFake())

        // when
        val result = operations.loadScript("file-that-does-not-exist.json")

        // then
        assertSoftly {
            result.shouldBeTypeOf<LoadScriptResult.Failure>()
            result.error shouldContain "No such file or directory"
        }
    }

    @Test
    fun `fails when the script file is not valid json`() {
        val file = Files.createTempFile("kardreader-script", ".json")
        try {
            // given
            Files.write(file, "this is not json".toByteArray(StandardCharsets.UTF_8))
            val operations = operations(ReaderManagerFake())

            // when
            val result = operations.loadScript(file.toString())

            // then
            assertSoftly {
                result.shouldBeTypeOf<LoadScriptResult.InvalidScript>()
                result.error shouldContain "Unexpected JSON token"
            }
        } finally {
            Files.deleteIfExists(file)
        }
    }

    @Nested
    inner class DisplayString {
        @Test
        fun `displays the label when one is present`() {
            // given
            val apdu = `an apdu`(label = "APDU")

            // expect
            apdu.displayString shouldBe "APDU"
        }

        @Test
        fun `displays a case 1 APDU`() {
            // given
            val apdu = `an apdu`(data = null, le = null)

            // expect
            apdu.displayString shouldBe "00 01 02 03"
        }

        @Test
        fun `displays a case 2 APDU`() {
            // given
            val apdu = `an apdu`(data = null)

            // expect
            apdu.displayString shouldBe "00 01 02 03 05"
        }

        @Test
        fun `displays a case 3 APDU`() {
            // given
            val apdu = `an apdu`(le = null)

            // expect
            apdu.displayString shouldBe "00 01 02 03 xx 0404"
        }

        @Test
        fun `displays a case 4 APDU`() {
            // given
            val apdu = `an apdu`()

            // expect
            apdu.displayString shouldBe "00 01 02 03 xx 0404 05"
        }

        private fun `an apdu`(
            cla: String = "00",
            ins: String = "01",
            p1: String = "02",
            p2: String = "03",
            data: String? = "0404",
            le: String? = "05",
            label: String? = null,
        ): ScriptStep =
            ScriptStep.Apdu(
                cla = cla,
                ins = ins,
                p1 = p1,
                p2 = p2,
                data = data,
                le = le,
                label = label,
            )
    }

    private val selectMfScript =
        """
        [
          {
            "type": "apdu",
            "label": "SELECT MF",
            "cla": "00",
            "ins": "A4",
            "p1": "00",
            "p2": "00",
            "data": "3F00",
            "le": "00"
          }
        ]
        """.trimIndent()

    private val twoSteps =
        """
        [
          {"type":"apdu","label":"FIRST","cla":"00","ins":"A4","p1":"00","p2":"00","le":"00"},
          {"type":"apdu","label":"SECOND","cla":"00","ins":"B0","p1":"00","p2":"00","le":"00"}
        ]
        """.trimIndent()

    private val invalidHex =
        """
        [
          {"type":"apdu","label":"FIRST","cla":"0G","ins":"A4","p1":"00","p2":"00","le":"00"}
        ]
        """.trimIndent()

    private fun twoStepFake() =
        ReaderManagerFake(
            commands =
                mapOf(
                    "00A4000000" to ReaderManagerFake.success(),
                    "00B0000000" to ReaderManagerFake.success(),
                ),
        )

    private fun operations(
        fake: ReaderManagerFake = ReaderManagerFake(),
        log: CardLog = CardLogAdapter(),
    ): ScriptOperations = ScriptOperations(Iso7816OperationsAdapter(log, fake), log, fake)

    private fun withScript(
        json: String,
        block: (String) -> Unit,
    ) {
        val file = Files.createTempFile("kardreader-operations", ".json")
        try {
            Files.write(file, json.toByteArray())
            block(file.toString())
        } finally {
            Files.deleteIfExists(file)
        }
    }
}
