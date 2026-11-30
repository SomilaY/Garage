package com.potplant.garage.domain.model

import com.potplant.garage.data.local.entity.RenewalType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

// How worried should the card look?
enum class RenewalStatus { NOT_SET, OVERDUE, URGENT, SOON, OK }

// One sticky note. `dueDateMillis` is null until the user sets it.
data class RenewalItem(
    val type: RenewalType,
    val dueDateMillis: Long?
) {
    // Whole days from TODAY to the due date. Negative = already overdue.
    // We compare calendar DATES (not hours), so "due tomorrow" is always 1,
    // whatever time of day it is.
    val daysRemaining: Long?
        get() = dueDateMillis?.let {
            val due = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
            ChronoUnit.DAYS.between(LocalDate.now(), due)
        }

    val status: RenewalStatus
        get() {
            val days = daysRemaining ?: return RenewalStatus.NOT_SET
            return when {
                days < 0 -> RenewalStatus.OVERDUE
                days <= 14 -> RenewalStatus.URGENT
                days <= 45 -> RenewalStatus.SOON
                else -> RenewalStatus.OK
            }
        }

    // 0f = relaxed, 1f = shout. Ramps up over the final 60 days.
    // Overdue gives a negative `days`, which pushes the result past 1, so we clamp it.
    val urgency: Float
        get() = daysRemaining?.let { (1f - it / 60f).coerceIn(0f, 1f) } ?: 0f
}