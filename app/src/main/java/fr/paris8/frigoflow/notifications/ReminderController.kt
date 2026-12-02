package fr.paris8.frigoflow.notifications

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface ReminderController {
    suspend fun read(): ReminderSettings

    suspend fun update(settings: ReminderSettings)

    fun available(): Boolean

    suspend fun sendTest(): Boolean
}

class DefaultReminderController(
    private val store: ReminderStore,
    private val engine: ReminderEngine,
    private val scheduler: ReminderScheduler,
    private val notifier: ReminderNotifier,
) : ReminderController {
    override suspend fun read() = store.read()

    override suspend fun update(settings: ReminderSettings) {
        engine.configure(settings)
        scheduler.reconcile(settings.enabled)
        if (!settings.enabled) notifier.cancel()
    }

    override fun available() = notifier.available()

    override suspend fun sendTest(): Boolean =
        withContext(Dispatchers.IO) {
            if (!store.read().enabled) false else notifier.postTest()
        }
}
