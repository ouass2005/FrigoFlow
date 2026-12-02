package fr.paris8.frigoflow.notifications

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

class ReminderScheduler(context: Context) {
    private val work by lazy { WorkManager.getInstance(context.applicationContext) }

    fun reconcile(enabled: Boolean) {
        if (enabled) {
            work.enqueueUniquePeriodicWork(
                PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<ExpiryReminderWorker>(12, TimeUnit.HOURS).build(),
            )
            checkSoon()
        } else {
            work.cancelUniqueWork(PERIODIC)
            work.cancelUniqueWork(CHECK)
        }
    }

    fun checkSoon() {
        work.enqueueUniqueWork(
            CHECK,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<ExpiryReminderWorker>().build(),
        )
    }

    companion object {
        const val PERIODIC = "expiry-reminders-periodic"
        const val CHECK = "expiry-reminders-check"
    }
}
