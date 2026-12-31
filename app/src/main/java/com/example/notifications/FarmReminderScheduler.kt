package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

/**
 * Local push reminder scheduler for AgroBangla vaccine alerts, daily routines,
 * and custom farm reminders. Uses battery-friendly setAndAllowWhileIdle /
 * setInexactRepeating so no restricted SCHEDULE_EXACT_ALARM permission is required.
 */
object FarmReminderScheduler {
    const val CHANNEL_ID = "agrobangla_reminders"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_TAG = "extra_tag"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "AgroBangla Farm Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Vaccine schedules, daily feeding routines, and custom farm alerts"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun scheduleVaccineAlert(
        context: Context,
        recordId: String,
        treatmentName: String,
        targetBatch: String,
        dueDate: String,
        isBn: Boolean
    ) {
        val triggerMillis = parseDateAtHour(dueDate, hour = 8, minute = 0) ?: return
        if (triggerMillis <= System.currentTimeMillis()) return
        val title = if (isBn) "টিকা/স্বাস্থ্য রিমাইন্ডার: $treatmentName" else "Vaccine Reminder: $treatmentName"
        val body = if (isBn) "ব্যাচ: $targetBatch • নির্ধারিত তারিখ: $dueDate" else "Batch: $targetBatch • Due: $dueDate"
        scheduleOneShot(context, "vac_$recordId", title, body, triggerMillis)
    }

    fun scheduleOneTimeReminder(
        context: Context,
        reminderId: String,
        title: String,
        body: String,
        dueDate: String
    ) {
        val triggerMillis = parseDateAtHour(dueDate, hour = 8, minute = 30) ?: return
        val target = if (triggerMillis <= System.currentTimeMillis()) {
            // If user picked today after 8:30 AM, gently skip immediate spam unless far enough ahead
            return
        } else triggerMillis
        scheduleOneShot(context, "rem_$reminderId", title, body, target)
    }

    fun scheduleDailyRoutine(
        context: Context,
        routineId: String,
        title: String,
        timeLabel: String,
        category: String,
        isBn: Boolean
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        ensureChannel(context)
        val (hour, minute) = parseTimeLabel(timeLabel)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val body = if (isBn) "দৈনিক রুটিন ($category) • সময়: $timeLabel" else "Daily routine ($category) • $timeLabel"
        val pi = buildPendingIntent(context, "rtn_$routineId", title, body)
        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pi
            )
        }
    }

    fun cancelReminder(context: Context, key: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val reqCode = requestCodeFor(key)
        val intent = Intent(context, FarmReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            runCatching { alarmManager.cancel(pi) }
            pi.cancel()
        }
    }

    private fun scheduleOneShot(
        context: Context,
        key: String,
        title: String,
        body: String,
        triggerAtMillis: Long
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        ensureChannel(context)
        val pi = buildPendingIntent(context, key, title, body)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }

    private fun buildPendingIntent(
        context: Context,
        key: String,
        title: String,
        body: String
    ): PendingIntent {
        val reqCode = requestCodeFor(key)
        val intent = Intent(context, FarmReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_TAG, key)
            putExtra(EXTRA_NOTIFICATION_ID, reqCode)
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCodeFor(key: String): Int = abs(key.hashCode()) and 0x7FFFFFFF

    private fun parseDateAtHour(dateStr: String, hour: Int, minute: Int): Long? {
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val parsed = sdf.parse(dateStr.trim()) ?: return null
            Calendar.getInstance().apply {
                time = parsed
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }.getOrNull()
    }

    private fun parseTimeLabel(label: String): Pair<Int, Int> {
        val trimmed = label.trim().uppercase(Locale.US)
        val regex = Regex("""(\d{1,2})(?::(\d{2}))?\s*(AM|PM)?""")
        val match = regex.find(trimmed) ?: return 7 to 0
        var hour = match.groupValues[1].toIntOrNull() ?: 7
        val minute = (match.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
        val mer = match.groupValues[3]
        if (mer == "PM" && hour < 12) hour += 12
        if (mer == "AM" && hour == 12) hour = 0
        return hour.coerceIn(0, 23) to minute
    }
}

class FarmReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        FarmReminderScheduler.ensureChannel(context)
        if (!FarmReminderScheduler.hasNotificationPermission(context)) return

        val title = intent.getStringExtra(FarmReminderScheduler.EXTRA_TITLE)
            ?.takeIf { it.isNotBlank() } ?: "AgroBangla Reminder"
        val body = intent.getStringExtra(FarmReminderScheduler.EXTRA_BODY).orEmpty()
        val notifId = intent.getIntExtra(FarmReminderScheduler.EXTRA_NOTIFICATION_ID, 1001)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, FarmReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_agro_bangla_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }
}
