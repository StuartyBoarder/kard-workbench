package io.github.stuartyboarder.kardworkbench.app.common

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.app.common.UserMessages.genericFailure
import io.github.stuartyboarder.kardworkbench.app.common.UserMessages.messageContent
import io.github.stuartyboarder.kardworkbench.app.common.storedapdu.ReadStoredApduListResult
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadBinaryResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordsResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SelectResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SendApduResult
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.script.api.LoadScriptResult
import io.github.stuartyboarder.kardworkbench.script.api.ScriptRunResult
import io.github.stuartyboarder.kardworkbench.script.api.ScriptStepOutcome
import io.github.stuartyboarder.kardworkbench.script.api.ScriptStepResult
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

class UserMessageMapperTest {
    @Test
    fun `maps a missing selected file to an actionable error`() {
        // when
        val message = SelectResult.FileNotFound.messageContent()

        // then
        assertSoftly(message) {
            severity shouldBe MessageSeverity.WARNING
            message.message.text() shouldContain "file was not found"
        }
    }

    @Test
    fun `maps an unrecognised select status word to an error`() {
        // when
        val message = SelectResult.Failure(StatusWord.Unknown(0x1234)).messageContent()

        // then
        assertSoftly(message) {
            severity shouldBe MessageSeverity.ERROR
            message.message.text() shouldBe "The card returned an unrecognised status word 0x1234."
        }
    }

    @Test
    fun `maps a binary read failure to an error without the raw status`() {
        // when
        val message =
            ReadBinaryResult.Failure(StatusWord.SecurityStatusNotSatisfied).messageContent()

        // then
        assertSoftly(message) {
            severity shouldBe MessageSeverity.ERROR
        }
    }

    @Test
    fun `maps a truncated binary read to a warning`() {
        // when
        val message =
            ReadBinaryResult.Success("AABB", truncated = true).messageContent()

        // then
        assertSoftly(message) {
            severity shouldBe MessageSeverity.WARNING
            message.message.text() shouldContain "before the end of the file"
        }
    }

    @Test
    fun `maps a record read failure to an error`() {
        // when
        val message =
            ReadRecordResult.Failure(StatusWord.RecordNotFound).messageContent()

        // then
        assertSoftly(message) {
            severity shouldBe MessageSeverity.ERROR
        }
    }

    @Test
    fun `maps a missing record file to an error`() {
        // when
        val message = ReadRecordsResult.FileNotFound.messageContent()

        // then
        assertSoftly(message) {
            severity shouldBe MessageSeverity.WARNING
            message.message.text() shouldContain "file was not found"
        }
    }

    @Test
    fun `maps a missing card to a warning`() {
        // when
        val message = CardConnectionResult.NoCardPresent("Reader A").messageContent("Reader A")

        // then
        assertSoftly(message) {
            severity shouldBe MessageSeverity.WARNING
            message.message.text() shouldContain "Reader A"
        }
    }

    @Test
    fun `maps emv failure to an error without exposing the raw failure`() {
        // when
        val message = ReadEmvCardResult.Failure("third-party exception").messageContent()

        // then
        assertSoftly(message) {
            severity shouldBe MessageSeverity.ERROR
            message.message.text() shouldContain "EMV card"
            message.message.text() shouldNotContain "third-party exception"
        }
    }

    @Test
    fun `maps a missing itso application to a warning`() {
        // when
        val message = ReadItsoShellResult.NoItsoApplication.messageContent()

        // then
        assertSoftly(message) {
            severity shouldBe MessageSeverity.WARNING
            message.message.text() shouldContain "does not contain an ITSO application"
        }
    }

    @Test
    fun `maps an itso failure to a warning`() {
        // when
        val message = ReadItsoShellResult.InvalidShellEnvironment.messageContent()

        // then
        assertSoftly(message) {
            severity shouldBe MessageSeverity.WARNING
            message.message.text() shouldBe "Card contains an invalid ITSO shell environment."
        }
    }

    @Test
    fun `maps malformed stored apdu data to a warning without exposing the parse error`() {
        // when
        val message = ReadStoredApduListResult.Failure("Unexpected JSON token").messageContent()

        // then
        assertSoftly(message!!) {
            severity shouldBe MessageSeverity.WARNING
            message.message.text() shouldContain "Stored APDUs"
            message.message.text() shouldNotContain "Unexpected JSON token"
        }
    }

    @Test
    fun `maps a failed script run to an error naming the step`() {
        // given
        val result =
            ScriptRunResult.Failure(
                failedStep =
                    ScriptStepResult(
                        line = "SELECT MF",
                        outcome =
                            ScriptStepOutcome.Apdu(
                                SendApduResult.Failure(StatusWord.SecurityStatusNotSatisfied),
                            ),
                    ),
                completedSteps = emptyList(),
            )

        // when
        val message = result.messageContent()!!

        // then
        assertSoftly(message) {
            severity shouldBe MessageSeverity.ERROR
            message.message.text() shouldContain "SELECT MF"
            message.message.text() shouldContain "live log"
        }
    }

    @Test
    fun `maps a successful script run to no message`() {
        // expect
        ScriptRunResult.Success(emptyList()).messageContent() shouldBe null
    }

    @Test
    fun `maps a failed operation to a generic actionable error`() {
        // when
        val message = MessageId.LOAD_SCRIPT.genericFailure()

        // then
        assertSoftly(message) {
            severity shouldBe MessageSeverity.ERROR
            message.message.text() shouldContain "load the script"
            message.message.text() shouldContain "live log"
            message.message.text() shouldNotContain "Action failed"
        }
    }

    @Test
    fun `maps an invalid script load failure to an error`() {
        // given
        val error = LoadScriptResult.InvalidScript("It's a bad script")

        // when
        val result = error.messageContent("dummy.json")

        // then
        result.shouldNotBeNull()
        assertSoftly(result) {
            severity shouldBe MessageSeverity.ERROR
            message.text() shouldContain "It's a bad script"
            message.text() shouldContain "dummy.json"
        }
    }

    private fun UiText.text() = runBlocking { load() }
}
