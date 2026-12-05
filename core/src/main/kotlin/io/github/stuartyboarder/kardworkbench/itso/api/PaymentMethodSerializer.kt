package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Serializes [PaymentMethod] as a readable name.
 *
 * The generated sealed serializer cannot be used because [PaymentMethod.Known]
 * is an enum, and enums do not support object polymorphism. Known codes round
 * trip by name; unknown codes keep their numeric value.
 */
object PaymentMethodSerializer : KSerializer<PaymentMethod> {
    private const val UNKNOWN_PREFIX = "Unknown("
    private const val UNKNOWN_SUFFIX = ")"

    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("PaymentMethod", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: PaymentMethod,
    ) = encoder.encodeString(
        when (value) {
            is PaymentMethod.Known -> value.name
            is PaymentMethod.Unknown -> "$UNKNOWN_PREFIX${value.code}$UNKNOWN_SUFFIX"
        },
    )

    override fun deserialize(decoder: Decoder): PaymentMethod {
        val value = decoder.decodeString()
        return PaymentMethod.Known.entries.firstOrNull { it.name == value }
            ?: value
                .takeIf { it.startsWith(UNKNOWN_PREFIX) && it.endsWith(UNKNOWN_SUFFIX) }
                ?.removePrefix(UNKNOWN_PREFIX)
                ?.removeSuffix(UNKNOWN_SUFFIX)
                ?.toIntOrNull()
                ?.let(PaymentMethod::Unknown)
            ?: throw SerializationException("Unrecognised payment method: $value")
    }
}
