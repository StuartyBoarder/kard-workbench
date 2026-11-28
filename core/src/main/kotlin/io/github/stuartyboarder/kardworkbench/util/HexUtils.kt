package io.github.stuartyboarder.kardworkbench.util

import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.toHexString

internal fun ByteArray.toHex(separator: String = "") =
    toHexString(
        HexFormat {
            upperCase = true
            bytes.byteSeparator = separator
        },
    )

internal fun ByteString.toHex(separator: String = "") =
    toHexString(
        HexFormat {
            upperCase = true
            bytes.byteSeparator = separator
        },
    )

internal fun Byte.toHex(): String = toHexString(HexFormat.UpperCase)

internal fun Int.toPaddedHex(minLength: Int): String =
    toHexString(
        HexFormat {
            upperCase = true
            number.removeLeadingZeros = true
        },
    ).padStart(minLength, '0')

internal fun UByte.toHex(): String = toInt().toPaddedHex(2)
