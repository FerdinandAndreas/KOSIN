package com.kosin.app.core.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Mengikat siklus hidup OSMDroid MapView dengan LifecycleOwner agar onResume/onPause/onDetach
 * berjalan otomatis tanpa kebocoran memori atau jank (ERR-01).
 */
@Composable
fun BindMapViewLifecycle(mapView: MapView?) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, mapView) {
        if (mapView == null) {
            return@DisposableEffect onDispose {}
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }
}

data class AddressSearchSuggestion(
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * Helper GPS & Geocoding asinkron tanpa memblokir Main Thread (ERR-02 & SEC-14).
 */
object MapLocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun getBestLastKnownPoint(context: Context): GeoPoint? {
        if (!hasLocationPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var bestLocation: Location? = null
        for (provider in providers) {
            val candidate = try {
                manager.getLastKnownLocation(provider)
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            } ?: continue

            if (bestLocation == null || candidate.accuracy < bestLocation.accuracy) {
                bestLocation = candidate
            }
        }
        return bestLocation?.let { GeoPoint(it.latitude, it.longitude) }
    }

    suspend fun geocodeQuery(context: Context, query: String): GeoPoint? {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return null

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                try {
                    val geocoder = Geocoder(context)
                    geocoder.getFromLocationName(trimmed, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<android.location.Address>) {
                            if (continuation.isActive) {
                                val first = addresses.firstOrNull()
                                continuation.resume(first?.let { GeoPoint(it.latitude, it.longitude) })
                            }
                        }

                        override fun onError(errorMessage: String?) {
                            if (continuation.isActive) {
                                continuation.resume(null)
                            }
                        }
                    })
                } catch (_: Exception) {
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                try {
                    @Suppress("DEPRECATION")
                    val results = Geocoder(context).getFromLocationName(trimmed, 1)
                    results?.firstOrNull()?.let { GeoPoint(it.latitude, it.longitude) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    private fun parseCoordinatePair(raw: String): AddressSearchSuggestion? {
        val cleaned = raw.trim().replace("(", "").replace(")", "")
        val parts = cleaned.split(",").map { it.trim() }
        if (parts.size != 2) return null
        val lat = parts[0].toDoubleOrNull() ?: return null
        val lng = parts[1].toDoubleOrNull() ?: return null
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
        return AddressSearchSuggestion(
            title = "Titik Koordinat Langsung",
            subtitle = String.format(Locale.US, "%.5f, %.5f", lat, lng),
            latitude = lat,
            longitude = lng
        )
    }

    private fun Address.toSuggestion(): AddressSearchSuggestion {
        val line0 = getAddressLine(0).orEmpty()
        val primary = listOfNotNull(
            featureName?.takeIf { it.isNotBlank() && !it.all { ch -> ch.isDigit() } },
            thoroughfare?.takeIf { it.isNotBlank() },
            subLocality?.takeIf { it.isNotBlank() },
            locality?.takeIf { it.isNotBlank() }
        ).distinct().take(2).joinToString(", ")
            .ifBlank { line0.substringBefore(",").ifBlank { "Lokasi Terpilih" } }

        val fullSubtitle = line0.ifBlank {
            listOfNotNull(subLocality, locality, subAdminArea, adminArea)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(", ")
        }.ifBlank {
            String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
        }
        return AddressSearchSuggestion(
            title = primary,
            subtitle = fullSubtitle,
            latitude = latitude,
            longitude = longitude
        )
    }

    private suspend fun geocodeAddressList(
        context: Context,
        query: String,
        maxResults: Int
    ): List<AddressSearchSuggestion> {
        val localeId = Locale("id", "ID")
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                try {
                    val geocoder = Geocoder(context, localeId)
                    geocoder.getFromLocationName(query, maxResults, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (continuation.isActive) {
                                continuation.resume(addresses.map { it.toSuggestion() })
                            }
                        }

                        override fun onError(errorMessage: String?) {
                            if (continuation.isActive) {
                                continuation.resume(emptyList())
                            }
                        }
                    })
                } catch (_: Exception) {
                    if (continuation.isActive) continuation.resume(emptyList())
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                try {
                    @Suppress("DEPRECATION")
                    val results = Geocoder(context, localeId).getFromLocationName(query, maxResults)
                    results?.map { it.toSuggestion() } ?: emptyList()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    emptyList()
                }
            }
        }
    }

    private suspend fun searchNominatim(
        query: String,
        maxResults: Int
    ): List<AddressSearchSuggestion> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val endpoint = "https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&limit=$maxResults&countrycodes=id&q=$encoded"
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "KOSIN-Madiun-Android/1.0")
                setRequestProperty("Accept-Language", "id-ID,id;q=0.9,en;q=0.8")
                connectTimeout = 7000
                readTimeout = 7000
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext emptyList()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val array = JSONArray(body)
            val list = mutableListOf<AddressSearchSuggestion>()
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val lat = item.optString("lat").toDoubleOrNull() ?: continue
                val lon = item.optString("lon").toDoubleOrNull() ?: continue
                val displayName = item.optString("display_name", "").trim()
                val title = item.optString("name", "").ifBlank {
                    displayName.substringBefore(",").ifBlank { query }
                }
                list.add(
                    AddressSearchSuggestion(
                        title = title,
                        subtitle = displayName.ifBlank {
                            String.format(Locale.US, "%.5f, %.5f", lat, lon)
                        },
                        latitude = lat,
                        longitude = lon
                    )
                )
            }
            list
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Mencari saran alamat / tempat untuk peta (mendukung koordinat langsung, Android Geocoder, dan fallback Nominatim).
     */
    suspend fun searchAddressSuggestions(
        context: Context,
        query: String,
        maxResults: Int = 5
    ): List<AddressSearchSuggestion> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return emptyList()

        parseCoordinatePair(trimmed)?.let { return listOf(it) }

        val queryWithContext = if (trimmed.contains("madiun", ignoreCase = true) || trimmed.contains(",")) {
            trimmed
        } else {
            "$trimmed, Madiun"
        }

        val primary = geocodeAddressList(context, queryWithContext, maxResults)
        if (primary.isNotEmpty()) return primary

        val direct = if (queryWithContext != trimmed) {
            geocodeAddressList(context, trimmed, maxResults)
        } else {
            emptyList()
        }
        if (direct.isNotEmpty()) return direct

        val nominatimScoped = searchNominatim(queryWithContext, maxResults)
        if (nominatimScoped.isNotEmpty()) return nominatimScoped

        return if (queryWithContext != trimmed) {
            searchNominatim(trimmed, maxResults)
        } else {
            emptyList()
        }
    }
}
