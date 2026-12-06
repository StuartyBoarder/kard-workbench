package io.github.stuartyboarder.kardworkbench.emv.api

import com.github.devnied.emvnfccard.model.EmvCard
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.beans.Introspector
import java.time.ZoneOffset
import java.util.Date
import java.util.IdentityHashMap

object EmvCardSerializer : KSerializer<EmvCard> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("EmvCard")

    override fun serialize(
        encoder: Encoder,
        value: EmvCard,
    ) {
        val jsonEncoder =
            encoder as? JsonEncoder
                ?: error("EmvCardSerializer only supports JSON encoding")
        jsonEncoder.encodeJsonElement(value.toReflectiveJson() ?: JsonObject(emptyMap()))
    }

    override fun deserialize(decoder: Decoder): EmvCard =
        throw UnsupportedOperationException("Deserializing EmvCard is not supported")
}

internal fun Any?.toReflectiveJson(seen: IdentityHashMap<Any, Boolean> = IdentityHashMap()): JsonElement? =
    when (this) {
        null -> {
            null
        }
        is String -> {
            takeIf { it.isNotBlank() }?.let(::JsonPrimitive)
        }
        is Int -> {
            takeIf { it != -1 }?.let(::JsonPrimitive)
        }
        is Long -> {
            takeIf { it != -1L }?.let(::JsonPrimitive)
        }
        is Short -> {
            takeIf { it != (-1).toShort() }?.let(::JsonPrimitive)
        }
        is Byte -> {
            takeIf { it != (-1).toByte() }?.let(::JsonPrimitive)
        }
        is Double -> {
            takeIf { it != -1.0 }?.let(::JsonPrimitive)
        }
        is Float -> {
            takeIf { it != -1f }?.let(::JsonPrimitive)
        }
        is Number -> {
            JsonPrimitive(this)
        }
        is Boolean -> {
            JsonPrimitive(this)
        }
        is Char -> {
            JsonPrimitive(this.toString())
        }
        is Enum<*> -> {
            JsonPrimitive(this.name)
        }
        is ByteArray -> {
            takeIf { it.isNotEmpty() }?.let { JsonPrimitive(it.joinToString("") { b -> "%02X".format(b) }) }
        }
        is Date -> {
            JsonPrimitive(toInstant().atZone(ZoneOffset.UTC).toLocalDate().toString())
        }
        is Iterable<*> -> {
            if (!seen.markSeen(this)) return null
            mapNotNull { it.toReflectiveJson(seen) }.takeIf { it.isNotEmpty() }?.let(::JsonArray)
        }
        is Array<*> -> {
            if (!seen.markSeen(this)) return null
            mapNotNull { it.toReflectiveJson(seen) }.takeIf { it.isNotEmpty() }?.let(::JsonArray)
        }
        is Map<*, *> -> {
            if (!seen.markSeen(this)) return null
            entries
                .mapNotNull { (k, v) -> v.toReflectiveJson(seen)?.let { k.toString() to it } }
                .takeIf { it.isNotEmpty() }
                ?.let { JsonObject(it.toMap()) }
        }
        else -> {
            if (this is Class<*> || this is java.lang.reflect.Method) return JsonPrimitive(this.toString())
            if (!seen.markSeen(this)) return null
            val props =
                runCatching {
                    Introspector.getBeanInfo(this.javaClass, Any::class.java).propertyDescriptors
                }.getOrNull() ?: return null
            props
                .filter { it.readMethod != null && it.readMethod.parameterCount == 0 && it.name != "class" }
                .mapNotNull { prop ->
                    val propValue = runCatching { prop.readMethod.invoke(this) }.getOrNull()
                    propValue.toReflectiveJson(seen)?.let { prop.name to it }
                }.takeIf { it.isNotEmpty() }
                ?.let { JsonObject(it.toMap()) }
        }
    }

private fun IdentityHashMap<Any, Boolean>.markSeen(value: Any): Boolean {
    if (containsKey(value)) return false
    put(value, true)
    return true
}
