package io.github.stuartyboarder.kardworkbench.api.types

sealed class StatusWord(
    open val sw: Int,
    open val isSuccess: Boolean = false,
) {
    data object Success : StatusWord(0x9000, isSuccess = true)

    data object DesfireOk : StatusWord(0x9100, isSuccess = true)

    data object DesfireAdditionalFrame : StatusWord(0x91AF, isSuccess = true)

    data object EndOfFile : StatusWord(0x6282)

    data object SecurityStatusNotSatisfied : StatusWord(0x6982)

    data object FileNotFound : StatusWord(0x6A82)

    data object RecordNotFound : StatusWord(0x6A83)

    data object WrongParametersP1P2 : StatusWord(0x6B00)

    data class Unknown(
        override val sw: Int,
    ) : StatusWord(sw)

    companion object {
        fun fromInt(sw: Int): StatusWord =
            when (val value = sw and 0xFFFF) {
                0x9000 -> {
                    Success
                }
                0x9100 -> {
                    DesfireOk
                }
                0x91AF -> {
                    DesfireAdditionalFrame
                }
                0x6282 -> {
                    EndOfFile
                }
                0x6982 -> {
                    SecurityStatusNotSatisfied
                }
                0x6A82 -> {
                    FileNotFound
                }
                0x6A83 -> {
                    RecordNotFound
                }
                0x6B00 -> {
                    WrongParametersP1P2
                }
                else -> {
                    Unknown(value)
                }
            }
    }
}
