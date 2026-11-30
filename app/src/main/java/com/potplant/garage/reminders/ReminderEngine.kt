package com.potplant.garage.reminders

import com.potplant.garage.data.local.entity.RenewalType
import com.potplant.garage.data.units.UnitSettingsStore
import com.potplant.garage.data.repository.CarRepository
import com.potplant.garage.data.repository.FuelRepository
import com.potplant.garage.data.repository.RenewalRepository
import com.potplant.garage.data.repository.ServiceRepository
import com.potplant.garage.domain.model.Car
import com.potplant.garage.domain.model.FuelEntry
import com.potplant.garage.domain.model.RenewalItem
import com.potplant.garage.domain.model.RenewalStatus
import com.potplant.garage.domain.model.ServiceItem
import com.potplant.garage.domain.model.UnitFormatter
import com.potplant.garage.domain.model.calculateNextService
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import javax.inject.Inject

// One notification we've decided to send. `id` is stable per topic, so a newer
// reminder about the same thing REPLACES the old one instead of stacking up.
data class Reminder(val id: Int, val title: String, val text: String)

class ReminderEngine @Inject constructor(
    private val carRepository: CarRepository,
    private val fuelRepository: FuelRepository,
    private val serviceRepository: ServiceRepository,
    private val renewalRepository: RenewalRepository,
    private val store: ReminderStore,
    private val unitStore: UnitSettingsStore
) {
    // Days-before-deadline at which we speak up.
    private val thresholds = listOf(30, 14, 7, 3, 0)

    // Looks at everything once, and returns the reminders that are due RIGHT NOW.
    suspend fun check(): List<Reminder> {
        // `.first()` = "take the current value of the live feed, once".
        val car = carRepository.observeCar().first() ?: return emptyList()
        val fuel = fuelRepository.observeEntries(car.id).first()
        val services = serviceRepository.observeItems(car.id).first()
        val renewals = renewalRepository.observeItems(car.id).first()
        val units = UnitFormatter(unitStore.settings.first())

        val reminders = mutableListOf<Reminder>()
        reminders += renewalReminders(renewals)
        serviceReminder(car, services, units)?.let { reminders += it }
        mileageReminder(car, fuel, services)?.let { reminders += it }
        return reminders
    }

    // ---------- Renewals ----------
    private suspend fun renewalReminders(items: List<RenewalItem>): List<Reminder> =
        items.mapNotNull { item ->
            val dueMillis = item.dueDateMillis ?: return@mapNotNull null   // no date set -> nothing to remind
            val days = item.daysRemaining ?: return@mapNotNull null

            // Which rung of the ladder are we on?
            // 20 days left -> crossed the "30" line -> stage 1.  5 days -> crossed 30, 14, 7 -> stage 3.
            // Overdue -> one rung above the top.
            val stage = if (days < 0) thresholds.size + 1 else thresholds.count { days <= it }

            // The key includes the due date: renew the licence (new date) and it starts fresh.
            val key = "renewal_${item.type.name}_$dueMillis"
            if (stage == 0 || stage <= store.getStage(key)) return@mapNotNull null  // too early, or already warned

            store.setStage(key, stage)
            val text = when {
                days > 1 -> "Due in $days days."
                days == 1L -> "Due tomorrow."
                days == 0L -> "Due today."
                else -> "Overdue by ${-days} days."
            }
            Reminder(id = 100 + item.type.ordinal, title = item.type.reminderTitle(), text = "$text Tap to open Garage.")
        }

    // ---------- Service ----------
    private suspend fun serviceReminder(
        car: Car,
        services: List<ServiceItem>,
        units: UnitFormatter
    ): Reminder? {
        val next = calculateNextService(car, services)
        val stage = when (next.status) {
            RenewalStatus.OVERDUE -> 3
            RenewalStatus.URGENT -> 2
            RenewalStatus.SOON -> 1
            else -> 0
        }
        // New service logged -> new base date -> fresh key -> reminders start over.
        val key = "service_${next.baseDateMillis}"
        if (stage == 0 || stage <= store.getStage(key)) return null
        store.setStage(key, stage)

        return if (stage == 3) {
            Reminder(110, "Service overdue", "Your car is past its service interval. Time to book a service.")
        } else {
            Reminder(
                110, "Service coming up",
                "About ${next.daysRemaining} days or ${units.distance(next.kmRemaining.toDouble())} left, whichever comes first."
            )
        }
    }

    // ---------- Mileage ----------
    private suspend fun mileageReminder(car: Car, fuel: List<FuelEntry>, services: List<ServiceItem>): Reminder? {
        // The most recent date on which the user logged anything (or the purchase date if never).
        val latestLog = maxOf(
            fuel.maxOfOrNull { it.dateMillis } ?: 0L,
            services.maxOfOrNull { it.dateMillis } ?: 0L
        ).takeIf { it > 0L } ?: car.purchaseDateMillis

        val now = System.currentTimeMillis()
        val daysSinceLog = TimeUnit.MILLISECONDS.toDays(now - latestLog)
        val daysSinceReminder = TimeUnit.MILLISECONDS.toDays(now - store.lastMileageReminder())

        // Quiet for 14+ days, and we haven't nagged in the last 14 days either.
        if (daysSinceLog < 14 || daysSinceReminder < 14) return null

        store.setLastMileageReminder(now)
        return Reminder(
            200, "Time for a mileage check",
            "It's been $daysSinceLog days since your last log. Update your odometer to keep your fuel estimate accurate."
        )
    }
}

private fun RenewalType.reminderTitle() = when (this) {
    RenewalType.INSURANCE -> "Insurance renewal"
    RenewalType.LICENSE -> "Vehicle licence renewal"
    RenewalType.ROADWORTHY -> "Roadworthy certificate"
    RenewalType.WARRANTY -> "Warranty expiry"
}