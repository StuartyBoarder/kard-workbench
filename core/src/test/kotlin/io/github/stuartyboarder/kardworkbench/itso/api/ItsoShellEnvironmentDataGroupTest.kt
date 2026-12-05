package io.github.stuartyboarder.kardworkbench.itso.api

import io.github.stuartyboarder.kardworkbench.itso.internal.parseItsoShellEnvironmentDataGroup
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Test

class ItsoShellEnvironmentDataGroupTest {
    @Test
    fun `parses a full shell environment data group`() {
        val dataGroup = parseItsoShellEnvironmentDataGroup(FULL_SHELL_HEX.hexToByteString())

        dataGroup shouldBe
            ItsoShellEnvironmentDataGroup(
                shellLength = 6,
                shellBitMap = 1,
                shellFormatRevision = 1,
                isrn = Isrn("633597", "0001", "0000001", "4"),
                fvc = "02",
                ksc = "0A",
                kvc = "03",
                expiryDate = ItsoDate.Valid(date = LocalDate(2018, 11, 21), rawBits = 0x1F3A),
                sectorSize = 16,
                sectorCount = 3,
                directoryEntryCount = 8,
                sectorChainTableSize = 4,
                seCrc = "1234",
            )
    }

    @Test
    fun `parses a zero shell expiry date as invalid`() {
        // when
        val dataGroup =
            parseItsoShellEnvironmentDataGroup(FULL_SHELL_HEX.replace("1F3A", "0000").hexToByteString())

        // then
        dataGroup?.expiryDate shouldBe ItsoDate.Invalid(rawBits = 0)
    }

    @Test
    fun `parses the optional multi-application card reference`() {
        val dataGroup = parseItsoShellEnvironmentDataGroup(MCRN_SHELL_HEX.hexToByteString())

        dataGroup?.mcrn shouldBe "1234567890123456"
        dataGroup?.seCrc shouldBe "ABCD"
    }

    @Test
    fun `returns null for malformed data`() {
        parseItsoShellEnvironmentDataGroup("00".hexToByteString()).shouldBeNull()
        parseItsoShellEnvironmentDataGroup("FFFF".hexToByteString()).shouldBeNull()
    }

    private companion object {
        const val FULL_SHELL_HEX = "1811633597000100000014020A031F3A1003080400001234"
        const val MCRN_SHELL_HEX = "2031633597000100000014020A031F3A100308041234567890123456FFFFABCD"
    }
}
