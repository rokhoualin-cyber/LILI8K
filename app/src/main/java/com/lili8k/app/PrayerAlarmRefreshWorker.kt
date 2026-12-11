package com.lili8k.app

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class PrayerAlarmRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val city = applicationContext
            .getSharedPreferences("lili8k_prayer_preferences", Context.MODE_PRIVATE)
            .getString("city", "Skikda").orEmpty().ifBlank { "Skikda" }
        try {
            val times = loadPrayerTimes(city)
            times.forEach { time ->
                val prayer = PrayerAlarmScheduler.prayers.firstOrNull { it.name == time.name }
                if (prayer != null && PrayerAlarmScheduler.isEnabled(applicationContext, prayer.id)) {
                    PrayerAlarmScheduler.setPrayer(applicationContext, prayer, time.time, true)
                }
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "lili8k-daily-prayer-times-refresh"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<PrayerAlarmRefreshWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(24, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
