package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AlarmSoundType
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.CalculationMethod
import com.example.model.LocationConfig
import com.example.model.PrayerAlarmSetting
import com.example.model.PrayerType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "prayparation_prefs")

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.PASTEL,
    val language: AppLanguage = AppLanguage.INDONESIAN,
    val calculationMethod: CalculationMethod = CalculationMethod.KEMENAG_RI,
    val location: LocationConfig = LocationConfig(),
    val qiblaManualOffsetDegrees: Float = 0f,
    val prayerAlarms: Map<PrayerType, PrayerAlarmSetting> = PrayerType.entries.associateWith {
        PrayerAlarmSetting(
            enabled = it != PrayerType.IMSAK && it != PrayerType.DHUHA,
            soundType = when (it) {
                PrayerType.IMSAK, PrayerType.DHUHA -> AlarmSoundType.BEEP
                PrayerType.SUBUH -> AlarmSoundType.ADZAN_SUBUH
                else -> AlarmSoundType.ADZAN_1
            },
        )
    },
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val CALCULATION_METHOD = stringPreferencesKey("calculation_method")
        val LOCATION_NAME = stringPreferencesKey("location_name")
        val LOCATION_LAT = doublePreferencesKey("location_lat")
        val LOCATION_LNG = doublePreferencesKey("location_lng")
        val LOCATION_TZ = stringPreferencesKey("location_tz")
        val LOCATION_AUTO_GPS = booleanPreferencesKey("location_auto_gps")
        val QIBLA_MANUAL_OFFSET = floatPreferencesKey("qibla_manual_offset_deg")

        fun alarmEnabled(type: PrayerType) = booleanPreferencesKey("alarm_enabled_${type.name}")
        fun alarmSound(type: PrayerType) = stringPreferencesKey("alarm_sound_${type.name}")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val defaultAlarms = UserPreferences().prayerAlarms
        val alarms = PrayerType.entries.associateWith { type ->
            val fallback = defaultAlarms[type] ?: PrayerAlarmSetting()
            val rawSoundId = prefs[Keys.alarmSound(type)]
            val resolvedSound = if (rawSoundId != null) {
                val parsed = AlarmSoundType.fromId(rawSoundId)
                when {
                    type == PrayerType.SUBUH && parsed != AlarmSoundType.BEEP -> AlarmSoundType.ADZAN_SUBUH
                    type != PrayerType.SUBUH && parsed == AlarmSoundType.ADZAN_SUBUH -> AlarmSoundType.ADZAN_1
                    else -> parsed
                }
            } else {
                fallback.soundType
            }
            PrayerAlarmSetting(
                enabled = prefs[Keys.alarmEnabled(type)] ?: fallback.enabled,
                soundType = resolvedSound,
            )
        }

        UserPreferences(
            themeMode = AppThemeMode.fromId(prefs[Keys.THEME_MODE]),
            language = AppLanguage.fromId(prefs[Keys.APP_LANGUAGE]),
            calculationMethod = CalculationMethod.fromId(prefs[Keys.CALCULATION_METHOD]),
            location = LocationConfig(
                name = prefs[Keys.LOCATION_NAME] ?: "Jakarta, Indonesia",
                latitude = prefs[Keys.LOCATION_LAT] ?: -6.2088,
                longitude = prefs[Keys.LOCATION_LNG] ?: 106.8456,
                timezoneId = prefs[Keys.LOCATION_TZ] ?: "Asia/Jakarta",
                isAutoGps = prefs[Keys.LOCATION_AUTO_GPS] ?: false,
            ),
            qiblaManualOffsetDegrees = prefs[Keys.QIBLA_MANUAL_OFFSET] ?: 0f,
            prayerAlarms = alarms,
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.id
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.id
        }
    }

    suspend fun setCalculationMethod(method: CalculationMethod) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CALCULATION_METHOD] = method.id
        }
    }

    suspend fun setLocation(location: LocationConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LOCATION_NAME] = location.name
            prefs[Keys.LOCATION_LAT] = location.latitude
            prefs[Keys.LOCATION_LNG] = location.longitude
            prefs[Keys.LOCATION_TZ] = location.timezoneId
            prefs[Keys.LOCATION_AUTO_GPS] = location.isAutoGps
        }
    }

    suspend fun setQiblaManualOffset(offsetDegrees: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QIBLA_MANUAL_OFFSET] = offsetDegrees.coerceIn(-180f, 180f)
        }
    }

    suspend fun setPrayerAlarmEnabled(type: PrayerType, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.alarmEnabled(type)] = enabled
        }
    }

    suspend fun setPrayerAlarmSound(type: PrayerType, soundType: AlarmSoundType) {
        context.dataStore.edit { prefs ->
            prefs[Keys.alarmSound(type)] = soundType.id
        }
    }
}
