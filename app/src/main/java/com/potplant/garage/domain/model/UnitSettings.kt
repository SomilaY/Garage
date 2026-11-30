package com.potplant.garage.domain.model

import java.util.Currency
import java.util.Locale

// The three presets. `description` is shown under the chips so people know what they're picking.
enum class UnitSystem(val label: String, val description: String) {
    METRIC("Metric", "km · litres · L/100km · bar"),
    UK("UK", "miles · litres · mpg (imperial) · psi"),
    US("US", "miles · US gallons · mpg (US) · psi")
}

data class CurrencyOption(val code: String, val symbol: String, val name: String)

val currencyOptions = listOf(
    CurrencyOption("ZAR", "R", "South African rand"),
    CurrencyOption("USD", "\$", "US dollar"),
    CurrencyOption("EUR", "€", "Euro"),
    CurrencyOption("GBP", "£", "British pound"),
    CurrencyOption("AUD", "A\$", "Australian dollar"),
    CurrencyOption("CAD", "C\$", "Canadian dollar"),
    CurrencyOption("NZD", "NZ\$", "New Zealand dollar"),
    CurrencyOption("NGN", "₦", "Nigerian naira"),
    CurrencyOption("KES", "KSh", "Kenyan shilling"),
    CurrencyOption("BWP", "P", "Botswana pula"),
    CurrencyOption("NAD", "N\$", "Namibian dollar"),
    CurrencyOption("INR", "₹", "Indian rupee")
)

data class UnitSettings(
    val system: UnitSystem = UnitSystem.METRIC,
    val currencyCode: String = "ZAR"
) {
    companion object {
        fun defaultsForPhone(): UnitSettings {
            val system = when (Locale.getDefault().country) {
                "US" -> UnitSystem.US
                "GB" -> UnitSystem.UK
                else -> UnitSystem.METRIC
            }
            val phoneCurrency = runCatching { Currency.getInstance(Locale.getDefault()).currencyCode }.getOrNull()
            val code = phoneCurrency?.takeIf { c -> currencyOptions.any { it.code == c } } ?: "USD"
            return UnitSettings(system, code)
        }
    }
}
