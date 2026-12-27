package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.serialization.Serializable

// ITSO TS 1000-2:2025-03, clause 7.5 and TS 1000-5:2025-03, clause 4.1: a decoded Value Group
// Extension. Amounts, rules and transaction types are kept as encoded; their meaning depends on
// the capping rule that CapStrategyCode selects together with the IIN and OID.
@Serializable
sealed interface ValueGroupExtension {
    val reference: Int
    val capStrategyCode: Int
    val accumulators: List<CapAccumulator>

    // VGXRef 1, Table AD1. The one location belongs to the first accumulator set.
    @Serializable
    data class ComplexCappingReduced(
        override val capStrategyCode: Int,
        override val accumulators: List<CapAccumulator>,
        val location: Loc1?,
    ) : ValueGroupExtension {
        override val reference: Int get() = 1
    }

    // VGXRef 2, Table AD2. Every accumulator set carries its own fare, location and time.
    @Serializable
    data class ComplexCappingFull(
        override val capStrategyCode: Int,
        override val accumulators: List<CapAccumulator>,
    ) : ValueGroupExtension {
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
