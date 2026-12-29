package io.github.stuartyboarder.kardworkbench.itso.internal

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class BusStopRepositoryTest {
    @Test
    fun `finds the first and last stops in the file`() {
        BusStopRepository.getStopName("00012222") shouldBe "Saville Road (Stop B)"
        BusStopRepository.getStopName("97992397") shouldBe "The Hub (adj)"
    }

    @Test
    fun `pads a short code with zeros`() {
        BusStopRepository.getStopName("12222") shouldBe "Saville Road (Stop B)"
    }

    @Test
    fun `returns null for a code that is not listed or is too long`() {
        BusStopRepository.getStopName("00000000") shouldBe null
        BusStopRepository.getStopName("99999999") shouldBe null
        BusStopRepository.getStopName("123456789") shouldBe null
    }
}
