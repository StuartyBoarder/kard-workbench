package io.github.stuartyboarder.kardworkbench.itso.api

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class ShortRailNlcTest {
    @ParameterizedTest
    @CsvSource(
        value = [
            "1016,Cannock",
            "1110,Longbridge",
            "9998,Westerton",
        ],
    )
    fun `translates an nlc to a station name`(
        nlc: String,
        expectedName: String,
    ) {
        // given
        val loc = Loc1Payload.ShortRailNlc(nlc)

        // expect
        loc.name shouldBe expectedName
    }

    @Test
    fun `translates an unknown nlc as Unknown`() {
        // given
        val loc = Loc1Payload.ShortRailNlc("1234")

        // expect
        loc.name shouldBe "Unknown"
    }
}
