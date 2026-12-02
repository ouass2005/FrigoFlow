package fr.paris8.frigoflow.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import fr.paris8.frigoflow.FrigoFlowApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException

class ExpiryReminderWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {
    private var injectedEngine: ReminderEngine? = null

    internal constructor(
        context: Context,
        parameters: WorkerParameters,
        engine: ReminderEngine,
    ) : this(context, parameters) {
        injectedEngine = engine
    }

    override suspend fun doWork(): Result =
        try {
            val engine =
                injectedEngine ?: (applicationContext as FrigoFlowApplication).reminderEngine
            engine.check()
            Result.success()
        } catch (_: TimeoutCancellationException) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
}
