package com.potplant.garage.ui.common

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

// The calendar speaks "midnight UTC"; our database speaks "local time".
// These two translate so the chosen day never shifts by one.
private fun localToPickerMillis(local: Long): Long =
    Instant.ofEpochMilli(local).atZone(ZoneId.systemDefault()).toLocalDate()
        .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun pickerToLocalMillis(picker: Long): Long =
    Instant.ofEpochMilli(picker).atZone(ZoneOffset.UTC).toLocalDate()
        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

// A ready-made "pick a date" pop-up. Hand it a starting date; it hands back the chosen one.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageDatePickerDialog(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = localToPickerMillis(initialMillis))
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                pickerState.selectedDateMillis?.let { onConfirm(pickerToLocalMillis(it)) }
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        DatePicker(state = pickerState)
    }
}