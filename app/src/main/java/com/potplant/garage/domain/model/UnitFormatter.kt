package com.potplant.garage.domain.model

import java.util.Locale

private const val KM_PER_MILE = 1.609344
private const val LITRES_PER_US_GALLON = 3.785411784
private const val BAR_PER_PSI = 0.0689475729
private const val US_MPG_FACTOR = 235.214583
private const val UK_MPG_FACTOR = 282.480936

class UnitFormatter(val settings: UnitSettings) {
    private val system = settings.system
    private val miles = system != UnitSystem.METRIC
    private val gallons = system == UnitSystem.US
    private val bar = system == UnitSystem.METRIC
    private val currency = currencyOptions.firstOrNull { it.code == settings.currencyCode } ?: currencyOptions.first()

    val currencySymbol: String = currency.symbol
    val distanceUnit: String = if (miles) "mi" else "km"
    val volumeUnit: String = if (gallons) "gal" else "L"
    val pressureUnit: String = if (bar) "bar" else "psi"
    val economyUnit: String = if (system == UnitSystem.METRIC) "L/100km" else "mpg"
    val lowerEconomyIsBetter: Boolean = system == UnitSystem.METRIC
    val defaultServiceInterval: Int = if (miles) 10_000 else 15_000

    fun distanceValue(km: Double) = if (miles) km / KM_PER_MILE else km
    fun volumeValue(litres: Double) = if (gallons) litres / LITRES_PER_US_GALLON else litres
    fun pressureValue(psi: Double) = if (bar) psi * BAR_PER_PSI else psi
    fun costPerDistanceValue(costPerKm: Double) = if (miles) costPerKm * KM_PER_MILE else costPerKm

    fun economyValue(litresPer100Km: Double): Double {
        if (litresPer100Km <= 0.0) return 0.0
        return when (system) {
            UnitSystem.METRIC -> litresPer100Km
            UnitSystem.US -> US_MPG_FACTOR / litresPer100Km
            UnitSystem.UK -> UK_MPG_FACTOR / litresPer100Km
        }
    }

    fun distanceFromInput(shown: Double) = if (miles) shown * KM_PER_MILE else shown
    fun volumeFromInput(shown: Double) = if (gallons) shown * LITRES_PER_US_GALLON else shown
    fun pressureFromInput(shown: Double) = if (bar) shown / BAR_PER_PSI else shown

    fun distance(km: Double): String = "%,.0f %s".format(distanceValue(km), distanceUnit)
    fun money(amount: Double, decimals: Int = 0): String = currency.symbol + "%,.${decimals}f".format(amount)
    fun volume(litres: Double): String = plain(volumeValue(litres), 1) + " " + volumeUnit
    fun pressure(psi: Double): String = plain(pressureValue(psi), 1) + " " + pressureUnit
    fun economy(litresPer100Km: Double): String = "%.1f %s".format(economyValue(litresPer100Km), economyUnit)

    fun pricePerVolume(pricePerLitre: Double): String {
        val perUnit = if (gallons) pricePerLitre * LITRES_PER_US_GALLON else pricePerLitre
        return money(perUnit, 2) + "/" + volumeUnit
    }

    fun editable(shown: Double, decimals: Int): String = plain(shown, decimals)

    private fun plain(value: Double, decimals: Int): String {
        val text = String.format(Locale.US, "%.${decimals}f", value)
        return if (text.contains('.')) text.trimEnd('0').trimEnd('.') else text
    }
}
