package com.equipo.ecoquiz.features.home

import android.content.Context
import java.util.Calendar
import java.util.TimeZone

data class StreakSnapshot(
    val streak: Int,
    val lastActiveEpochDay: Long?
)

object DailyStreakCalculator {
    fun effectiveStreak(
        storedStreak: Int,
        lastActiveEpochDay: Long?,
        todayEpochDay: Long
    ): Int {
        if (lastActiveEpochDay == null || storedStreak <= 0) return 0
        val diff = todayEpochDay - lastActiveEpochDay
        return if (diff in 0L..1L) storedStreak else 0
    }

    fun recordActivity(
        storedStreak: Int,
        lastActiveEpochDay: Long?,
        todayEpochDay: Long
    ): StreakSnapshot {
        val nextStreak = when {
            lastActiveEpochDay == null || storedStreak <= 0 -> 1
            todayEpochDay == lastActiveEpochDay -> storedStreak
            todayEpochDay == lastActiveEpochDay + 1L -> storedStreak + 1
            todayEpochDay < lastActiveEpochDay -> storedStreak
            else -> 1
        }
        val nextDay = if (lastActiveEpochDay != null && todayEpochDay < lastActiveEpochDay) {
            lastActiveEpochDay
        } else {
            todayEpochDay
        }
        return StreakSnapshot(streak = nextStreak, lastActiveEpochDay = nextDay)
    }

    fun localEpochDay(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offsetMillis = timeZone.getOffset(cal.timeInMillis).toLong()
        return (cal.timeInMillis + offsetMillis) / MILLIS_PER_DAY
    }

    private const val MILLIS_PER_DAY = 86_400_000L
}

class DailyStreakStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getCurrentStreak(accountKey: String, todayEpochDay: Long = DailyStreakCalculator.localEpochDay()): Int {
        val storedStreak = prefs.getInt(streakKey(accountKey), 0)
        val hasDay = prefs.contains(dayKey(accountKey))
        val lastDay = if (hasDay) prefs.getLong(dayKey(accountKey), 0L) else null
        return DailyStreakCalculator.effectiveStreak(storedStreak, lastDay, todayEpochDay)
    }

    fun recordGamePlayed(accountKey: String, todayEpochDay: Long = DailyStreakCalculator.localEpochDay()): Int {
        val storedStreak = prefs.getInt(streakKey(accountKey), 0)
        val hasDay = prefs.contains(dayKey(accountKey))
        val lastDay = if (hasDay) prefs.getLong(dayKey(accountKey), 0L) else null
        val updated = DailyStreakCalculator.recordActivity(storedStreak, lastDay, todayEpochDay)
        prefs.edit()
            .putInt(streakKey(accountKey), updated.streak)
            .putLong(dayKey(accountKey), updated.lastActiveEpochDay ?: todayEpochDay)
            .apply()
        return updated.streak
    }

    private fun streakKey(accountKey: String) = "streak_${accountKey.trim().lowercase()}"
    private fun dayKey(accountKey: String) = "day_${accountKey.trim().lowercase()}"

    companion object {
        private const val PREFS_NAME = "ecoquiz_daily_streak"
    }
}
