package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.io.bytestring.ByteString

data class IpeTyp23(
    override val entryIndex: Int,
    override val entry: ItsoDirectoryEntry.Ipe,
    val partySizeAdult: Int,
    val partySizeChild: Int,
    val partySizeConcession: Int,
    val routeCode: ByteString?,
    val origin1: Loc1?,
    val destination1: Loc1?,
    val iin: String?
) : IpeData
