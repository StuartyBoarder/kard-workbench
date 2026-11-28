package io.github.stuartyboarder.kardworkbench.api.types

sealed class StatusWord(
    open val sw: Int,
    open val isSuccess: Boolean = false,
) {
    data object Success : StatusWord(0x9000, isSuccess = true)

    data object DesfireOk : StatusWord(0x9100, isSuccess = true)

    data class DesfireAdditionalFrame(
        override val sw: Int,
    ) : StatusWord(sw, isSuccess = true)

    data object SecurityStatusNotSatisfied : StatusWord(0x6982)

    data object FileNotFound : StatusWord(0x6A82)

    data object RecordNotFound : StatusWord(0x6A83)

    data class Unknown(
        override val sw: Int,
    ) : StatusWord(sw)

    companion object {
        fun fromInt(sw: Int): StatusWord {
            val value = sw and 0xFFFF
            return when (value) {
                0x9000 -> {
                    Success
                }
                0x9100 -> {
                    DesfireOk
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
                else -> {
                    if (value and 0xFF00 == 0x9100) {
                        DesfireAdditionalFrame(value)
                    } else {
                        Unknown(value)
                    }
                }
            }
        }
    }
}
