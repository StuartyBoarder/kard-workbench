package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.serialization.Serializable

// ITSO TS 1000-2:2025-03, Table 1: ITSO Shell Environment Dataset Data Elements.
@Serializable
data class ItsoShellEnvironmentDataGroup(
    val shellLength: Int,
    val shellBitMap: Int,
    val shellFormatRevision: Int,
    val isrn: Isrn,
    val fvc: String,
    val ksc: String,
    val kvc: String,
    val expiryDate: ItsoDate,
    val sectorSize: Int,
    val sectorCount: Int,
    val directoryEntryCount: Int,
    val sectorChainTableSize: Int,
    val mcrn: String? = null,
    val seCrc: String,
)

@Serializable
data class Isrn(
    val iin: String,
    val oid: String,
    val issn: String,
    val chd: String,
) {
    val value: String get() = iin + oid + issn + chd
}
