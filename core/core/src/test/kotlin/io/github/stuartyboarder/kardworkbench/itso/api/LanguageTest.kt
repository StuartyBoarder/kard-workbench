package io.github.stuartyboarder.kardworkbench.itso.api

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class LanguageTest {
    @Test
    fun `maps every assigned code to a valid ISO 639-1 code`() {
        // given
        val assignedCodes =
            (1..MAX_ITSO_CODE)
                .mapNotNull { Language.fromCode(it).isoCode }

        // when
        val invalidCodes = assignedCodes.filterNot { it in ISO_639_1 || it in LEGACY_ISO_639_1 }

        // then
        invalidCodes.shouldBeEmpty()
    }

    @ParameterizedTest(name = "ITSO code {0} is {1}")
    @CsvSource("35, cu", "43, nl", "55, gl", "70, io", "71, ig", "187, zu")
    fun `maps the corrected language codes to their ISO 639-1 codes`(
        code: Int,
        expected: String,
    ) {
        // expect
        Language.fromCode(code).isoCode shouldBe expected
    }

    companion object {
        private const val MAX_ITSO_CODE = 255

        private val ISO_639_1 =
            listOf(
                "aa ab ae af ak am an ar as av ay az ba be bg bh bi bm bn bo",
                "br bs ca ce ch co cr cs cu cv cy da de dv dz ee el en eo es",
                "et eu fa ff fi fj fo fr fy ga gd gl gn gu gv ha he hi ho hr",
                "ht hu hy hz ia id ie ig ii ik io is it iu ja jv ka kg ki kj",
                "kk kl km kn ko kr ks ku kv kw ky la lb lg li ln lo lt lu lv",
                "mg mh mi mk ml mn mr ms mt my na nb nd ne ng nl nn no nr nv",
                "ny oc oj om or os pa pi pl ps pt qu rm rn ro ru rw sa sc sd",
                "se sg si sk sl sm sn so sq sr ss st su sv sw ta te tg th ti",
                "tk tl tn to tr ts tt tw ty ug uk ur uz ve vi vo wa wo xh yi",
                "yo za zh zu",
            ).flatMap { it.split(' ') }

        // Withdrawn from ISO 639-1 but still assigned in ITSO TS 1000-5 for legacy cards.
        private val LEGACY_ISO_639_1 = setOf("mo", "sh")
    }
}
