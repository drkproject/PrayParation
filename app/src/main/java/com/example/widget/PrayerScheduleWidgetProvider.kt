package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.UserPreferences
import com.example.data.UserPreferencesRepository
import com.example.domain.PrayerTimeCalculator
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.PrayerType
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PrayerScheduleWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH_WIDGET,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        updateAllWidgetsBlocking(context.applicationContext)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context.applicationContext).preferencesFlow.first()
                appWidgetIds.forEach { appWidgetId ->
                    val views = buildRemoteViews(context.applicationContext, prefs)
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context.applicationContext).preferencesFlow.first()
                val views = buildRemoteViews(context.applicationContext, prefs)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.prayparation.widget.ACTION_REFRESH_WIDGET"

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                updateAllWidgetsBlocking(appContext)
            }
        }

        suspend fun updateAllWidgetsBlocking(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val componentName = ComponentName(appContext, PrayerScheduleWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(componentName)
            if (ids.isEmpty()) return

            val prefs = UserPreferencesRepository(appContext).preferencesFlow.first()
            ids.forEach { id ->
                val views = buildRemoteViews(appContext, prefs)
                manager.updateAppWidget(id, views)
            }
        }

        internal fun buildRemoteViews(
            context: Context,
            prefs: UserPreferences,
            nowMillis: Long = System.currentTimeMillis(),
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_prayer_schedule)
            val isDark = prefs.themeMode == AppThemeMode.DARK
            val isEn = prefs.language == AppLanguage.ENGLISH

            val tz = TimeZone.getTimeZone(prefs.location.timezoneId)
            val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
            val tomorrowCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }

            val todaySchedule = PrayerTimeCalculator.calculateDailySchedule(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH),
                location = prefs.location,
                method = prefs.calculationMethod,
                isToday = true,
                language = prefs.language,
            )
            val tomorrowSchedule = PrayerTimeCalculator.calculateDailySchedule(
                year = tomorrowCal.get(Calendar.YEAR),
                month = tomorrowCal.get(Calendar.MONTH) + 1,
                day = tomorrowCal.get(Calendar.DAY_OF_MONTH),
                location = prefs.location,
                method = prefs.calculationMethod,
                isToday = false,
                language = prefs.language,
            )

            val upcomingToday = PrayerType.entries.firstOrNull { type ->
                val entry = todaySchedule.times[type]
                entry != null && entry.epochMillis > nowMillis
            }
            val nextEntry = if (upcomingToday != null) {
                todaySchedule.times[upcomingToday]
            } else {
                tomorrowSchedule.times[PrayerType.IMSAK]
            }
            val highlightedType = nextEntry?.type

            // Theme colors matching Pastel & Dark themes in Color.kt
            val primaryColor = Color.parseColor(if (isDark) "#7BC8B2" else "#2D6A5B")
            val textPrimary = Color.parseColor(if (isDark) "#EDF3F1" else "#1F2D2A")
            val textSecondary = Color.parseColor(if (isDark) "#9EB5AF" else "#5A6B66")
            val dividerColor = Color.parseColor(if (isDark) "#2B4146" else "#DFD4C2")
            val activeCellText = Color.parseColor(if (isDark) "#0B251F" else "#FFFFFF")

            views.setInt(
                R.id.widget_root,
                "setBackgroundResource",
                if (isDark) R.drawable.widget_bg_dark else R.drawable.widget_bg_pastel,
            )
            views.setInt(
                R.id.widget_next_pill,
                "setBackgroundResource",
                if (isDark) R.drawable.widget_pill_dark else R.drawable.widget_pill_pastel,
            )
            views.setInt(R.id.widget_divider, "setBackgroundColor", dividerColor)
            views.setInt(R.id.widget_mosque_icon, "setColorFilter", primaryColor)
            views.setInt(R.id.widget_refresh_btn, "setColorFilter", textSecondary)

            val cityShort = prefs.location.name.substringBefore(",").trim().ifBlank { prefs.location.name }
            views.setTextViewText(R.id.widget_location_text, cityShort)
            views.setTextColor(R.id.widget_location_text, textPrimary)

            views.setTextViewText(
                R.id.widget_hijri_text,
                "${todaySchedule.hijriDate.formattedIndonesian} • ${todaySchedule.shortDateLabel}",
            )
            views.setTextColor(R.id.widget_hijri_text, textSecondary)

            val nextLabel = if (nextEntry != null) {
                val prefix = if (isEn) "Next" else "Menuju"
                "$prefix ${nextEntry.type.displayName} • ${nextEntry.formattedTime}"
            } else {
                "PrayParation"
            }
            views.setTextViewText(R.id.widget_next_prayer_text, nextLabel)
            views.setTextColor(R.id.widget_next_prayer_text, primaryColor)

            views.setString(R.id.widget_clock, "setTimeZone", prefs.location.timezoneId)
            views.setTextColor(R.id.widget_clock, textPrimary)

            views.setTextViewText(R.id.widget_method_text, prefs.calculationMethod.shortLabel)
            views.setTextColor(R.id.widget_method_text, textSecondary)

            views.setTextViewText(
                R.id.widget_open_hint,
                if (isEn) "Tap to open" else "Buka aplikasi",
            )
            views.setTextColor(R.id.widget_open_hint, primaryColor)

            val cellMappings = listOf(
                Triple(PrayerType.IMSAK, R.id.widget_cell_imsak, Pair(R.id.widget_label_imsak, R.id.widget_time_imsak)),
                Triple(PrayerType.SUBUH, R.id.widget_cell_subuh, Pair(R.id.widget_label_subuh, R.id.widget_time_subuh)),
                Triple(PrayerType.DHUHA, R.id.widget_cell_dhuha, Pair(R.id.widget_label_dhuha, R.id.widget_time_dhuha)),
                Triple(PrayerType.DHUHUR, R.id.widget_cell_dhuhur, Pair(R.id.widget_label_dhuhur, R.id.widget_time_dhuhur)),
                Triple(PrayerType.ASHAR, R.id.widget_cell_ashar, Pair(R.id.widget_label_ashar, R.id.widget_time_ashar)),
                Triple(PrayerType.MAGHRIB, R.id.widget_cell_maghrib, Pair(R.id.widget_label_maghrib, R.id.widget_time_maghrib)),
                Triple(PrayerType.ISYA, R.id.widget_cell_isya, Pair(R.id.widget_label_isya, R.id.widget_time_isya)),
            )

            cellMappings.forEach { (type, cellId, textIds) ->
                val (labelId, timeId) = textIds
                val entry = todaySchedule.times[type]
                val isActive = type == highlightedType

                views.setTextViewText(labelId, type.displayName)
                views.setTextViewText(timeId, entry?.formattedTime ?: "--:--")

                val cellBg = when {
                    isActive && isDark -> R.drawable.widget_slot_active_dark
                    isActive && !isDark -> R.drawable.widget_slot_active_pastel
                    !isActive && isDark -> R.drawable.widget_slot_idle_dark
                    else -> R.drawable.widget_slot_idle_pastel
                }
                views.setInt(cellId, "setBackgroundResource", cellBg)
                views.setTextColor(labelId, if (isActive) activeCellText else textSecondary)
                views.setTextColor(timeId, if (isActive) activeCellText else textPrimary)
            }

            // Tap root to open MainActivity
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                8001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPending)

            // Tap refresh button to update widget immediately
            val refreshIntent = Intent(context, PrayerScheduleWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                8002,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

            return views
        }
    }
}
