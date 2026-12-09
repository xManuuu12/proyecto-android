package com.equipo.ecoquiz.features.home

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DailyStreakTrackerTest {

    @Test
    fun `first game starts streak at 1`() {
        val snapshot = DailyStreakCalculator.recordActivity(
            storedStreak = 0,
            lastActiveEpochDay = null,
            todayEpochDay = 20_000L
        )

        assertEquals(StreakSnapshot(streak = 1, lastActiveEpochDay = 20_000L), snapshot)
    }

    @Test
    fun `playing again on the same day keeps current streak unchanged`() {
        val snapshot = DailyStreakCalculator.recordActivity(
            storedStreak = 4,
            lastActiveEpochDay = 20_000L,
            todayEpochDay = 20_000L
        )

        assertEquals(StreakSnapshot(streak = 4, lastActiveEpochDay = 20_000L), snapshot)
    }

    @Test
    fun `playing on a consecutive day increments streak by 1`() {
        val snapshot = DailyStreakCalculator.recordActivity(
            storedStreak = 4,
            lastActiveEpochDay = 20_000L,
            todayEpochDay = 20_001L
        )

        assertEquals(StreakSnapshot(streak = 5, lastActiveEpochDay = 20_001L), snapshot)
    }

    @Test
    fun `skipping one or more days resets streak to 1`() {
        val afterOneMissedDay = DailyStreakCalculator.recordActivity(
            storedStreak = 5,
            lastActiveEpochDay = 20_000L,
            todayEpochDay = 20_002L
        )
        val afterSeveralMissedDays = DailyStreakCalculator.recordActivity(
            storedStreak = 12,
            lastActiveEpochDay = 20_000L,
            todayEpochDay = 20_010L
        )

        assertEquals(StreakSnapshot(streak = 1, lastActiveEpochDay = 20_002L), afterOneMissedDay)
        assertEquals(StreakSnapshot(streak = 1, lastActiveEpochDay = 20_010L), afterSeveralMissedDays)
    }

    @Test
    fun `non-positive stored streak with existing day resets cleanly to 1`() {
        val zeroStored = DailyStreakCalculator.recordActivity(
            storedStreak = 0,
            lastActiveEpochDay = 20_000L,
            todayEpochDay = 20_001L
        )
        val negativeStored = DailyStreakCalculator.recordActivity(
            storedStreak = -3,
            lastActiveEpochDay = 20_000L,
            todayEpochDay = 20_000L
        )

        assertEquals(StreakSnapshot(streak = 1, lastActiveEpochDay = 20_001L), zeroStored)
        assertEquals(StreakSnapshot(streak = 1, lastActiveEpochDay = 20_000L), negativeStored)
    }

    @Test
    fun `effectiveStreak stays active on same day or next day and expires after 2 days`() {
        assertEquals(0, DailyStreakCalculator.effectiveStreak(storedStreak = 5, lastActiveEpochDay = null, todayEpochDay = 20_000L))
        assertEquals(0, DailyStreakCalculator.effectiveStreak(storedStreak = 0, lastActiveEpochDay = 20_000L, todayEpochDay = 20_000L))
        assertEquals(5, DailyStreakCalculator.effectiveStreak(storedStreak = 5, lastActiveEpochDay = 20_000L, todayEpochDay = 20_000L))
        assertEquals(5, DailyStreakCalculator.effectiveStreak(storedStreak = 5, lastActiveEpochDay = 20_000L, todayEpochDay = 20_001L))
        assertEquals(0, DailyStreakCalculator.effectiveStreak(storedStreak = 5, lastActiveEpochDay = 20_000L, todayEpochDay = 20_002L))
    }

    @Test
    fun `clock moving backward preserves stored snapshot in recordActivity and returns 0 in effectiveStreak`() {
        val snapshot = DailyStreakCalculator.recordActivity(
            storedStreak = 6,
            lastActiveEpochDay = 20_005L,
            todayEpochDay = 20_003L
        )

        assertEquals(StreakSnapshot(streak = 6, lastActiveEpochDay = 20_005L), snapshot)
        assertEquals(
            0,
            DailyStreakCalculator.effectiveStreak(
                storedStreak = 6,
                lastActiveEpochDay = 20_005L,
                todayEpochDay = 20_003L
            )
        )
    }

    @Test
    fun `localEpochDay respects timezone midnight boundaries`() {
        val mexicoCity = TimeZone.getTimeZone("America/Mexico_City")
        val beforeMidnight = Calendar.getInstance(mexicoCity).apply {
            set(2026, Calendar.DECEMBER, 8, 23, 59, 59)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val afterMidnight = Calendar.getInstance(mexicoCity).apply {
            set(2026, Calendar.DECEMBER, 9, 0, 0, 1)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val day1 = DailyStreakCalculator.localEpochDay(beforeMidnight, mexicoCity)
        val day2 = DailyStreakCalculator.localEpochDay(afterMidnight, mexicoCity)

        assertEquals(day1 + 1L, day2)
    }
}
