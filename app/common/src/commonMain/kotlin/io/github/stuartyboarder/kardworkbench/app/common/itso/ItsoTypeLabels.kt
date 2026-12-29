package io.github.stuartyboarder.kardworkbench.app.common.itso

import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_area_ticket
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_carnet
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_cta_1
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_cta_2
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_entitlement
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_itso_id
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_journey_ticket
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_loyalty_1
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_loyalty_2
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_multi_journey
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_period_ticket
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_private
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_reserved_journey
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_tolling
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_travel_rights
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_unknown
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.typ_voucher
import org.jetbrains.compose.resources.StringResource

// Short labels derived from ITSO TS 1000-5:2025-03, Table 1 (Definition of TYP codes).
internal fun Int.itsoTypeLabel(): StringResource =
    when (this) {
        0 -> Res.string.typ_private
        2 -> Res.string.typ_travel_rights
        3 -> Res.string.typ_loyalty_1
        4 -> Res.string.typ_cta_1
        5 -> Res.string.typ_cta_2
        14 -> Res.string.typ_entitlement
        16 -> Res.string.typ_itso_id
        17 -> Res.string.typ_loyalty_2
        22 -> Res.string.typ_area_ticket
        23 -> Res.string.typ_journey_ticket
        24 -> Res.string.typ_reserved_journey
        25 -> Res.string.typ_voucher
        26 -> Res.string.typ_tolling
        27 -> Res.string.typ_period_ticket
        28 -> Res.string.typ_carnet
        29 -> Res.string.typ_multi_journey
        else -> Res.string.typ_unknown
    }
