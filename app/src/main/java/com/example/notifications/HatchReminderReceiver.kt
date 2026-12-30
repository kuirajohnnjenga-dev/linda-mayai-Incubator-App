package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

class HatchReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Linda Mayai Check"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Check water, temperature, and eggs."
        val channelId = intent.getStringExtra(EXTRA_CHANNEL_ID) ?: CHANNEL_INCUBATION
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, System.currentTimeMillis().toInt())
        val repeatHourlyBatchId = intent.getStringExtra(EXTRA_REPEAT_HOURLY_BATCH_ID)
        val repeatConfirmKey = intent.getStringExtra(EXTRA_REPEAT_CONFIRM_KEY)

        ensureChannels(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingTap = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingTap)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.notify(notificationId, notification)

        // Repeat hourly until the user explicitly taps Confirm in Linda Mayai Incubator App
        val resolvedConfirmKey = when {
            !repeatConfirmKey.isNullOrBlank() -> repeatConfirmKey
            !repeatHourlyBatchId.isNullOrBlank() -> "lockdown_confirmed_$repeatHourlyBatchId"
            else -> null
        }

        if (!resolvedConfirmKey.isNullOrBlank()) {
            val prefs = context.getSharedPreferences(ReminderScheduler.PREFS_NAME, Context.MODE_PRIVATE)
            val confirmed = prefs.getBoolean(resolvedConfirmKey, false)
            if (!confirmed) {
                val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
                val nextIntent = Intent(context, HatchReminderReceiver::class.java).apply {
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_MESSAGE, message)
                    putExtra(EXTRA_CHANNEL_ID, CHANNEL_INCUBATION)
                    putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                    if (!repeatHourlyBatchId.isNullOrBlank()) {
                        putExtra(EXTRA_REPEAT_HOURLY_BATCH_ID, repeatHourlyBatchId)
                    }
                    putExtra(EXTRA_REPEAT_CONFIRM_KEY, resolvedConfirmKey)
                }
                val nextPending = PendingIntent.getBroadcast(
                    context,
                    notificationId,
                    nextIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                val nextTrigger = System.currentTimeMillis() + 60L * 60L * 1000L
                try {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, nextPending)
                } catch (_: SecurityException) {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, nextTrigger, nextPending)
                }
            }
        }
    }

    companion object {
        const val CHANNEL_INCUBATION = "hatchpulse_reminders"
        const val CHANNEL_POWER = "hatchpulse_power_alerts"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_CHANNEL_ID = "extra_channel_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_REPEAT_HOURLY_BATCH_ID = "extra_repeat_hourly_batch_id"
        const val EXTRA_REPEAT_CONFIRM_KEY = "extra_repeat_confirm_key"

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val incChannel = NotificationChannel(
                    CHANNEL_INCUBATION,
                    context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.reminder_channel_desc)
                    enableVibration(true)
                }
                val powerChannel = NotificationChannel(
                    CHANNEL_POWER,
                    context.getString(R.string.power_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.power_channel_desc)
                    enableVibration(true)
                }
                manager.createNotificationChannel(incChannel)
                manager.createNotificationChannel(powerChannel)
            }
        }
    }
}
