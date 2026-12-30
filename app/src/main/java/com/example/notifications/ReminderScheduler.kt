package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.BirdSchedules
import com.example.data.IncubationMilestone
import com.example.data.local.BatchEntity
import java.util.Calendar
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    const val PREFS_NAME = "hatchpulse_reminders_prefs"
    private const val DAILY_WATER_REQUEST_CODE = 77001
    private val IMPORTANT_CATEGORIES = setOf("CANDLE", "LOCKDOWN", "HATCH")

    private fun confirmKeyForMilestone(batchId: String, dayNumber: Int): String =
        "milestone_confirmed_${batchId}_$dayNumber"

    private fun isMilestoneImportant(milestone: IncubationMilestone, batch: BatchEntity): Boolean =
        milestone.category in IMPORTANT_CATEGORIES || milestone.dayNumber == batch.lockdownDay

    fun scheduleBatchReminders(context: Context, batch: BatchEntity) {
        if (!batch.remindersEnabled || batch.currentStatus == "HATCHED" || batch.currentStatus == "CANCELLED") {
            cancelBatchReminders(context, batch)
            return
        }
        HatchReminderReceiver.ensureChannels(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val schedule = BirdSchedules.byId(batch.speciesId)
        val nowMs = System.currentTimeMillis()
        val startMs = TimeUnit.DAYS.toMillis(batch.startEpochDay)
        val doneSet = batch.completedMilestones
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cal = Calendar.getInstance()
        val todayEpochDay = TimeUnit.MILLISECONDS.toDays(nowMs)
        val dayNum = (todayEpochDay - batch.startEpochDay).toInt() + 1

        schedule.milestones.forEach { milestone ->
            val important = isMilestoneImportant(milestone, batch)
            val isConfirmed = doneSet.contains(milestone.dayNumber) ||
                (milestone.dayNumber == batch.lockdownDay && batch.lockdownConfirmed)

            val requestCode = "${batch.id}_${milestone.dayNumber}".hashCode()
            val confirmKey = confirmKeyForMilestone(batch.id, milestone.dayNumber)
            val targetMs = startMs + TimeUnit.DAYS.toMillis((milestone.dayNumber - 1).toLong())
            cal.timeInMillis = targetMs
            cal.set(Calendar.HOUR_OF_DAY, 8)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val triggerAt = cal.timeInMillis

            if (isConfirmed) {
                cancelImportantMilestoneAlarm(context, batch.id, milestone.dayNumber)
                return@forEach
            }

            if (important) {
                prefs.edit().putBoolean(confirmKey, false).apply()
            }

            if (triggerAt > nowMs) {
                val intent = Intent(context, HatchReminderReceiver::class.java).apply {
                    putExtra(
                        HatchReminderReceiver.EXTRA_TITLE,
                        "${batch.batchName} • Day ${milestone.dayNumber}: ${milestone.title}",
                    )
                    putExtra(
                        HatchReminderReceiver.EXTRA_MESSAGE,
                        if (important) {
                            "${milestone.instruction} Open Linda Mayai Incubator App and tap Confirm to stop alarms."
                        } else {
                            milestone.instruction
                        },
                    )
                    putExtra(HatchReminderReceiver.EXTRA_CHANNEL_ID, HatchReminderReceiver.CHANNEL_INCUBATION)
                    putExtra(HatchReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
                    if (important) {
                        putExtra(HatchReminderReceiver.EXTRA_REPEAT_CONFIRM_KEY, confirmKey)
                    }
                }
                val pending = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                scheduleSafe(alarmManager, triggerAt, pending)
            } else if (important && dayNum >= milestone.dayNumber && milestone.dayNumber != batch.lockdownDay) {
                startHourlyImportantMilestoneAlert(context, batch, milestone)
            }
        }

        // Schedule dedicated hourly repeating lockdown alarm until confirmed
        if (dayNum >= batch.lockdownDay && !batch.lockdownConfirmed) {
            startHourlyLockdownAlert(context, batch)
        } else if (batch.lockdownConfirmed) {
            cancelHourlyLockdownAlert(context, batch.id)
        }
    }

    fun startHourlyImportantMilestoneAlert(
        context: Context,
        batch: BatchEntity,
        milestone: IncubationMilestone,
    ) {
        val confirmKey = confirmKeyForMilestone(batch.id, milestone.dayNumber)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(confirmKey, false).apply()

        HatchReminderReceiver.ensureChannels(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val requestCode = "important_hourly_${batch.id}_${milestone.dayNumber}".hashCode()
        val intent = Intent(context, HatchReminderReceiver::class.java).apply {
            putExtra(
                HatchReminderReceiver.EXTRA_TITLE,
                "IMPORTANT • Day ${milestone.dayNumber}: ${milestone.title} (${batch.batchName})",
            )
            putExtra(
                HatchReminderReceiver.EXTRA_MESSAGE,
                "${milestone.instruction} Open Linda Mayai Incubator App and tap Confirm to silence this alarm.",
            )
            putExtra(HatchReminderReceiver.EXTRA_CHANNEL_ID, HatchReminderReceiver.CHANNEL_INCUBATION)
            putExtra(HatchReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(HatchReminderReceiver.EXTRA_REPEAT_CONFIRM_KEY, confirmKey)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        scheduleSafe(alarmManager, System.currentTimeMillis() + 60L * 60L * 1000L, pending)
    }

    fun cancelImportantMilestoneAlarm(context: Context, batchId: String, dayNumber: Int) {
        val confirmKey = confirmKeyForMilestone(batchId, dayNumber)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(confirmKey, true).apply()

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val baseIntent = Intent(context, HatchReminderReceiver::class.java)
        listOf(
            "${batchId}_${dayNumber}".hashCode(),
            "important_hourly_${batchId}_${dayNumber}".hashCode(),
        ).forEach { code ->
            val pending = PendingIntent.getBroadcast(
                context,
                code,
                baseIntent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (pending != null) {
                alarmManager.cancel(pending)
            }
        }
    }

    fun startHourlyLockdownAlert(context: Context, batch: BatchEntity) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("lockdown_confirmed_${batch.id}", false).apply()

        HatchReminderReceiver.ensureChannels(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val requestCode = "lockdown_hourly_${batch.id}".hashCode()
        val intent = Intent(context, HatchReminderReceiver::class.java).apply {
            putExtra(
                HatchReminderReceiver.EXTRA_TITLE,
                "IMPORTANT: Stop turning ${batch.batchName}!",
            )
            putExtra(
                HatchReminderReceiver.EXTRA_MESSAGE,
                "Lay eggs flat on the hatch tray and add water. Open Linda Mayai Incubator App and tap Confirm to stop hourly reminders.",
            )
            putExtra(HatchReminderReceiver.EXTRA_CHANNEL_ID, HatchReminderReceiver.CHANNEL_INCUBATION)
            putExtra(HatchReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(HatchReminderReceiver.EXTRA_REPEAT_HOURLY_BATCH_ID, batch.id)
            putExtra(HatchReminderReceiver.EXTRA_REPEAT_CONFIRM_KEY, "lockdown_confirmed_${batch.id}")
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        scheduleSafe(alarmManager, System.currentTimeMillis() + 60L * 60L * 1000L, pending)
    }

    fun cancelHourlyLockdownAlert(context: Context, batchId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("lockdown_confirmed_$batchId", true).apply()

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val requestCode = "lockdown_hourly_$batchId".hashCode()
        val intent = Intent(context, HatchReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pending != null) {
            alarmManager.cancel(pending)
        }
    }

    fun cancelBatchReminders(context: Context, batch: BatchEntity) {
        cancelHourlyLockdownAlert(context, batch.id)
        val schedule = BirdSchedules.byId(batch.speciesId)
        schedule.milestones.forEach { milestone ->
            cancelImportantMilestoneAlarm(context, batch.id, milestone.dayNumber)
        }
    }

    fun scheduleDailyWaterReminder(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        isSwahili: Boolean,
    ) {
        HatchReminderReceiver.ensureChannels(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, HatchReminderReceiver::class.java).apply {
            putExtra(
                HatchReminderReceiver.EXTRA_TITLE,
                if (isSwahili) "Angalia maji kwenye mashine" else "Daily Water Check",
            )
            putExtra(
                HatchReminderReceiver.EXTRA_MESSAGE,
                if (isSwahili) {
                    "Kagua trei ya maji sasa ili unyevu wa mayai ubaki sawa."
                } else {
                    "Check your incubator water tray now to keep humidity steady."
                },
            )
            putExtra(HatchReminderReceiver.EXTRA_CHANNEL_ID, HatchReminderReceiver.CHANNEL_INCUBATION)
            putExtra(HatchReminderReceiver.EXTRA_NOTIFICATION_ID, DAILY_WATER_REQUEST_CODE)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            DAILY_WATER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!enabled) {
            alarmManager.cancel(pending)
            return
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        try {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pending,
            )
        } catch (_: SecurityException) {
            scheduleSafe(alarmManager, cal.timeInMillis, pending)
        }
    }

    fun sendImmediateAlert(
        context: Context,
        title: String,
        message: String,
        channelId: String = HatchReminderReceiver.CHANNEL_INCUBATION,
    ) {
        val intent = Intent(context, HatchReminderReceiver::class.java).apply {
            putExtra(HatchReminderReceiver.EXTRA_TITLE, title)
            putExtra(HatchReminderReceiver.EXTRA_MESSAGE, message)
            putExtra(HatchReminderReceiver.EXTRA_CHANNEL_ID, channelId)
            putExtra(HatchReminderReceiver.EXTRA_NOTIFICATION_ID, (System.currentTimeMillis() and 0x7FFFFFFF).toInt())
        }
        context.sendBroadcast(intent)
    }

    private fun scheduleSafe(alarmManager: AlarmManager, triggerAt: Long, pending: PendingIntent) {
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }
}
