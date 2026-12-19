package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.serialization.Serializable

// ITSO TS 1000-5:2025-03, clause 2.6, Tables 20, 20a, 21 and 21a: the typed contents of the
// TYP 14 Entitlement IPE. IFR 1 is deprecated but still accepted; IFR 2 adds
// EntitlementStartDate. Optional elements are null when their IPEBitMap bit is absent. IDFlags
// share the TYP 16 definition (clause 2.7.1.2/2.7.2.2).
@Serializable
data class IpeTyp14(
    override val entryIndex: Int,
    override val entry: DirectoryEntry.Ipe,
    val ipeHeader: IpeHeader,
    val removeDate: Int,
    val cpicc: Int,
    val idFlags: IpeTyp16IdFlags,
    val roundingFlagsEnable: Boolean,
    val passbackTimeMinutes: Int,
    val holderId: Long,
    val roundingFlag: Boolean,
    val roundingValueFlag: Boolean,
    val entitlementStartDate: ItsoDate?,
    val entitlementExpiryDate: ItsoDate,
    val deposit: PaymentAmount,
    val entitlementCode: Int,
    val concessionaryClass: Int,
    val secondaryHolderId: Long?,
    val halfDayOfWeek: Int?,
    val validAtOrFrom: Loc1?,
    val validTo: Loc1?,
    val iin: String?,
) : IpeData
