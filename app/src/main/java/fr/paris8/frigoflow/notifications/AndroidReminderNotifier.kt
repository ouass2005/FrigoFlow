package fr.paris8.frigoflow.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import fr.paris8.frigoflow.MainActivity
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.Food

class AndroidReminderNotifier(
    private val context: Context,
    private val notificationTag: String? = null,
) : ReminderNotifier {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        manager.createNotificationChannel(
            NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reminder_channel),
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
                .apply {
                    description = context.getString(R.string.reminder_channel_description)
                },
        )
    }

    override fun available(): Boolean =
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL_ID)?.let {
                it.importance != NotificationManager.IMPORTANCE_NONE
            } == true

    override fun post(foods: List<Food>): Boolean {
        val names = foods.take(3).joinToString(", ") { it.name } + if (foods.size > 3) "…" else ""
        val body =
            context.resources.getQuantityString(
                R.plurals.reminder_body,
                foods.size,
                foods.size,
                names,
            )
        return send(REMINDER_ID, context.getString(R.string.reminder_title), body)
    }

    override fun postTest(): Boolean =
        send(
            TEST_ID,
            context.getString(R.string.reminder_test_title),
            context.getString(R.string.reminder_test_body),
        )

    private fun send(id: Int, title: String, body: String): Boolean {
        if (!available()) return false
        if (
            Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
        )
            return false
        val intent =
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val pending =
            PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .build()
        return try {
            manager.notify(notificationTag, id, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    override fun cancel() {
        manager.cancel(notificationTag, REMINDER_ID)
        manager.cancel(notificationTag, TEST_ID)
    }

    companion object {
        const val CHANNEL_ID = "expiry-reminders"
        const val REMINDER_ID = 1001
        const val TEST_ID = 1002
    }
}
