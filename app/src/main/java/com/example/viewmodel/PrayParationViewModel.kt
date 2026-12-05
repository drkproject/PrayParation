package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.PrayerAlarmScheduler
import com.example.alarm.PrayerAudioPlayer
import com.example.alarm.PreviewAudioOption
import com.example.data.UserPreferences
import com.example.data.UserPreferencesRepository
import com.example.domain.PrayerTimeCalculator
import com.example.domain.QiblaCalculator
import com.example.domain.QiblaInfo
import com.example.location.LocationDetector
import com.example.location.LocationResult
import com.example.model.AlarmSoundType
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.CalculationMethod
import com.example.model.CityPreset
import com.example.model.DailyPrayerSchedule
import com.example.model.LocationConfig
import com.example.model.PrayerType
import com.example.ui.stringsFor
import com.example.widget.PrayerScheduleWidgetProvider
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NextPrayerInfo(
    val nextPrayer: PrayerType,
    val nextPrayerTime: String,
    val countdownLabel: String,
    val activeWindowLabel: String,
)

data class PrayParationUiState(
    val preferences: UserPreferences = UserPreferences(),
    val currentClockFormatted: String = "00:00:00",
    val todaySchedule: DailyPrayerSchedule? = null,
    val weeklySchedule: List<DailyPrayerSchedule> = emptyList(),
    val nextPrayerInfo: NextPrayerInfo? = null,
    val qiblaInfo: QiblaInfo = QiblaCalculator.calculate(-6.2088, 106.8456),
    val isDetectingLocation: Boolean = false,
    val locationStatusMessage: String? = null,
    val activePreviewOption: PreviewAudioOption? = null,
)

class PrayParationViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = UserPreferencesRepository(application)
    private val locationDetector = LocationDetector(application)

    private val isDetectingLocation = MutableStateFlow(false)
    private val locationStatusMessage = MutableStateFlow<String?>(null)

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }

    init {
        viewModelScope.launch {
            repo.preferencesFlow.collect { prefs ->
                PrayerAlarmScheduler.scheduleAll(getApplication(), prefs)
                PrayerScheduleWidgetProvider.updateAllWidgets(getApplication())
            }
        }
    }

    val uiState: StateFlow<PrayParationUiState> = combine(
        repo.preferencesFlow,
        tickerFlow,
        isDetectingLocation,
        locationStatusMessage,
        PrayerAudioPlayer.activeOption,
    ) { prefs, nowMillis, detecting, statusMsg, activePreview ->
        val tz = TimeZone.getTimeZone(prefs.location.timezoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }

        val clockFormatted = "%02d:%02d:%02d".format(
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            cal.get(Calendar.SECOND),
        )

        val weekly = PrayerTimeCalculator.calculateWeeklySchedule(
            location = prefs.location,
            method = prefs.calculationMethod,
            startMillis = nowMillis,
            language = prefs.language,
        )
        val today = weekly.firstOrNull()
        val tomorrow = weekly.getOrNull(1)

        val nextInfo = if (today != null) {
            computeNextPrayer(nowMillis, today, tomorrow, prefs.language)
        } else {
            null
        }

        val qibla = QiblaCalculator.calculate(
            latitude = prefs.location.latitude,
            longitude = prefs.location.longitude,
        )

        PrayParationUiState(
            preferences = prefs,
            currentClockFormatted = clockFormatted,
            todaySchedule = today,
            weeklySchedule = weekly,
            nextPrayerInfo = nextInfo,
            qiblaInfo = qibla,
            isDetectingLocation = detecting,
            locationStatusMessage = statusMsg,
            activePreviewOption = activePreview,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PrayParationUiState(),
    )

    private fun computeNextPrayer(
        nowMillis: Long,
        today: DailyPrayerSchedule,
        tomorrow: DailyPrayerSchedule?,
        language: AppLanguage,
    ): NextPrayerInfo {
        val ordered = PrayerType.entries
        val upcomingToday = ordered.firstOrNull { type ->
            val entry = today.times[type]
            entry != null && entry.epochMillis > nowMillis
        }

        val targetEntry = if (upcomingToday != null) {
            today.times[upcomingToday]!!
        } else {
            tomorrow?.times?.get(PrayerType.IMSAK) ?: today.times[PrayerType.IMSAK]!!
        }

        val currentWindow = ordered.lastOrNull { type ->
            val entry = today.times[type]
            entry != null && entry.epochMillis <= nowMillis
        }
        val strings = stringsFor(language)
        val activeLabel = if (currentWindow != null) {
            strings.activeWindowFormat(currentWindow.displayName)
        } else {
            strings.beforeFajrWindow
        }

        val diffMillis = (targetEntry.epochMillis - nowMillis).coerceAtLeast(0L)
        val totalSeconds = diffMillis / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L

        val countdown = if (language == AppLanguage.ENGLISH) {
            when {
                hours > 0 -> "$hours hr $minutes min left"
                minutes > 0 -> "$minutes min $seconds sec left"
                else -> "$seconds sec left"
            }
        } else {
            when {
                hours > 0 -> "$hours jam $minutes menit lagi"
                minutes > 0 -> "$minutes menit $seconds detik lagi"
                else -> "$seconds detik lagi"
            }
        }

        return NextPrayerInfo(
            nextPrayer = targetEntry.type,
            nextPrayerTime = targetEntry.formattedTime,
            countdownLabel = countdown,
            activeWindowLabel = activeLabel,
        )
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repo.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repo.setLanguage(language) }
    }

    fun setCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch { repo.setCalculationMethod(method) }
    }

    fun togglePrayerAlarm(type: PrayerType, enabled: Boolean) {
        viewModelScope.launch { repo.setPrayerAlarmEnabled(type, enabled) }
    }

    fun setPrayerAlarmSound(type: PrayerType, soundType: AlarmSoundType) {
        viewModelScope.launch { repo.setPrayerAlarmSound(type, soundType) }
    }

    fun toggleSoundPreview(option: PreviewAudioOption) {
        if (PrayerAudioPlayer.activeOption.value == option) {
            PrayerAudioPlayer.stop(getApplication())
        } else {
            PrayerAudioPlayer.playPreview(getApplication(), option)
        }
    }

    fun detectLocationByGps() {
        viewModelScope.launch {
            isDetectingLocation.value = true
            locationStatusMessage.value = null
            when (val result = locationDetector.detectCurrentLocation()) {
                is LocationResult.Success -> {
                    repo.setLocation(result.location)
                    val isEn = uiState.value.preferences.language == AppLanguage.ENGLISH
                    locationStatusMessage.value = if (isEn) {
                        "GPS location updated: ${result.location.name}"
                    } else {
                        "Lokasi GPS diperbarui: ${result.location.name}"
                    }
                }
                is LocationResult.Error -> {
                    locationStatusMessage.value = result.message
                }
            }
            isDetectingLocation.value = false
        }
    }

    fun selectPresetCity(city: CityPreset) {
        viewModelScope.launch {
            repo.setLocation(
                LocationConfig(
                    name = city.fullName,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    timezoneId = city.timezoneId,
                    isAutoGps = false,
                )
            )
            val isEn = uiState.value.preferences.language == AppLanguage.ENGLISH
            locationStatusMessage.value = if (isEn) {
                "Location set to ${city.fullName}"
            } else {
                "Lokasi diatur ke ${city.fullName}"
            }
        }
    }

    fun searchAndSetManualCity(cityQuery: String) {
        viewModelScope.launch {
            isDetectingLocation.value = true
            val found = locationDetector.searchCityByName(cityQuery)
            val isEn = uiState.value.preferences.language == AppLanguage.ENGLISH
            if (found != null) {
                repo.setLocation(found)
                locationStatusMessage.value = if (isEn) {
                    "Manual location found: ${found.name}"
                } else {
                    "Lokasi manual ditemukan: ${found.name}"
                }
            } else {
                locationStatusMessage.value = if (isEn) {
                    "City \"$cityQuery\" not found. Try selecting from the list or entering coordinates."
                } else {
                    "Kota \"$cityQuery\" tidak ditemukan. Coba pilih dari daftar atau masukkan koordinat."
                }
            }
            isDetectingLocation.value = false
        }
    }

    fun setManualCoordinates(name: String, lat: Double, lng: Double, timezoneId: String) {
        viewModelScope.launch {
            repo.setLocation(
                LocationConfig(
                    name = name.ifBlank { "Custom Location" },
                    latitude = lat.coerceIn(-90.0, 90.0),
                    longitude = lng.coerceIn(-180.0, 180.0),
                    timezoneId = timezoneId.ifBlank { TimeZone.getDefault().id },
                    isAutoGps = false,
                )
            )
            val isEn = uiState.value.preferences.language == AppLanguage.ENGLISH
            locationStatusMessage.value = if (isEn) {
                "Manual coordinates saved"
            } else {
                "Koordinat manual disimpan"
            }
        }
    }

    fun setLocationStatusMessage(msg: String?) {
        locationStatusMessage.value = msg
    }

    fun setQiblaManualOffset(offsetDegrees: Float) {
        viewModelScope.launch { repo.setQiblaManualOffset(offsetDegrees) }
    }

    override fun onCleared() {
        super.onCleared()
        PrayerAudioPlayer.stop()
    }
}
