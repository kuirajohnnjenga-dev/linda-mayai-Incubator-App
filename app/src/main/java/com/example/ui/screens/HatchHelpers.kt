package com.example.ui.screens

import com.example.data.BirdSchedule
import com.example.data.IncubationMilestone
import com.example.data.local.BatchEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object HatchHelpers {
    private val IMPORTANT_CATEGORIES = setOf("CANDLE", "LOCKDOWN", "HATCH")

    fun isImportantMilestone(milestone: IncubationMilestone, batch: BatchEntity): Boolean =
        milestone.category in IMPORTANT_CATEGORIES || milestone.dayNumber == batch.lockdownDay

    fun currentDayNumber(batch: BatchEntity, nowMs: Long = System.currentTimeMillis()): Int {
        val todayEpochDay = TimeUnit.MILLISECONDS.toDays(nowMs)
        val elapsed = (todayEpochDay - batch.startEpochDay).toInt() + 1
        return elapsed.coerceIn(1, batch.totalDays)
    }

    fun daysRemaining(batch: BatchEntity, nowMs: Long = System.currentTimeMillis()): Int {
        val todayEpochDay = TimeUnit.MILLISECONDS.toDays(nowMs)
        val hatchEpochDay = batch.startEpochDay + batch.totalDays - 1
        return (hatchEpochDay - todayEpochDay).toInt().coerceAtLeast(0)
    }

    fun progressFraction(batch: BatchEntity): Float {
        if (batch.currentStatus == "HATCHED") return 1f
        return (currentDayNumber(batch).toFloat() / batch.totalDays.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    }

    fun expectedHatchDateLabel(batch: BatchEntity): String {
        val hatchMs = TimeUnit.DAYS.toMillis(batch.startEpochDay + batch.totalDays - 1)
        return SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(hatchMs))
    }

    fun milestoneTriggerTimeMs(batch: BatchEntity, dayNumber: Int): Long {
        val targetMs = TimeUnit.DAYS.toMillis(batch.startEpochDay + (dayNumber - 1).toLong())
        return Calendar.getInstance().apply {
            timeInMillis = targetMs
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun milestoneDateLabel(batch: BatchEntity, dayNumber: Int): String {
        val ms = milestoneTriggerTimeMs(batch, dayNumber)
        return SimpleDateFormat("EEE, d MMM • h:mm a", Locale.getDefault()).format(Date(ms))
    }

    fun dueUnconfirmedImportantMilestones(
        batch: BatchEntity,
        schedule: BirdSchedule,
        nowMs: Long = System.currentTimeMillis(),
    ): List<IncubationMilestone> {
        if (batch.currentStatus == "HATCHED" || batch.currentStatus == "CANCELLED") return emptyList()
        val doneSet = completedMilestoneSet(batch)
        val dayNum = currentDayNumber(batch, nowMs)
        return schedule.milestones.filter { milestone ->
            isImportantMilestone(milestone, batch) &&
                dayNum >= milestone.dayNumber &&
                !doneSet.contains(milestone.dayNumber) &&
                !(milestone.dayNumber == batch.lockdownDay && batch.lockdownConfirmed)
        }
    }

    fun nextImportantMilestone(
        batch: BatchEntity,
        schedule: BirdSchedule,
        nowMs: Long = System.currentTimeMillis(),
    ): IncubationMilestone? {
        if (batch.currentStatus == "HATCHED" || batch.currentStatus == "CANCELLED") return null
        val doneSet = completedMilestoneSet(batch)
        return schedule.milestones
            .filter { isImportantMilestone(it, batch) }
            .firstOrNull { milestone ->
                val isDone = doneSet.contains(milestone.dayNumber) ||
                    (milestone.dayNumber == batch.lockdownDay && batch.lockdownConfirmed)
                !isDone && milestoneTriggerTimeMs(batch, milestone.dayNumber) >= nowMs
            }
    }

    fun formatCountdown(millisRemaining: Long): String {
        val clamped = millisRemaining.coerceAtLeast(0L)
        val totalSeconds = clamped / 1000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (days > 0) {
            "%dd %02dh %02dm %02ds".format(days, hours, minutes, seconds)
        } else {
            "%02dh %02dm %02ds".format(hours, minutes, seconds)
        }
    }

    fun formatTimestamp(ms: Long): String {
        if (ms <= 0L) return "Not synced yet"
        return SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(ms))
    }

    fun completedMilestoneSet(batch: BatchEntity): Set<Int> =
        batch.completedMilestones
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()

    fun planDisplayLabel(planType: String, machineVerified: Boolean): String = when {
        machineVerified || planType == "FREE_OWNER" -> "FREE OWNER"
        planType == "MONTHLY_300" -> "KSh 300/mo"
        else -> "STARTER TRIAL"
    }
}
