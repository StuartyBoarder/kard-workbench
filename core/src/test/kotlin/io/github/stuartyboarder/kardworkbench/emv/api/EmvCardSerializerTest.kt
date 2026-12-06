package io.github.stuartyboarder.kardworkbench.emv.api

import com.github.devnied.emvnfccard.model.EmvCard
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Date

class EmvCardSerializerTest {
    private val json = Json

    @Test
    fun `serializes meaningful emv card fields and omits empty defaults`() {
        // given
        val card =
            EmvCard().apply {
                holderFirstname = "JOHN"
                holderLastname = "DOE"
                at = ""
                bic = null
            }

        // when
        val result = json.encodeToJsonElement(EmvCardSerializer, card).jsonObject

        // then
        result["holderFirstname"]?.jsonPrimitive?.content shouldBe "JOHN"
        result["holderLastname"]?.jsonPrimitive?.content shouldBe "DOE"
        result["at"].shouldBeNull()
        result["bic"].shouldBeNull()
    }

    @Test
    fun `reflective serialization filters sentinel values and formats common types`() {
        // given
        val value =
            Sample(
                name = "Alice",
                blank = " ",
                missingInt = -1,
                count = 2,
                enabled = true,
                bytes = byteArrayOf(0x0A, 0x0B),
                emptyBytes = byteArrayOf(),
                date =
                    Date.from(
                        LocalDate
                            .of(2024, 1, 2)
                            .atStartOfDay()
                            .toInstant(ZoneOffset.UTC),
                    ),
            )

        // when
        val result = value.toReflectiveJson().shouldBeInstanceOf<JsonObject>()

        // then
        result["name"] shouldBe JsonPrimitive("Alice")
        result["blank"].shouldBeNull()
        result["missingInt"].shouldBeNull()
        result["count"] shouldBe JsonPrimitive(2)
        result["enabled"] shouldBe JsonPrimitive(true)
        result["bytes"] shouldBe JsonPrimitive("0A0B")
        result["emptyBytes"].shouldBeNull()
        result["date"] shouldBe JsonPrimitive("2024-01-02")
    }

    @Test
    fun `reflective serialization ignores cyclic references`() {
        // given
        val node = Node("root")
        node.self = node

        // when
        val result = node.toReflectiveJson().shouldBeInstanceOf<JsonObject>()

        // then
        result["name"] shouldBe JsonPrimitive("root")
        result["self"].shouldBeNull()
    }

    data class Sample(
        var name: String? = null,
        var blank: String? = null,
        var missingInt: Int = -1,
        var count: Int = 0,
        var enabled: Boolean = false,
        var bytes: ByteArray? = null,
        var emptyBytes: ByteArray? = null,
        var date: Date? = null,
    )

    class Node(
        var name: String,
    ) {
        var self: Node? = null
    }
}
