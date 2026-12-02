package fr.paris8.frigoflow.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class FoodPriority {
    OVERDUE,
    URGENT,
    SOON,
    LATER,
}

fun daysUntilExpiry(expiry: LocalDate, today: LocalDate): Long =
    ChronoUnit.DAYS.between(today, expiry)

fun foodPriority(expiry: LocalDate, today: LocalDate): FoodPriority =
    when (daysUntilExpiry(expiry, today)) {
        in Long.MIN_VALUE..-1L -> FoodPriority.OVERDUE
        in 0L..2L -> FoodPriority.URGENT
        in 3L..5L -> FoodPriority.SOON
        else -> FoodPriority.LATER
    }
