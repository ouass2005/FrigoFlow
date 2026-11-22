package fr.paris8.frigoflow

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.notifications.*
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

class ReminderWorkerTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private class Store : ReminderStore {
        var day: Long? = null
        override suspend fun read() = ReminderSettings(true)
        override suspend fun write(settings: ReminderSettings) {}
        override suspend fun lastSentDay() = day
        override suspend fun markSentDay(day: Long) { this.day = day }
    }
    private class Notifier : ReminderNotifier {
        var count = 0
        override fun available() = true
        override fun post(foods: List<Food>): Boolean { count++; return true }
        override fun postTest() = true
        override fun cancel() {}
    }
    private fun foods(items: Flow<List<Food>>) = object : FoodRepository {
        override val foods = items
        override suspend fun add(food: Food) {}
        override suspend fun update(food: Food) = false
        override suspend fun delete(id: String) = false
    }
    private fun worker(engine: ReminderEngine): ExpiryReminderWorker =
        TestListenableWorkerBuilder<ExpiryReminderWorker>(context).setWorkerFactory(object : WorkerFactory() {
            override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters): ListenableWorker =
                ExpiryReminderWorker(appContext, workerParameters, engine)
        }).build()

    @Test fun workerSendsOnceUsingInjectedInventory() = runBlocking {
        val notifier = Notifier()
        val item = Food("test", "Produit test", "Frais", 1, LocalDate.now().plusDays(1))
        val engine = ReminderEngine(Store(), foods(flowOf(listOf(item))), notifier)
        assertEquals(ListenableWorker.Result.success(), worker(engine).doWork())
        assertEquals(ListenableWorker.Result.success(), worker(engine).doWork())
        assertEquals(1, notifier.count)
    }

    @Test fun databaseFailureIsRetried() = runBlocking {
        val engine = ReminderEngine(Store(), foods(flow { error("Database unavailable") }), Notifier())
        assertEquals(ListenableWorker.Result.retry(), worker(engine).doWork())
    }

    @Test fun databaseTimeoutIsRetried() = runBlocking {
        val delayed = flow<List<Food>> {
            withTimeout(1) { delay(100) }
            emit(emptyList())
        }
        val engine = ReminderEngine(Store(), foods(delayed), Notifier())
        assertEquals(ListenableWorker.Result.retry(), worker(engine).doWork())
    }

    @Test fun testNotificationDoesNotConsumeDailyReminder() = runBlocking {
        val store = Store()
        val notifier = Notifier()
        val item = Food("test", "Produit test", "Frais", 1, LocalDate.now().plusDays(1))
        val engine = ReminderEngine(store, foods(flowOf(listOf(item))), notifier)
        val controller = DefaultReminderController(store, engine, ReminderScheduler(context), notifier)
        assertTrue(controller.sendTest())
        assertNull(store.day)
        assertTrue(engine.check())
        assertEquals(1, notifier.count)
    }

    @Test fun preferencesAndDailyDedupSurviveRecreation() = runBlocking {
        val name = "reminder-test-${UUID.randomUUID()}"
        try {
            val first = PreferencesReminderStore(context, name)
            assertEquals(ReminderSettings(), first.read())
            first.write(ReminderSettings(true, 5))
            first.markSentDay(LocalDate.now().toEpochDay())
            val reopened = PreferencesReminderStore(context, name)
            assertEquals(ReminderSettings(true, 5), reopened.read())
            assertEquals(LocalDate.now().toEpochDay(), reopened.lastSentDay())
            reopened.write(ReminderSettings(false, 3))
            assertEquals(LocalDate.now().toEpochDay(), reopened.lastSentDay())
        } finally { context.deleteSharedPreferences(name) }
    }
}
