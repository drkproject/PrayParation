package com.example.domain

import com.example.model.AppLanguage
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class QiblaInfo(
    val bearingDegrees: Float,
    val distanceKm: Int,
) {
    fun cardinalLabel(language: AppLanguage): String {
        val dirsId = arrayOf("Utara", "Timur Laut", "Timur", "Tenggara", "Selatan", "Barat Daya", "Barat", "Barat Laut")
        val dirsEn = arrayOf("North", "Northeast", "East", "Southeast", "South", "Southwest", "West", "Northwest")
        val idx = (((bearingDegrees + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
        return if (language == AppLanguage.ENGLISH) dirsEn[idx] else dirsId[idx]
    }
}

object QiblaCalculator {
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LNG = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    fun calculate(latitude: Double, longitude: Double): QiblaInfo {
        val lat1 = Math.toRadians(latitude)
        val lng1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lng2 = Math.toRadians(KAABA_LNG)

        val dLng = lng2 - lng1
        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        val bearingRad = atan2(y, x)
        val bearingDeg = ((Math.toDegrees(bearingRad) + 360.0) % 360.0).toFloat()

        // Haversine great-circle distance
        val dLat = lat2 - lat1
        val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        val distanceKm = (EARTH_RADIUS_KM * c).toInt()

        return QiblaInfo(
            bearingDegrees = bearingDeg,
            distanceKm = distanceKm,
        )
    }
}
