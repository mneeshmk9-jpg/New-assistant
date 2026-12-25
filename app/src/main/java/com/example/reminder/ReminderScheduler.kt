package com.example.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Schedules reminder alarms. Called only after the reminder has been approved and persisted,
 * so consent, policy and audit checks upstream are unchanged.
 */
object ReminderScheduler {
    private const val TAG = "RohitReminder"
    private const val CHANNEL_ID = "rohit_reminders"
    const val EXTRA_REMINDER_ID = "reminder_id"
    const val EXTRA_TITLE = "reminder_title"

    /** True when exact alarms can be scheduled. Always true below Android 12. */
    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    /** True when the app may show notifications. Always true below Android 13. */
    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.POST_NOTIFICATIONS
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    /** Cancels the pending alarm for a reminder, so a deleted reminder cannot still fire. */
    fun cancel(context: Context, reminderId: Long) {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
        Log.d(TAG, "Cancelled alarm for reminder $reminderId")
    }

    /**
     * Resolves the due time from model-provided params. Prefers an absolute "dueTimeMillis";
     * otherwise computes now + "delayMinutes" on-device, so the LLM never has to do epoch arithmetic.
     */
    fun resolveDueTime(params: Map<String, String>, nowMillis: Long = System.currentTimeMillis()): Long? {
        params["dueTimeMillis"]?.trim()?.toLongOrNull()?.let { return it }
        val minutes = params["delayMinutes"]?.trim()?.toLongOrNull() ?: return null
        if (minutes <= 0L) return null
        return nowMillis + minutes * 60_000L
    }

    /** Returns true only if an alarm was registered. Missing or past times are never scheduled. */
    fun schedule(
        context: Context,
        reminderId: Long,
        title: String,
        dueTimeMillis: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (dueTimeMillis == null) return false
        if (dueTimeMillis <= nowMillis) {
            Log.w(TAG, "Reminder $reminderId is already past due; alarm not scheduled")
            return false
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
            .putExtra(EXTRA_REMINDER_ID, reminderId)
            .putExtra(EXTRA_TITLE, title)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Exact alarms need the user's permission on Android 12+; fall back to a near-time alarm without it.
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, dueTimeMillis, pendingIntent)
        } else {
            Log.w(TAG, "Exact alarm permission not granted; reminder $reminderId may fire slightly late")
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, dueTimeMillis, pendingIntent)
        }
        Log.d(TAG, "Scheduled reminder $reminderId at $dueTimeMillis (exact=$canExact)")
        return true
    }

    /**
     * Re-registers every pending reminder. Android forgets alarms after a reboot or an app update,
     * so this runs from [ReminderBootReceiver]. Re-scheduling the same id just replaces its alarm.
     */
    suspend fun rescheduleAll(context: Context): Int {
        val now = System.currentTimeMillis()
        val dao = AppDatabase.getDatabase(context).reminderDao()
        var count = 0
        for (reminder in dao.getUpcoming(now)) {
            if (schedule(context, reminder.id.toLong(), reminder.title, reminder.dueTimeMillis, now)) count++
        }
        Log.d(TAG, "Re-scheduled $count reminder(s)")
        return count
    }

    fun showNotification(context: Context, reminderId: Long, title: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Notification permission not granted; reminder $reminderId not shown")
            return
        }
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Vani reminder")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(reminderId.toInt(), notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification blocked for reminder $reminderId", e)
        }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Reminders", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }
}

/** Fires when a reminder alarm is due and shows its notification. */
class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Reminder"
        ReminderScheduler.showNotification(context, reminderId, title)
    }
}

/** Puts pending reminders back after the phone restarts or the app is updated. */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) return
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.rescheduleAll(appContext)
            } catch (e: Exception) {
                Log.w("RohitReminder", "Could not re-schedule reminders", e)
            } finally {
                pending.finish()
            }
        }
    }
}
