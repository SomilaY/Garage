package com.potplant.garage.ui.units

import androidx.compose.runtime.staticCompositionLocalOf
import com.potplant.garage.domain.model.UnitFormatter
import com.potplant.garage.domain.model.UnitSettings

val LocalUnits = staticCompositionLocalOf { UnitFormatter(UnitSettings()) }
