package com.zizocinema.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class PrayerAlarmSchedulerTest {
    @Test
    fun prayerTimeSchedulesLaterTodayWhenStillAhead() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 11, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val expected = Calendar.getInstance().apply {
            timeInMillis = now.timeInMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        assertEquals(
            expected.timeInMillis,
            PrayerAlarmScheduler.nextPrayerAlarmMillis(12, 30, now.timeInMillis)
        )
    }

    @Test
    fun prayerTimeAlreadyPassedSchedulesTomorrow() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 11, 18, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val expected = Calendar.getInstance().apply {
            timeInMillis = now.timeInMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 5)
            set(Calendar.MINUTE, 15)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        assertEquals(
            expected.timeInMillis,
            PrayerAlarmScheduler.nextPrayerAlarmMillis(5, 15, now.timeInMillis)
        )
    }
}
