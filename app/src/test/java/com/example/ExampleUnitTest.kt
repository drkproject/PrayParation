package com.example

import com.example.domain.QiblaCalculator
import com.example.model.AlarmSoundType
import com.example.model.AppLanguage
import com.example.model.PrayerType
import com.example.ui.EnglishStrings
import com.example.ui.IndonesianStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun qibla_bearing_and_distance_for_jakarta() {
        val qibla = QiblaCalculator.calculate(-6.2088, 106.8456)
        assertTrue(
            "Expected Jakarta Qibla bearing ~295 deg, was ${qibla.bearingDegrees}",
            qibla.bearingDegrees in 293f..297f
        )
        assertTrue(
            "Expected distance ~7900 km, was ${qibla.distanceKm}",
            qibla.distanceKm in 7800..8100
        )
        assertEquals("Barat Laut", qibla.cardinalLabel(AppLanguage.INDONESIAN))
        assertEquals("Northwest", qibla.cardinalLabel(AppLanguage.ENGLISH))
    }

    @Test
    fun alarm_sound_options_enforce_subuh_dedicated_and_selectable_others() {
        assertEquals(
            listOf(AlarmSoundType.ADZAN_SUBUH, AlarmSoundType.BEEP),
            AlarmSoundType.optionsFor(PrayerType.SUBUH)
        )
        assertEquals(
            listOf(AlarmSoundType.ADZAN_1, AlarmSoundType.ADZAN_2, AlarmSoundType.BEEP),
            AlarmSoundType.optionsFor(PrayerType.DHUHUR)
        )
        assertEquals(AlarmSoundType.ADZAN_1, AlarmSoundType.fromId("adzan"))
        assertEquals(AlarmSoundType.ADZAN_2, AlarmSoundType.fromId("adzan_2"))
        assertEquals(AlarmSoundType.ADZAN_SUBUH, AlarmSoundType.fromId("adzan_subuh"))
    }

    @Test
    fun app_version_is_1_5_with_changelog() {
        assertTrue(IndonesianStrings.appVersionText.contains("1.5"))
        assertTrue(EnglishStrings.appVersionText.contains("1.5"))
        assertTrue(IndonesianStrings.changelogItems.size >= 3)
        assertTrue(EnglishStrings.changelogItems.size >= 3)
        assertTrue(IndonesianStrings.viewChangelogBtn.isNotBlank())
        assertTrue(IndonesianStrings.addWidgetBtn.isNotBlank())
    }

    @Test
    fun application_id_is_com_prayparation() {
        assertEquals("com.prayparation", BuildConfig.APPLICATION_ID)
    }
}
