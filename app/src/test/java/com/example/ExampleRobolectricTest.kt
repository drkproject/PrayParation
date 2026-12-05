package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.PrayerTimeCalculator
import com.example.model.CalculationMethod
import com.example.model.LocationConfig
import com.example.model.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app_name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("PrayParation", appName)
    }

    @Test
    fun `prayer times are strictly ordered for all calculation methods`() {
        val jakarta = LocationConfig(
            name = "Jakarta, Indonesia",
            latitude = -6.2088,
            longitude = 106.8456,
            timezoneId = "Asia/Jakarta",
            isAutoGps = false,
        )

        CalculationMethod.entries.forEach { method ->
            val schedule = PrayerTimeCalculator.calculateDailySchedule(
                year = 2026,
                month = 11,
                day = 30,
                location = jakarta,
                method = method,
                isToday = true,
            )
            val ordered = PrayerType.entries.map { schedule.times[it]!!.epochMillis }
            for (i in 0 until ordered.lastIndex) {
                assertTrue(
                    "Expected ${PrayerType.entries[i]} < ${PrayerType.entries[i + 1]} for $method",
                    ordered[i] < ordered[i + 1],
                )
            }
            assertTrue(schedule.hijriDate.day in 1..30)
            assertTrue(schedule.hijriDate.year >= 1447)
        }
    }

    @Test
    fun `weekly schedule produces 7 consecutive days`() {
        val weekly = PrayerTimeCalculator.calculateWeeklySchedule(
            location = LocationConfig(),
            method = CalculationMethod.KEMENAG_RI,
        )
        assertEquals(7, weekly.size)
        assertTrue(weekly.first().isToday)
        assertTrue(weekly.drop(1).none { it.isToday })
    }

    @Test
    fun `qibla calculator returns accurate bearing and distance for Jakarta`() {
        val qibla = com.example.domain.QiblaCalculator.calculate(-6.2088, 106.8456)
        assertTrue("Expected Jakarta Qibla bearing ~295 deg, was ${qibla.bearingDegrees}", qibla.bearingDegrees in 293f..297f)
        assertTrue("Expected distance ~7900 km, was ${qibla.distanceKm}", qibla.distanceKm in 7800..8100)
    }

    @Test
    fun `uploaded adzan audio resources exist and are non-empty`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val adzan1Bytes = context.resources.openRawResource(R.raw.sound_adzan).use { it.readBytes() }
        val adzan2Bytes = context.resources.openRawResource(R.raw.sound_adzan_2).use { it.readBytes() }
        val subuhBytes = context.resources.openRawResource(R.raw.sound_adzan_subuh).use { it.readBytes() }
        assertTrue("Expected non-empty sound_adzan mp3", adzan1Bytes.size > 100_000)
        assertTrue("Expected non-empty sound_adzan_2 mp3", adzan2Bytes.size > 100_000)
        assertTrue("Expected non-empty sound_adzan_subuh mp3", subuhBytes.size > 100_000)
    }
}
