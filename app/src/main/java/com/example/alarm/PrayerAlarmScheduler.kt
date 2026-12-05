package com.example.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import com.example.R
import com.example.data.UserPreferences
import com.example.domain.PrayerTimeCalculator
import com.example.model.PrayerType
import java.util.Calendar
import java.util.TimeZone

object PrayerAlarmScheduler {

    private const val LEGACY_CHANNEL_ADZAN = "prayparation_adzan_channel"
    private const val LEGACY_CHANNEL_BEEP = "prayparation_beep_channel"
    private const val LEGACY_CHANNEL_ADZAN_V3 = "prayparation_adzan_v3"
    private const val LEGACY_CHANNEL_ADZAN_SUBUH_V3 = "prayparation_adzan_subuh_v3"
    private const val LEGACY_CHANNEL_BEEP_V3 = "prayparation_beep_v3"

    const val CHANNEL_ADZAN_1 = "prayparation_adzan_1_v4"
    const val CHANNEL_ADZAN_2 = "prayparation_adzan_2_v4"
    const val CHANNEL_ADZAN_SUBUH = "prayparation_adzan_subuh_v4"
    const val CHANNEL_BEEP = "prayparation_beep_v4"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_PRAYER_ARABIC = "extra_prayer_arabic"
    const val EXTRA_PRAYER_TIME = "extra_prayer_time"
    const val EXTRA_PRAYER_TYPE = "extra_prayer_type"
    const val EXTRA_SOUND_TYPE = "extra_sound_type"

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Remove stale channels cached with earlier audio resources
        nm.deleteNotificationChannel(LEGACY_CHANNEL_ADZAN)
        nm.deleteNotificationChannel(LEGACY_CHANNEL_BEEP)
        nm.deleteNotificationChannel(LEGACY_CHANNEL_ADZAN_V3)
        nm.deleteNotificationChannel(LEGACY_CHANNEL_ADZAN_SUBUH_V3)
        nm.deleteNotificationChannel(LEGACY_CHANNEL_BEEP_V3)

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val adzan1Uri = Uri.parse("android.resource://${context.packageName}/${R.raw.sound_adzan}")
        val adzan2Uri = Uri.parse("android.resource://${context.packageName}/${R.raw.sound_adzan_2}")
        val adzanSubuhUri = Uri.parse("android.resource://${context.packageName}/${R.raw.sound_adzan_subuh}")
        val beepUri = Uri.parse("android.resource://${context.packageName}/${R.raw.sound_beep}")

        val adzan1Channel = NotificationChannel(
            CHANNEL_ADZAN_1,
            "Pengingat Adzan 1",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi waktu sholat dengan suara Adzan 1"
            setSound(adzan1Uri, audioAttrs)
            enableVibration(true)
        }

        val adzan2Channel = NotificationChannel(
            CHANNEL_ADZAN_2,
            "Pengingat Adzan 2",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi waktu sholat dengan suara Adzan 2"
            setSound(adzan2Uri, audioAttrs)
            enableVibration(true)
        }

        val adzanSubuhChannel = NotificationChannel(
            CHANNEL_ADZAN_SUBUH,
            "Pengingat Adzan Subuh",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi waktu Subuh dengan suara Adzan Subuh khusus"
            setSound(adzanSubuhUri, audioAttrs)
            enableVibration(true)
        }

        val beepChannel = NotificationChannel(
            CHANNEL_BEEP,
            "Pengingat Beep",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi waktu sholat dengan suara Beep"
            setSound(beepUri, audioAttrs)
            enableVibration(true)
        }

        nm.createNotificationChannel(adzan1Channel)
        nm.createNotificationChannel(adzan2Channel)
        nm.createNotificationChannel(adzanSubuhChannel)
        nm.createNotificationChannel(beepChannel)
    }

    fun scheduleAll(context: Context, prefs: UserPreferences) {
        ensureNotificationChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val tz = TimeZone.getTimeZone(prefs.location.timezoneId)

        val todayCal = Calendar.getInstance(tz).apply { timeInMillis = now }
        val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }

        val todaySchedule = PrayerTimeCalculator.calculateDailySchedule(
            year = todayCal.get(Calendar.YEAR),
            month = todayCal.get(Calendar.MONTH) + 1,
            day = todayCal.get(Calendar.DAY_OF_MONTH),
            location = prefs.location,
            method = prefs.calculationMethod,
            isToday = true,
        )
        val tomorrowSchedule = PrayerTimeCalculator.calculateDailySchedule(
            year = tomorrowCal.get(Calendar.YEAR),
            month = tomorrowCal.get(Calendar.MONTH) + 1,
            day = tomorrowCal.get(Calendar.DAY_OF_MONTH),
            location = prefs.location,
            method = prefs.calculationMethod,
            isToday = false,
        )

        PrayerType.entries.forEach { type ->
            val setting = prefs.prayerAlarms[type]
            val intent = Intent(context, PrayerAlarmReceiver::class.java)
            val existingPending = PendingIntent.getBroadcast(
                context,
                type.requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )

            if (setting == null || !setting.enabled) {
                if (existingPending != null) {
                    alarmManager.cancel(existingPending)
                    existingPending.cancel()
                }
                return@forEach
            }

            val todayEntry = todaySchedule.times[type]
            val targetEntry = if (todayEntry != null && todayEntry.epochMillis > now + 5_000L) {
                todayEntry
            } else {
                tomorrowSchedule.times[type]
            } ?: return@forEach

            val fireIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                putExtra(EXTRA_PRAYER_NAME, type.displayName)
                putExtra(EXTRA_PRAYER_ARABIC, type.arabicName)
                putExtra(EXTRA_PRAYER_TIME, targetEntry.formattedTime)
                putExtra(EXTRA_PRAYER_TYPE, type.name)
                putExtra(EXTRA_SOUND_TYPE, setting.soundType.id)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                type.requestCode,
                fireIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }

            try {
                if (canExact) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        targetEntry.epochMillis,
                        pendingIntent,
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        targetEntry.epochMillis,
                        pendingIntent,
                    )
                }
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    targetEntry.epochMillis,
                    pendingIntent,
                )
            }
        }
    }
}
