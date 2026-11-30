package com.potplant.garage.domain.model

import com.potplant.garage.data.local.entity.TyrePosition
import kotlin.math.roundToInt

// The two numbers the whole health calculation hangs on.
const val TYRE_NEW_TREAD_MM = 8.0   // a brand-new tyre
const val TYRE_MIN_TREAD_MM = 1.6   // legal minimum in South Africa

// What the SCREEN sees for one wheel.
// (TyrePosition is a plain enum with nothing database-specific in it,
//  so sharing it between layers is a harmless shortcut.)
data class TyreInfo(
    val id: Long,
    val position: TyrePosition,
    val brand: String,
    val treadDepthMm: Double,
    val pressurePsi: Double,
    val fittedDateMillis: Long
) {
    // 0f..1f. coerceIn clamps it so a weird reading (e.g. 9 mm) can't give 110%.
    val health: Float
        get() = ((treadDepthMm - TYRE_MIN_TREAD_MM) / (TYRE_NEW_TREAD_MM - TYRE_MIN_TREAD_MM))
            .coerceIn(0.0, 1.0).toFloat()

    val healthPercent: Int get() = (health * 100).roundToInt()
}