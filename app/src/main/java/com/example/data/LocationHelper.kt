package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class DetectedLocation(
    val cityLabel: String,
    val latitude: Double,
    val longitude: Double
)

object LocationHelper {

    @SuppressLint("MissingPermission")
    suspend fun detectCurrentCity(context: Context): Result<DetectedLocation> = withContext(Dispatchers.IO) {
        try {
            val client = LocationServices.getFusedLocationProviderClient(context.applicationContext)
            val cts = CancellationTokenSource()
            val location = try {
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).await()
            } catch (_: Exception) {
                null
            } ?: try {
                client.lastLocation.await()
            } catch (_: Exception) {
                null
            }

            if (location == null) {
                return@withContext Result.failure(
                    IllegalStateException("Unable to read GPS location right now. Ensure device location is turned on or select a city manually.")
                )
            }

            val cityName = reverseGeocodeCity(context, location.latitude, location.longitude)
                ?: nearestKnownIndianCity(location.latitude, location.longitude)

            Result.success(
                DetectedLocation(
                    cityLabel = cityName,
                    latitude = location.latitude,
                    longitude = location.longitude
                )
            )
        } catch (se: SecurityException) {
            Result.failure(se)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun reverseGeocodeCity(context: Context, lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        return try {
            val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(results: MutableList<Address>) {
                            if (cont.isActive) cont.resume(results)
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    })
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1).orEmpty()
            }
            val addr = addresses.firstOrNull() ?: return null
            val locality = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: return null
            val countryCode = addr.countryCode
            if (!countryCode.isNullOrBlank()) "$locality, $countryCode" else locality
        } catch (_: Exception) {
            null
        }
    }

    private fun nearestKnownIndianCity(lat: Double, lon: Double): String {
        val nearest = FairMatchConstants.CITIES.minByOrNull { c ->
            val dLat = c.lat - lat
            val dLon = c.lon - lon
            dLat * dLat + dLon * dLon
        }
        return nearest?.name ?: "Bengaluru, IN"
    }
}
