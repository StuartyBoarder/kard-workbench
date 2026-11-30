package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.util.toPaddedHex
import kotlinx.io.bytestring.ByteString

internal class BitReader(
    private val bytes: ByteString,
) {
    private var bitPosition = 0

    fun seek(byteOffset: Int) {
        bitPosition = byteOffset * 8
        require(bitPosition <= bytes.size * 8)
    }

    fun readBytes(count: Int): ByteString {
        require(bitPosition % 8 == 0)
        val start = bitPosition / 8
        val end = start + count
        require(end <= bytes.size)
        bitPosition = end * 8
        return bytes.substring(start, end)
    }

    fun readBits(count: Int): Int {
        require(count in 1..32)
        require(bitPosition + count <= bytes.size * 8)

        var value = 0
        repeat(count) {
            val byte = bytes[bitPosition / 8].toInt() and 0xFF
            val bit = (byte shr (7 - bitPosition % 8)) and 1
            value = (value shl 1) or bit
            bitPosition++
        }
        return value
    }

    fun readHexByte(): String = readBits(8).toPaddedHex(2)

    fun readBcdDigit(): String {
        val digit = readBits(4)
        require(digit in 0..9)
        return digit.toString()
    }

    fun readBcdDigits(count: Int): String = (1..count).joinToString("") { readBcdDigit() }

    fun readBcdString(): String =
        buildString {
            repeat(20) {
                val digit = readBits(4)
                if (digit == 0xF) return@buildString
                require(digit in 0..9)
                append(digit)
            }
        }

    fun hasRemaining(): Boolean = bitPosition < bytes.size * 8

    fun currentByteOffset(): Int {
        require(bitPosition % 8 == 0)
        return bitPosition / 8
    }

    fun remainingBytes(): Int {
        require(bitPosition % 8 == 0)
        return bytes.size - bitPosition / 8
    }
}
