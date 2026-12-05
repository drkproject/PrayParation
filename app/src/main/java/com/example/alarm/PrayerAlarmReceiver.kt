package com.example.alarm

import android.Manifest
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
import com.example.data.UserPreferencesRepository
import com.example.model.AlarmSoundType
import com.example.model.PrayerType
import com.example.widget.PrayerScheduleWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "Sholat"
        val prayerArabic = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ARABIC) ?: ""
        val prayerTime = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME) ?: ""
        val prayerTypeName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE)
        val soundType = AlarmSoundType.fromId(intent.getStringExtra(PrayerAlarmScheduler.EXTRA_SOUND_TYPE))
        val isSubuh = prayerTypeName == PrayerType.SUBUH.name

        PrayerAlarmScheduler.ensureNotificationChannels(context)

        val channelId = when {
            soundType == AlarmSoundType.BEEP -> PrayerAlarmScheduler.CHANNEL_BEEP
            isSubuh || soundType == AlarmSoundType.ADZAN_SUBUH -> PrayerAlarmScheduler.CHANNEL_ADZAN_SUBUH
            soundType == AlarmSoundType.ADZAN_2 -> PrayerAlarmScheduler.CHANNEL_ADZAN_2
            else -> PrayerAlarmScheduler.CHANNEL_ADZAN_1
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPending = PendingIntent.getActivity(
            context,
            0,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(context, StopPrayerAudioReceiver::class.java)
        val stopPending = PendingIntent.getBroadcast(
            context,
            9001,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (canNotify) {
            val title = "Waktunya $prayerName ($prayerTime)"
            val body = if (prayerArabic.isNotBlank()) {
                "$prayerArabic • Mari menunaikan sholat $prayerName (${soundType.displayName})"
            } else {
                "Mari menunaikan sholat $prayerName (${soundType.displayName})"
            }

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_mosque_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(tapPending)
                .setDeleteIntent(stopPending)
                .addAction(0, "Hentikan Suara", stopPending)
                .build()

            NotificationManagerCompat.from(context).notify(
                prayerName.hashCode(),
                notification,
            )
        }

        // Also start MediaPlayer playback so full Adzan audio is clearly audible on media stream
        PrayerAudioPlayer.playAlarm(context, soundType, isSubuh = isSubuh)

        // Reschedule upcoming alarms
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = UserPreferencesRepository(context.applicationContext)
                val prefs = repo.preferencesFlow.first()
                PrayerAlarmScheduler.scheduleAll(context.applicationContext, prefs)
                PrayerScheduleWidgetProvider.updateAllWidgetsBlocking(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class StopPrayerAudioReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PrayerAudioPlayer.stop(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = UserPreferencesRepository(context.applicationContext)
                val prefs = repo.preferencesFlow.first()
                PrayerAlarmScheduler.scheduleAll(context.applicationContext, prefs)
                PrayerScheduleWidgetProvider.updateAllWidgetsBlocking(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
