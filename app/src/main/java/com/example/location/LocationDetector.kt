package com.example.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import com.example.model.LocationConfig
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

sealed interface LocationResult {
    data class Success(val location: LocationConfig) : LocationResult
    data class Error(val message: String) : LocationResult
}

class LocationDetector(private val context: Context) {

    @SuppressLint("MissingPermission")
    suspend fun detectCurrentLocation(): LocationResult {
        val androidLocation = getFusedLocation() ?: getSystemLastKnownLocation()
            ?: return LocationResult.Error(
                "Tidak dapat memperoleh koordinat GPS saat ini. Pastikan GPS aktif atau pilih lokasi manual."
            )

        val lat = androidLocation.latitude
        val lng = androidLocation.longitude
        val resolvedName = reverseGeocodeName(lat, lng)
            ?: "Lokasi GPS (%.2f, %.2f)".format(lat, lng)

        return LocationResult.Success(
            LocationConfig(
                name = resolvedName,
                latitude = lat,
                longitude = lng,
                timezoneId = TimeZone.getDefault().id,
                isAutoGps = true,
            )
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun getFusedLocation(): Location? = suspendCancellableCoroutine { cont ->
        val client = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        cont.invokeOnCancellation { cts.cancel() }

        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    if (cont.isActive) cont.resume(location)
                } else {
                    client.lastLocation
                        .addOnSuccessListener { last ->
                            if (cont.isActive) cont.resume(last)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }
            }
            .addOnFailureListener {
                client.lastLocation
                    .addOnSuccessListener { last ->
                        if (cont.isActive) cont.resume(last)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
    }

    @SuppressLint("MissingPermission")
    private fun getSystemLastKnownLocation(): Location? {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            providers.firstNotNullOfOrNull { provider ->
                runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun reverseGeocodeName(lat: Double, lng: Double): String? = withContext(Dispatchers.IO) {
        try {
            if (!Geocoder.isPresent()) return@withContext null
            val geocoder = Geocoder(context, Locale("id", "ID"))
            val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lng, 1) { list ->
                        if (cont.isActive) cont.resume(list)
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lng, 1).orEmpty()
            }
            val addr = addresses.firstOrNull() ?: return@withContext null
            val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea
            val country = addr.countryName
            listOfNotNull(city, country).joinToString(", ").ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun searchCityByName(query: String): LocationConfig? = withContext(Dispatchers.IO) {
        try {
            if (query.isBlank() || !Geocoder.isPresent()) return@withContext null
            val geocoder = Geocoder(context, Locale("id", "ID"))
            val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(query, 1) { list ->
                        if (cont.isActive) cont.resume(list)
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, 1).orEmpty()
            }
            val addr = addresses.firstOrNull() ?: return@withContext null
            val city = addr.locality ?: addr.subAdminArea ?: addr.featureName ?: query
            val country = addr.countryName ?: ""
            val label = if (country.isNotBlank()) "$city, $country" else city
            LocationConfig(
                name = label,
                latitude = addr.latitude,
                longitude = addr.longitude,
                timezoneId = TimeZone.getDefault().id,
                isAutoGps = false,
            )
        } catch (_: Exception) {
            null
        }
    }
}
