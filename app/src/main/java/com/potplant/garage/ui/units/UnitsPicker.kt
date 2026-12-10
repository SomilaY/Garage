package com.potplant.garage.ui.units

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.potplant.garage.domain.model.UnitSettings
import com.potplant.garage.domain.model.UnitSystem
import com.potplant.garage.domain.model.currencyOptions
import com.potplant.garage.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnitsPicker(
    settings: UnitSettings,
    onSystemChange: (UnitSystem) -> Unit,
    onCurrencyChange: (String) -> Unit
) {
    Column {
        Text("Measurements", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UnitSystem.entries.forEach { option ->
                FilterChip(
                    selected = settings.system == option,
                    onClick = { onSystemChange(option) },
                    label = { Text(option.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        selectedLabelColor = MaterialTheme.colorScheme.secondary,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = settings.system == option,
                        borderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    )
                )
            }
        }
        Text(settings.system.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

        Spacer(Modifier.height(16.dp))
        Text("Currency", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            currencyOptions.forEach { option ->
                FilterChip(
                    selected = settings.currencyCode == option.code,
                    onClick = { onCurrencyChange(option.code) },
                    label = { Text("${option.symbol}  ${option.code}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        selectedLabelColor = MaterialTheme.colorScheme.secondary,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = settings.currencyCode == option.code,
                        borderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    )
                )
            }
        }
    }
}
