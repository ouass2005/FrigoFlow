package fr.paris8.frigoflow

import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.notifications.*
import java.time.LocalDate
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Test

class ReminderEngineTest {
    private val today = LocalDate.of(2026, 11, 22)
    private class Store : ReminderStore {
        var settings = ReminderSettings(true, 2)
        var day: Long? = null
        override suspend fun read() = settings
        override suspend fun write(settings: ReminderSettings) { this.settings = settings }
        override suspend fun lastSentDay(): Long? {
            val snapshot = day
            yield()
            return snapshot
        }
        override suspend fun markSentDay(day: Long) { this.day = day }
    }
    private class Foods(items: List<Food>) : FoodRepository {
        override val foods = MutableStateFlow(items)
        override suspend fun add(food: Food) { foods.value += food }
        override suspend fun update(food: Food) = false
        override suspend fun delete(id: String) = false
    }
    private class Notifier : ReminderNotifier {
        var allowed = true
        var succeeds = true
        var count = 0
        override fun available() = allowed
        override fun post(foods: List<Food>): Boolean { if (succeeds) count++; return succeeds }
        override fun postTest() = true
        override fun cancel() {}
    }
    private fun food(days: Long) = Food("id-$days", "Produit $days", "Frais", 1, today.plusDays(days))

    @Test fun onlyUpcomingDatesInsideWindowAreSelectedInOrder() {
        assertEquals(listOf(food(0), food(2)), reminderFoods(listOf(food(3), food(2), food(-1), food(0)), today, 2))
        assertEquals(listOf(food(7)), reminderFoods(listOf(food(7), food(8)), today, 7))
    }

    @Test fun sendsAtMostOncePerDayAndCanSendNextDay() = runBlocking {
        val store = Store()
        val notifier = Notifier()
        val engine = ReminderEngine(store, Foods(listOf(food(2))), notifier)
        assertTrue(engine.check(today))
        assertFalse(engine.check(today))
        assertTrue(engine.check(today.plusDays(1)))
        assertEquals(2, notifier.count)
    }

    @Test fun disabledOrDeniedNeverSendsOrMarksDay() = runBlocking {
        val store = Store().apply { settings = ReminderSettings(false) }
        val notifier = Notifier()
        val engine = ReminderEngine(store, Foods(listOf(food(1))), notifier)
        assertFalse(engine.check(today))
        engine.configure(ReminderSettings(true))
        notifier.allowed = false
        assertFalse(engine.check(today))
        assertNull(store.day)
        assertEquals(0, notifier.count)
    }

    @Test fun failedPostCanBeRetriedWithoutLosingDailyReminder() = runBlocking {
        val store = Store()
        val notifier = Notifier().apply { succeeds = false }
        val engine = ReminderEngine(store, Foods(listOf(food(1))), notifier)
        assertFalse(engine.check(today))
        assertNull(store.day)
        notifier.succeeds = true
        assertTrue(engine.check(today))
    }

    @Test fun emptyInventoryDoesNotConsumeDayAndChangesAreReadAgain() = runBlocking {
        val store = Store()
        val foods = Foods(emptyList())
        val notifier = Notifier()
        val engine = ReminderEngine(store, foods, notifier)
        assertFalse(engine.check(today))
        assertNull(store.day)
        foods.foods.value = listOf(food(1))
        assertTrue(engine.check(today))
    }

    @Test fun concurrentChecksDoNotDuplicateNotification() = runBlocking {
        val notifier = Notifier()
        val engine = ReminderEngine(Store(), Foods(listOf(food(1))), notifier)
        val results = List(8) { async { engine.check(today) } }.awaitAll()
        assertEquals(1, results.count { it })
        assertEquals(1, notifier.count)
    }
}
