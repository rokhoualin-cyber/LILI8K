package com.zizocinema.app

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import java.util.Calendar

internal object PrayerAlarmScheduler {
    private const val PREFS = "zizo_prayer_alarm_settings"
    private const val CHANNEL_ID = "zizo_adhan_playback"
    private const val NOTIFICATION_ID = 8050
    const val ACTION_PLAY = "com.zizocinema.app.action.PLAY_ADHAN"
    const val ACTION_STOP = "com.zizocinema.app.action.STOP_ADHAN"
    const val EXTRA_PRAYER_ID = "prayer_id"
    const val EXTRA_PRAYER_NAME = "prayer_name"
    const val EXTRA_AUDIO_URL = "audio_url"

    data class Prayer(val id: String, val name: String, val audioUrl: String)

    val prayers = listOf(
        Prayer("fajr", "الفجر", "https://archive.org/download/adhan.recordings.from.doha.qatar/Adhan_Doha_Qatar_01_Fajr_Adhan.mp3"),
        Prayer("dhuhr", "الظهر", "https://archive.org/download/adhan.recordings.from.doha.qatar/Adhan_Doha_Qatar_02_Dhuhr_Adhan.mp3"),
        Prayer("asr", "العصر", "https://archive.org/download/adhan.recordings.from.doha.qatar/Adhan_Doha_Qatar_03_Asr_Adhan.mp3"),
        Prayer("maghrib", "المغرب", "https://archive.org/download/adhan.recordings.from.doha.qatar/Adhan_Doha_Qatar_04_Maghrib_Adhan.mp3"),
        Prayer("isha", "العشاء", "https://archive.org/download/adhan.recordings.from.doha.qatar/Adhan_Doha_Qatar_05_Isha_Adhan.mp3")
    )

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun enabledKey(id: String) = "enabled_$id"
    private fun timeKey(id: String) = "time_$id"
    private fun urlKey(id: String) = "url_$id"

    fun isEnabled(context: Context, id: String): Boolean = prefs(context).getBoolean(enabledKey(id), false)

    fun setPrayer(context: Context, prayer: Prayer, time: String, enabled: Boolean) {
        prefs(context).edit()
            .putBoolean(enabledKey(prayer.id), enabled)
            .putString(timeKey(prayer.id), time)
            .putString(urlKey(prayer.id), prayer.audioUrl)
            .apply()
        if (enabled) scheduleNext(context, prayer.id) else cancel(context, prayer.id)
    }

    fun scheduleSaved(context: Context) {
        prayers.filter { isEnabled(context, it.id) }.forEach { scheduleNext(context, it.id) }
    }

    fun scheduleNext(context: Context, id: String) {
        val p = prefs(context)
        if (!p.getBoolean(enabledKey(id), false)) return
        val time = p.getString(timeKey(id), null) ?: return
        val url = p.getString(urlKey(id), null) ?: return
        val pieces = time.split(":")
        if (pieces.size != 2) return
        val hour = pieces[0].toIntOrNull() ?: return
        val minute = pieces[1].toIntOrNull() ?: return
        val triggerAt = nextPrayerAlarmMillis(hour, minute, System.currentTimeMillis())
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_PRAYER_ID, id)
            putExtra(EXTRA_PRAYER_NAME, prayers.firstOrNull { it.id == id }?.name ?: id)
            putExtra(EXTRA_AUDIO_URL, url)
        }
        val pending = PendingIntent.getBroadcast(
            context, id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    private fun cancel(context: Context, id: String) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID, "أذان الصلاة", NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تشغيل الأذان عند دخول وقت الصلاة"
                setSound(null, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun notification(context: Context, prayerName: String): Notification {
        val stopIntent = Intent(context, AdhanPlaybackService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(
            context, 8051, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("حان وقت صلاة $prayerName")
                .setContentText("الأذان يعمل الآن")
                .setCategory(Notification.CATEGORY_ALARM)
                .setOngoing(true)
                .addAction(Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(context, android.R.drawable.ic_media_pause), "إيقاف الأذان", stopPending).build())
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("حان وقت صلاة $prayerName")
                .setContentText("الأذان يعمل الآن")
                .setOngoing(true)
                .build()
        }
    }

    internal fun nextPrayerAlarmMillis(hour: Int, minute: Int, nowMillis: Long): Long {
        val next = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        return next.timeInMillis
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID) ?: return
        val name = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "الصلاة"
        val url = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_AUDIO_URL) ?: return
        PrayerAlarmScheduler.scheduleNext(context, id)
        val serviceIntent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = PrayerAlarmScheduler.ACTION_PLAY
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, name)
            putExtra(PrayerAlarmScheduler.EXTRA_AUDIO_URL, url)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(serviceIntent)
            else context.startService(serviceIntent)
        } catch (_: Exception) {
            // The next alarm remains scheduled; the system may restrict playback on this device.
        }
    }
}

class PrayerAlarmBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            PrayerAlarmScheduler.scheduleSaved(context)
        }
    }
}

class AdhanPlaybackService : Service() {
    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == PrayerAlarmScheduler.ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val prayerName = intent?.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "الصلاة"
        val audioUrl = intent?.getStringExtra(PrayerAlarmScheduler.EXTRA_AUDIO_URL)
        if (audioUrl.isNullOrBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }
        PrayerAlarmScheduler.createNotificationChannel(this)
        startForeground(8050, PrayerAlarmScheduler.notification(this, prayerName))
        try {
            val power = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Zizo Cinéma:AdhanPlayback").apply {
                acquire(8 * 60 * 1000L)
            }
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(audioUrl)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { stopSelf() }
                setOnErrorListener { _, _, _ -> stopSelf(); true }
                prepareAsync()
            }
        } catch (_: Exception) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        mediaPlayer?.release()
        mediaPlayer = null
        if (wakeLock?.isHeld == true) wakeLock?.release()
        wakeLock = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) stopForeground(STOP_FOREGROUND_REMOVE) else { @Suppress("DEPRECATION") stopForeground(true) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
