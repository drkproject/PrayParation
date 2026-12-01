package com.example.domain

import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import com.example.model.AppLanguage
import com.example.model.CalculationMethod
import com.example.model.DailyPrayerSchedule
import com.example.model.HijriDateInfo
import com.example.model.LocationConfig
import com.example.model.PrayerTimeEntry
import com.example.model.PrayerType
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

object PrayerTimeCalculator {

    private val indonesianDays = arrayOf(
        "Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"
    )
    private val englishDays = arrayOf(
        "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    )
    private val shortIndonesianDays = arrayOf(
        "Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"
    )
    private val shortEnglishDays = arrayOf(
        "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    )
    private val indonesianMonths = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    private val englishMonths = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val shortIndonesianMonths = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )
    private val shortEnglishMonths = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private val hijriMonthNames = arrayOf(
        "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir",
        "Jumadil Awal", "Jumadil Akhir", "Rajab", "Sya'ban",
        "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah"
    )
    private val hijriMonthEnglish = arrayOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )
    private val hijriMonthArabic = arrayOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    fun calculateDailySchedule(
        year: Int,
        month: Int, // 1..12
        day: Int,   // 1..31
        location: LocationConfig,
        method: CalculationMethod,
        isToday: Boolean = false,
        language: AppLanguage = AppLanguage.INDONESIAN,
    ): DailyPrayerSchedule {
        val tz = TimeZone.getTimeZone(location.timezoneId)
        val cal = Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val tzOffsetHours = tz.getOffset(cal.timeInMillis) / 3600000.0
        val jd = julianDate(year, month, day) - location.longitude / (15.0 * 24.0)

        val (declination, eqTime) = sunPosition(jd)
        val lat = location.latitude

        val dhuhrBase = 12.0 + tzOffsetHours - location.longitude / 15.0 - eqTime

        val sunriseHour = dhuhrBase - hourAngle(lat, declination, -0.8333) / 15.0
        val sunsetHour = dhuhrBase + hourAngle(lat, declination, -0.8333) / 15.0
        val fajrHour = dhuhrBase - hourAngle(lat, declination, -method.fajrAngle) / 15.0
        val dhuhaHour = dhuhrBase - hourAngle(lat, declination, 4.5) / 15.0
        val asrHour = dhuhrBase + asrHourAngle(lat, declination, shadowFactor = 1.0) / 15.0
        val maghribHour = sunsetHour

        val hijri = calculateHijriDate(cal.timeInMillis, language)

        val ishaHour = if (method.ishaMinutesAfterMaghrib != null) {
            val extraMinutes = if (method == CalculationMethod.UMM_AL_QURA && hijri.monthNumber == 9) {
                120.0
            } else {
                method.ishaMinutesAfterMaghrib.toDouble()
            }
            maghribHour + extraMinutes / 60.0
        } else {
            val angle = method.ishaAngle ?: 17.0
            dhuhrBase + hourAngle(lat, declination, -angle) / 15.0
        }

        val ihtiyatHours = method.ihtiyatMinutes / 60.0
        val subuhFinal = fajrHour + ihtiyatHours
        val imsakFinal = subuhFinal - (10.0 / 60.0)
        val dhuhaFinal = maxOf(dhuhaHour, sunriseHour + 15.0 / 60.0)
        val dhuhurFinal = dhuhrBase + ihtiyatHours
        val asharFinal = asrHour + ihtiyatHours
        val maghribFinal = maghribHour + ihtiyatHours
        val isyaFinal = ishaHour + (if (method.ishaMinutesAfterMaghrib == null) ihtiyatHours else 0.0)

        fun buildEntry(type: PrayerType, fractionalHours: Double): PrayerTimeEntry {
            val normalized = ((fractionalHours % 24.0) + 24.0) % 24.0
            var totalMinutes = (normalized * 60.0).roundToInt()
            if (totalMinutes >= 24 * 60) totalMinutes -= 24 * 60
            val h = totalMinutes / 60
            val m = totalMinutes % 60
            val entryCal = Calendar.getInstance(tz).apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month - 1)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return PrayerTimeEntry(type = type, hour = h, minute = m, epochMillis = entryCal.timeInMillis)
        }

        val times = linkedMapOf(
            PrayerType.IMSAK to buildEntry(PrayerType.IMSAK, imsakFinal),
            PrayerType.SUBUH to buildEntry(PrayerType.SUBUH, subuhFinal),
            PrayerType.DHUHA to buildEntry(PrayerType.DHUHA, dhuhaFinal),
            PrayerType.DHUHUR to buildEntry(PrayerType.DHUHUR, dhuhurFinal),
            PrayerType.ASHAR to buildEntry(PrayerType.ASHAR, asharFinal),
            PrayerType.MAGHRIB to buildEntry(PrayerType.MAGHRIB, maghribFinal),
            PrayerType.ISYA to buildEntry(PrayerType.ISYA, isyaFinal),
        )

