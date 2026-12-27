@file:UseSerializers(ByteStringHexSerializer::class)

package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

// ITSO TS 1000-2:2025-03, clause 7.5: a Value Group Extension, decoded where possible.
@Serializable
sealed interface ValueGroupExtension {
    // payload is the bytes from the last value record to the end of VGLength, padding included.
    @Serializable
    data class Unparsed(
        val payload: ByteString,
        val reason: ValueGroupExtensionParseFailureReason,
    ) : ValueGroupExtension
}

enum class ValueGroupExtensionParseFailureReason {
    UnsupportedReference,
    MalformedData,
}

// ITSO TS 1000-5:2025-03, clause 4.1: the decoded data sets. Amounts, rules and transaction
// types are kept as encoded; their meaning depends on the capping rule that CapStrategyCode selects
// together with the IIN and OID.
@Serializable
sealed interface ParsedValueGroupExtension : ValueGroupExtension {
    val reference: Int
    val capStrategyCode: Int
    val accumulators: List<CapAccumulator>

    // VGXRef 1, Table AD1. The one location belongs to the first accumulator set.
    @Serializable
    data class ComplexCappingReduced(
        override val capStrategyCode: Int,
        override val accumulators: List<CapAccumulator>,
        val location: Loc1?,
    ) : ParsedValueGroupExtension {
        override val reference: Int get() = 1
    }

    // VGXRef 2, Table AD2. Every accumulator set carries its own fare, location and time.
    @Serializable
    data class ComplexCappingFull(
        override val capStrategyCode: Int,
        override val accumulators: List<CapAccumulator>,
    ) : ParsedValueGroupExtension {
        override val reference: Int get() = 2
    }
}

// lastFarePaid, location and dateTimeStamp are only encoded by VGXRef 2.
@Serializable
data class CapAccumulator(
    val rule: Int,
    val lastFarePaid: Int? = null,
    val lastFarePaidTransactionType: Int,
    val uncapped: Int,
    val dayCap: Int,
    val multidayCap: Int,
    val dayCount: Int,
    val location: Loc1? = null,
    val dateTimeStamp: ItsoDateTime? = null,
)
