package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.shouldBe
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class APDUResponseTest {
    @ParameterizedTest
    @ValueSource(strings = ["9000", "9100", "91A0", "91AF"])
    fun `indicates success for positive status codes`(hexSw: String) {
        // given
        val status = StatusWord.fromInt(hexSw.toInt(16))

        // expect
        assertSoftly(APDUResponse(hexSw, status, "AABB".hexToByteString())) {
            isSuccess shouldBe true
            isError shouldBe false
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["6982", "6A82", "6A83"])
    fun `indicates error for negative status codes`(hexSw: String) {
        // given
        val status = StatusWord.fromInt(hexSw.toInt(16))

        // expect
        assertSoftly(APDUResponse(hexSw, status, "AABB".hexToByteString())) {
            isSuccess shouldBe false
            isError shouldBe true
        }
    }
}