        val dowIndex = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
        val monthIdx = (month - 1).coerceIn(0, 11)
        val isEn = language == AppLanguage.ENGLISH
        val dayName = if (isEn) englishDays[dowIndex] else indonesianDays[dowIndex]
        val shortDayName = if (isEn) shortEnglishDays[dowIndex] else shortIndonesianDays[dowIndex]
        val monthName = if (isEn) englishMonths[monthIdx] else indonesianMonths[monthIdx]
        val shortMonthName = if (isEn) shortEnglishMonths[monthIdx] else shortIndonesianMonths[monthIdx]

        return DailyPrayerSchedule(
            dateMillis = cal.timeInMillis,
            dayName = dayName,
            shortDayName = shortDayName,
            gregorianLabel = "$dayName, $day $monthName $year",
            shortDateLabel = "$day $shortMonthName",
            hijriDate = hijri,
            times = times,
            isToday = isToday,
        )
    }

    fun calculateWeeklySchedule(
        location: LocationConfig,
        method: CalculationMethod,
        startMillis: Long = System.currentTimeMillis(),
        language: AppLanguage = AppLanguage.INDONESIAN,
    ): List<DailyPrayerSchedule> {
        val tz = TimeZone.getTimeZone(location.timezoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = startMillis }
        return (0 until 7).map { offset ->
            val dayCal = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            calculateDailySchedule(
                year = dayCal.get(Calendar.YEAR),
                month = dayCal.get(Calendar.MONTH) + 1,
                day = dayCal.get(Calendar.DAY_OF_MONTH),
                location = location,
                method = method,
                isToday = offset == 0,
                language = language,
            )
        }
    }

    fun calculateHijriDate(
        timeMillis: Long,
        language: AppLanguage = AppLanguage.INDONESIAN,
    ): HijriDateInfo {
        val islamic = IslamicCalendar(ULocale("en@calendar=islamic-umalqura")).apply {
            timeInMillis = timeMillis
        }
        val day = islamic.get(IslamicCalendar.DAY_OF_MONTH).coerceIn(1, 30)
        val monthIdx = islamic.get(IslamicCalendar.MONTH).coerceIn(0, 11)
        val year = islamic.get(IslamicCalendar.YEAR)

        val lunarAge = day.toFloat()
        val phaseAngle = (lunarAge / 29.53f) * (2f * PI.toFloat())
        val illumination = ((1f - cos(phaseAngle)) / 2f).coerceIn(0f, 1f)
        val isWaxing = day <= 15

        val isEn = language == AppLanguage.ENGLISH
        val phaseName = when (day) {
            1, 29, 30 -> if (isEn) "New Moon (Hilal)" else "Bulan Baru (Hilal)"
            in 2..6 -> if (isEn) "Waxing Crescent" else "Bulan Sabit Awal"
            in 7..9 -> if (isEn) "First Quarter" else "Perbani Awal"
            in 10..13 -> if (isEn) "Waxing Gibbous" else "Cembung Awal"
            in 14..16 -> if (isEn) "Full Moon" else "Bulan Purnama"
            in 17..20 -> if (isEn) "Waning Gibbous" else "Cembung Akhir"
            in 21..23 -> if (isEn) "Last Quarter" else "Perbani Akhir"
            else -> if (isEn) "Waning Crescent" else "Bulan Sabit Akhir"
        }

        val monthName = if (isEn) hijriMonthEnglish[monthIdx] else hijriMonthNames[monthIdx]

        return HijriDateInfo(
            day = day,
            monthNumber = monthIdx + 1,
            monthName = monthName,
            monthArabic = hijriMonthArabic[monthIdx],
            year = year,
            moonPhaseName = phaseName,
            illuminationFraction = illumination,
            isWaxing = isWaxing,
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2.0 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val eqTime = q / 15.0 - fixHour(ra)
        val decl = darcsin(dsin(e) * dsin(l))
        return decl to eqTime
    }

    private fun hourAngle(lat: Double, decl: Double, altitudeDeg: Double): Double {
        val cosH = (dsin(altitudeDeg) - dsin(lat) * dsin(decl)) / (dcos(lat) * dcos(decl))
        return darccos(cosH.coerceIn(-1.0, 1.0))
    }

    private fun asrHourAngle(lat: Double, decl: Double, shadowFactor: Double): Double {
        val angle = darccot(shadowFactor + dtan(abs(lat - decl)))
        return hourAngle(lat, decl, angle)
    }

    private fun dsin(d: Double) = sin(Math.toRadians(d))
    private fun dcos(d: Double) = cos(Math.toRadians(d))
    private fun dtan(d: Double) = tan(Math.toRadians(d))
    private fun darcsin(x: Double) = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun darccos(x: Double) = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun darctan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
    private fun darccot(x: Double) = Math.toDegrees(atan(1.0 / x))

    private fun fixAngle(a: Double): Double {
        val r = a - 360.0 * floor(a / 360.0)
        return if (r < 0) r + 360.0 else r
    }

    private fun fixHour(a: Double): Double {
        val r = a - 24.0 * floor(a / 24.0)
        return if (r < 0) r + 24.0 else r
    }
}
