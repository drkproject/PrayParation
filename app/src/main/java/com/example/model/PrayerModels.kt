package com.example.model

enum class PrayerType(
    val displayName: String,
    val arabicName: String,
    val requestCode: Int,
) {
    IMSAK("Imsak", "الإمساك", 1001),
    SUBUH("Subuh", "الفجر", 1002),
    DHUHA("Dhuha", "الضحى", 1003),
    DHUHUR("Dhuhur", "الظهر", 1004),
    ASHAR("Ashar", "العصر", 1005),
    MAGHRIB("Maghrib", "المغرب", 1006),
    ISYA("Isya", "العشاء", 1007),
}

enum class CalculationMethod(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val description: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaMinutesAfterMaghrib: Int?,
    val ihtiyatMinutes: Int,
) {
    KEMENAG_RI(
        id = "kemenag_ri",
        displayName = "Kementerian Agama Republik Indonesia",
        shortLabel = "Kemenag RI",
        description = "Subuh 20° • Isya 18° • Ihtiyat +2 menit",
        fajrAngle = 20.0,
        ishaAngle = 18.0,
        ishaMinutesAfterMaghrib = null,
        ihtiyatMinutes = 2,
    ),
    MWL(
        id = "mwl",
        displayName = "Muslim World League (MWL)",
        shortLabel = "MWL",
        description = "Subuh 18° • Isya 17°",
        fajrAngle = 18.0,
        ishaAngle = 17.0,
        ishaMinutesAfterMaghrib = null,
        ihtiyatMinutes = 0,
    ),
    ISNA(
        id = "isna",
        displayName = "Islamic Society of North America (ISNA)",
        shortLabel = "ISNA",
        description = "Subuh 15° • Isya 15°",
        fajrAngle = 15.0,
        ishaAngle = 15.0,
        ishaMinutesAfterMaghrib = null,
        ihtiyatMinutes = 0,
    ),
    UMM_AL_QURA(
        id = "umm_al_qura",
        displayName = "Umm Al-Qura University, Mekkah",
        shortLabel = "Umm Al-Qura",
        description = "Subuh 18.5° • Isya 90 menit setelah Maghrib",
        fajrAngle = 18.5,
        ishaAngle = null,
        ishaMinutesAfterMaghrib = 90,
        ihtiyatMinutes = 0,
    );

    companion object {
        fun fromId(id: String?): CalculationMethod =
            entries.find { it.id == id } ?: KEMENAG_RI
    }
}

enum class AppThemeMode(val id: String, val displayName: String) {
    PASTEL("pastel", "Tema Pastel"),
    DARK("dark", "Tema Gelap (Dark)");

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.find { it.id == id } ?: PASTEL
    }
}

enum class AppLanguage(val id: String, val displayName: String) {
    INDONESIAN("id", "Bahasa Indonesia"),
    ENGLISH("en", "English");

    companion object {
        fun fromId(id: String?): AppLanguage =
            entries.find { it.id == id } ?: INDONESIAN
    }
}

enum class AlarmSoundType(val id: String, val displayName: String) {
    BEEP("beep", "Beep"),
    ADZAN_1("adzan_1", "Adzan 1"),
    ADZAN_2("adzan_2", "Adzan 2"),
    ADZAN_SUBUH("adzan_subuh", "Adzan Subuh");

    companion object {
        fun fromId(id: String?): AlarmSoundType = when (id) {
            "adzan", "adzan_1" -> ADZAN_1
            "adzan_2" -> ADZAN_2
            "adzan_subuh" -> ADZAN_SUBUH
            "beep" -> BEEP
            else -> ADZAN_1
        }

        fun optionsFor(prayerType: PrayerType): List<AlarmSoundType> =
            if (prayerType == PrayerType.SUBUH) {
                listOf(ADZAN_SUBUH, BEEP)
            } else {
                listOf(ADZAN_1, ADZAN_2, BEEP)
            }
    }
}

data class PrayerAlarmSetting(
    val enabled: Boolean = true,
    val soundType: AlarmSoundType = AlarmSoundType.ADZAN_1,
)

data class LocationConfig(
    val name: String = "Jakarta, Indonesia",
    val latitude: Double = -6.2088,
    val longitude: Double = 106.8456,
    val timezoneId: String = "Asia/Jakarta",
    val isAutoGps: Boolean = false,
)

data class CityPreset(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String,
) {
    val fullName: String get() = "$name, $country"
}

data class HijriDateInfo(
    val day: Int,
    val monthNumber: Int,
    val monthName: String,
    val monthArabic: String,
    val year: Int,
    val moonPhaseName: String,
    val illuminationFraction: Float,
    val isWaxing: Boolean,
) {
    val formattedIndonesian: String
        get() = "$day $monthName $year H"
}

data class PrayerTimeEntry(
    val type: PrayerType,
    val hour: Int,
    val minute: Int,
    val epochMillis: Long,
) {
    val formattedTime: String
        get() = "%02d:%02d".format(hour, minute)
}

data class DailyPrayerSchedule(
    val dateMillis: Long,
    val dayName: String,
    val shortDayName: String,
    val gregorianLabel: String,
    val shortDateLabel: String,
    val hijriDate: HijriDateInfo,
    val times: Map<PrayerType, PrayerTimeEntry>,
    val isToday: Boolean = false,
)
