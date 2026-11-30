package com.potplant.garage.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Privacy policy") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                PolicySection("Garage", "Effective date: 30 November 2026. Garage is an offline vehicle-record app published by the Garage app developer (\"we\", \"us\").")
                PolicySection("Information you enter", "Garage stores vehicle details (which may include VIN and registration), purchase details, odometer readings, fuel fill-ups, service records, tyre information, renewal dates, and your unit and currency preferences. These details are stored on your device to provide the app's features and are not sent to us by the app.")
                PolicySection("Notifications and widget", "If you enable reminders and allow notifications, Garage checks the vehicle and maintenance information stored on your device to schedule local reminders. The home-screen widget displays vehicle information from the same on-device records. No location, contacts, photos, microphone, or camera access is requested.")
                PolicySection("Sharing and service providers", "Garage does not include an account system, advertising SDK, analytics SDK, or network access permission in this version. We do not receive or share the information you enter. Android may back up app data according to your device settings and Android backup configuration; that processing is controlled by Android and your device backup settings.")
                PolicySection("Retention and deletion", "Your records remain on your device until you delete the vehicle in Garage or uninstall the app. Deleting the vehicle removes its associated records from the app database. Android-managed backups may persist according to your backup settings.")
                PolicySection("Children", "Garage is a general vehicle record-keeping app and is not designed specifically for children. We do not knowingly collect personal information from children.")
                PolicySection("Changes and contact", "We may update this policy when the app's data practices change. For questions or privacy requests, contact the developer using the contact details on the Garage Google Play listing.")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun PolicySection(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.titleSmall)
    Spacer(Modifier.height(4.dp))
    Text(body, style = MaterialTheme.typography.bodySmall)
    Spacer(Modifier.height(14.dp))
}
