package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import kotlinx.io.bytestring.toHexString
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object ByteStringHexSerializer : KSerializer<ByteString> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("ByteStringHex", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: ByteString,
    ) = encoder.encodeString(value.toHexString(HexFormat.UpperCase))

    override fun deserialize(decoder: Decoder): ByteString = decoder.decodeString().hexToByteString()
}
