package io.github.stuartyboarder.kardworkbench.app.common

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class HexKeyboardTest {
    @Test
    fun `done invokes the dismiss callback`() =
        runComposeUiTest {
            // given
            var value by mutableStateOf("A0")
            val state = HexPadState()
            var done = false

            setContent {
                MaterialTheme {
                    state.bind(
                        value = { value },
                        mode = KeypadMode.HEX,
                        enabled = true,
                        onValueChange = { value = it },
                    )
                    HexKeyboard(state = state, onDone = { done = true })
                }
            }

            // when
            onNodeWithText("Done").performClick()

            // then
            done shouldBe true
        }

    @Test
    fun `clears the pad when a bound field loses focus`() =
        runComposeUiTest {
            // given
            var value by mutableStateOf("A0")
            val state = HexPadState()

            setContent {
                MaterialTheme {
                    Column {
                        CodeField(
                            label = "APDU",
                            value = value,
                            onValueChange = { value = it },
                            keypadMode = KeypadMode.HEX,
                            hexPadState = state,
                        )
                        Button(onClick = {}) { Text("Other") }
                    }
                }
            }

            // when
            onNodeWithText("A0").performClick()
            state.active shouldBe true
            onNodeWithText("Other").performClick()

            // then
            state.active shouldBe false
        }

    @Test
    fun `switches the pad to the newly focused field`() =
        runComposeUiTest {
            // given
            var first by mutableStateOf("A0")
            var second by mutableStateOf("B1")
            val state = HexPadState()

            setContent {
                MaterialTheme {
                    Column {
                        CodeField(
                            label = "First",
                            value = first,
                            onValueChange = { first = it },
                            keypadMode = KeypadMode.HEX,
                            hexPadState = state,
                        )
                        CodeField(
                            label = "Second",
                            value = second,
                            onValueChange = { second = it },
                            keypadMode = KeypadMode.DECIMAL,
                            hexPadState = state,
                        )
                    }
                }
            }

            // when
            onNodeWithText("A0").performClick()
            onNodeWithText("B1").performClick()

            // then
            state.active shouldBe true
            state.mode shouldBe KeypadMode.DECIMAL
        }

    @Test
    fun `keeps the pad active while its keys are tapped`() =
        runComposeUiTest {
            // given
            var value by mutableStateOf("A0")
            val state = HexPadState()

            setContent {
                MaterialTheme {
                    Column {
                        CodeField(
                            label = "APDU",
                            value = value,
                            onValueChange = { value = it },
                            keypadMode = KeypadMode.HEX,
                            hexPadState = state,
                        )
                        HexKeyboard(state = state)
                    }
                }
            }

            // when
            onNodeWithText("A0").performClick()
            onNodeWithText("F").performClick()

            // then
            state.active shouldBe true
        }

    @Test
    fun `tapping hex keys appends to the active value`() =
        runComposeUiTest {
            // given
            var value by mutableStateOf("")
            val state = HexPadState()

            setContent {
                MaterialTheme {
                    state.bind(
                        value = { value },
                        mode = KeypadMode.HEX,
                        enabled = true,
                        onValueChange = { value = it },
                    )
                    HexKeyboard(state = state)
                }
            }

            // when
            onNodeWithText("A").performClick()
            onNodeWithText("0").performClick()
            onNodeWithText("F").performClick()

            // then
            value shouldBe "A0F"
        }

    @Test
    fun `backspace removes the last character`() =
        runComposeUiTest {
            // given
            var value by mutableStateOf("ABCD")
            val state = HexPadState()

            setContent {
                MaterialTheme {
                    state.bind(
                        value = { value },
                        mode = KeypadMode.HEX,
                        enabled = true,
                        onValueChange = { value = it },
                    )
                    HexKeyboard(state = state)
                }
            }

            // when
            onNodeWithText("⌫").performClick()

            // then
            value shouldBe "ABC"
        }

    @Test
    fun `keys do nothing when there is no active target`() =
        runComposeUiTest {
            // given
            val state = HexPadState()

            setContent {
                MaterialTheme {
                    HexKeyboard(state = state)
                }
            }

            // when / then (no crash, no-op)
            onNodeWithText("A").performClick()
            onNodeWithText("⌫").performClick()
        }

    @Test
    fun `decimal mode ignores hex letters`() =
        runComposeUiTest {
            // given
            var value by mutableStateOf("")
            val state = HexPadState()

            setContent {
                MaterialTheme {
                    state.bind(
                        value = { value },
                        mode = KeypadMode.DECIMAL,
                        enabled = true,
                        onValueChange = { value = it },
                    )
                    HexKeyboard(state = state)
                }
            }

            // when
            onNodeWithText("1").performClick()
            onNodeWithText("2").performClick()
            onNodeWithText("CLR").performClick()
            onNodeWithText("9").performClick()

            // then
            value shouldBe "9"
        }

    @Test
    fun `typing past the maximum length is rejected`() =
        runComposeUiTest {
            // given
            var value by mutableStateOf("80")

            setContent {
                MaterialTheme {
                    CodeField("CLA", value, { value = it }, maxLength = 2)
                }
            }

            // when
            onNode(hasSetTextAction()).performTextInput("A")
            waitForIdle()

            // then
            onNode(hasSetTextAction()).assertTextEquals("80")
            value shouldBe "80"
        }
}
