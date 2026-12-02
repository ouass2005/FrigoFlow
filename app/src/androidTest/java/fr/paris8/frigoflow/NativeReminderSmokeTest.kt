package fr.paris8.frigoflow

import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.notifications.*
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class NativeReminderSmokeTest {
    @Test fun workerPostsNativeReminderWithIsolatedStockWhileUiIsInBackground() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val tag = "test-reminder-${UUID.randomUUID()}"
        val notifier = AndroidReminderNotifier(context, tag)
        // Respect the user's notification permission/channel choice; never enable it for a test.
        assumeTrue("Notifications non autorisees : verification native ignoree", notifier.available())
        val item = Food("isolated", "Vérification FrigoFlow", "Test", 1, LocalDate.now().plusDays(1))
        val foods = object : FoodRepository {
            override val foods = flowOf(listOf(item))
            override suspend fun add(food: Food) = error("Read-only test")
            override suspend fun update(food: Food): Boolean = error("Read-only test")
            override suspend fun delete(id: String): Boolean = error("Read-only test")
        }
        val store = object : ReminderStore {
            var sent: Long? = null
            override suspend fun read() = ReminderSettings(true, 2)
            override suspend fun write(settings: ReminderSettings) = error("Isolated settings")
            override suspend fun lastSentDay() = sent
            override suspend fun markSentDay(day: Long) { sent = day }
        }
        val engine = ReminderEngine(store, foods, notifier)
        fun worker() = TestListenableWorkerBuilder<ExpiryReminderWorker>(context).setWorkerFactory(object : WorkerFactory() {
            override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters): ListenableWorker = ExpiryReminderWorker(appContext, workerParameters, engine)
        }).build()
        val manager = context.getSystemService(NotificationManager::class.java)
        try {
            instrumentation.uiAutomation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            assertEquals(ListenableWorker.Result.success(), worker().doWork())
            withTimeout(5_000) { while (manager.activeNotifications.none { it.tag == tag }) delay(50) }
            val notification = manager.activeNotifications.single { it.tag == tag }.notification
            assertEquals(context.getString(R.string.reminder_title), notification.extras.getString(Notification.EXTRA_TITLE))
            assertTrue(notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains(item.name))
            assertEquals(LocalDate.now().toEpochDay(), store.sent)
            assertEquals(ListenableWorker.Result.success(), worker().doWork())
            assertEquals(1, manager.activeNotifications.count { it.tag == tag })
        } finally { notifier.cancel() }
    }
}
