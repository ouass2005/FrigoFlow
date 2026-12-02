package fr.paris8.frigoflow.notifications

import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.daysUntilExpiry
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

data class ReminderSettings(val enabled: Boolean = false, val daysBefore: Int = 2)

interface ReminderStore {
    suspend fun read(): ReminderSettings

    suspend fun write(settings: ReminderSettings)

    suspend fun lastSentDay(): Long?

    suspend fun markSentDay(day: Long)
}

interface ReminderNotifier {
    fun available(): Boolean

    fun post(foods: List<Food>): Boolean

    fun postTest(): Boolean

    fun cancel()
}

fun reminderFoods(foods: List<Food>, today: LocalDate, daysBefore: Int): List<Food> {
    require(daysBefore in 1..7)
    return foods
        .filter {
            it.stockAmount != 0.0 && daysUntilExpiry(it.expiry, today) in 0L..daysBefore.toLong()
        }
        .sortedWith(compareBy<Food> { it.expiry }.thenBy { it.name }.thenBy { it.id })
}

class ReminderEngine(
    private val store: ReminderStore,
    private val foods: FoodRepository,
    private val notifier: ReminderNotifier,
) {
    private val mutex = Mutex()

    suspend fun configure(settings: ReminderSettings) = mutex.withLock {
        require(settings.daysBefore in 1..7)
        store.write(settings)
    }

    suspend fun check(today: LocalDate = LocalDate.now()): Boolean = mutex.withLock {
        val settings = store.read()
        if (!settings.enabled || !notifier.available() || store.lastSentDay() == today.toEpochDay())
            return@withLock false
        val items =
            reminderFoods(withTimeout(10_000) { foods.foods.first() }, today, settings.daysBefore)
        if (items.isEmpty()) return@withLock false
        if (!notifier.post(items)) return@withLock false
        store.markSentDay(today.toEpochDay())
        true
    }
}
