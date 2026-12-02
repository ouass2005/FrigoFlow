package fr.paris8.frigoflow.notifications

import android.content.Context
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PreferencesReminderStore(context: Context, name: String = "reminders") : ReminderStore {
    private val preferences =
        context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)

    override suspend fun read(): ReminderSettings =
        withContext(Dispatchers.IO) {
            ReminderSettings(
                preferences.getBoolean("enabled", false),
                preferences.getInt("days_before", 2).coerceIn(1, 7),
            )
        }

    override suspend fun write(settings: ReminderSettings) =
        withContext(Dispatchers.IO) {
            require(settings.daysBefore in 1..7)
            if (
                !preferences
                    .edit()
                    .putBoolean("enabled", settings.enabled)
                    .putInt("days_before", settings.daysBefore)
                    .commit()
            ) {
                throw IOException("Cannot save reminder preferences")
            }
        }

    override suspend fun lastSentDay(): Long? =
        withContext(Dispatchers.IO) {
            if (preferences.contains("last_sent_day")) preferences.getLong("last_sent_day", 0)
            else null
        }

    override suspend fun markSentDay(day: Long) =
        withContext(Dispatchers.IO) {
            if (!preferences.edit().putLong("last_sent_day", day).commit())
                throw IOException("Cannot save reminder date")
        }
}
