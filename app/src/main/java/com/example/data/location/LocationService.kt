package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class ResolvedPlace(
    val placeName: String?,
    val latitude: Double,
    val longitude: Double
)

data class PlaceSearchResult(
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double
)

object LocationService {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private const val USER_AGENT = "BearTrackerAndroid/1.0 (offline-woodland-journal)"

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun captureCurrentLocation(context: Context): ResolvedPlace? {
        if (!hasLocationPermission(context)) return null

        val location = getFusedLocation(context) ?: getLastKnownFrameworkLocation(context) ?: return null
        val placeName = reverseGeocode(context, location.latitude, location.longitude)
        return ResolvedPlace(
            placeName = placeName,
            latitude = location.latitude,
            longitude = location.longitude
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun getFusedLocation(context: Context): Location? {
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val current = withTimeoutOrNull(7_000L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val tokenSource = CancellationTokenSource()
                    cont.invokeOnCancellation { tokenSource.cancel() }
                    client.getCurrentLocation(
                        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        tokenSource.token
                    ).addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }.addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            if (current != null) return current

            withTimeoutOrNull(3_000L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    client.lastLocation
                        .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                        .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    private fun getLastKnownFrameworkLocation(context: Context): Location? {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            providers
                .mapNotNull { provider ->
                    try {
                        lm.getLastKnownLocation(provider)
                    } catch (_: Exception) {
                        null
                    }
                }
                .maxByOrNull { it.time }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun reverseGeocode(context: Context, lat: Double, lon: Double): String? {
        val androidResult = reverseGeocodeWithAndroid(context, lat, lon)
        if (!androidResult.isNullOrBlank()) return androidResult
        return reverseGeocodeWithNominatim(lat, lon)
    }

    private suspend fun reverseGeocodeWithAndroid(context: Context, lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        return withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    withTimeoutOrNull(4_000L) {
                        suspendCancellableCoroutine { cont ->
                            geocoder.getFromLocation(lat, lon, 1) { addresses ->
                                if (cont.isActive) cont.resume(addresses.firstOrNull())
                            }
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                }
                address?.let { formatAddress(it) }
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun formatAddress(address: Address): String? {
        val parts = linkedSetOf<String>()
        val feature = address.featureName
        val thoroughfare = address.thoroughfare
        val subLocality = address.subLocality
        val locality = address.locality
        val adminArea = address.adminArea

        if (!feature.isNullOrBlank() && feature != address.subThoroughfare && !feature.all { it.isDigit() }) {
            parts.add(feature)
        } else if (!thoroughfare.isNullOrBlank()) {
            parts.add(thoroughfare)
        }
        if (!subLocality.isNullOrBlank()) parts.add(subLocality)
        if (!locality.isNullOrBlank()) parts.add(locality)
        if (parts.isEmpty() && !adminArea.isNullOrBlank()) parts.add(adminArea)
        return parts.take(2).joinToString(", ").ifBlank { address.getAddressLine(0) }
    }

    private suspend fun reverseGeocodeWithNominatim(lat: Double, lon: Double): String? {
        return withContext(Dispatchers.IO) {
            try {
                val url = "https://nominatim.openstreetmap.org/reverse".toHttpUrl().newBuilder()
                    .addQueryParameter("format", "json")
                    .addQueryParameter("lat", lat.toString())
                    .addQueryParameter("lon", lon.toString())
                    .addQueryParameter("zoom", "16")
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val body = response.body?.string() ?: return@withContext null
                    val json = JSONObject(body)
                    val addr = json.optJSONObject("address")
                    val name = json.optString("name").takeIf { it.isNotBlank() }
                    val road = addr?.optString("road")?.takeIf { it.isNotBlank() }
                    val neighbourhood = addr?.optString("neighbourhood")?.takeIf { it.isNotBlank() }
                        ?: addr?.optString("suburb")?.takeIf { it.isNotBlank() }
                    val city = addr?.optString("city")?.takeIf { it.isNotBlank() }
                        ?: addr?.optString("town")?.takeIf { it.isNotBlank() }
                        ?: addr?.optString("village")?.takeIf { it.isNotBlank() }

                    val concise = listOfNotNull(name ?: road ?: neighbourhood, city)
                        .distinct()
                        .joinToString(", ")
                    concise.ifBlank {
                        json.optString("display_name")
                            .split(",")
                            .take(2)
                            .joinToString(",")
                            .trim()
                            .ifBlank { null }
                    }
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun searchPlaces(context: Context, query: String): Result<List<PlaceSearchResult>> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return Result.success(emptyList())

        var lastFailure: Throwable? = null

        // 1. Photon (Komoot OpenStreetMap search — fast, autocomplete-friendly, no API key)
        val photonResults = searchPhoton(trimmed)
        if (photonResults.isSuccess) {
            val list = photonResults.getOrNull().orEmpty()
            if (list.isNotEmpty()) return Result.success(list)
        } else {
            lastFailure = photonResults.exceptionOrNull()
        }

        // 2. Nominatim fallback
        val nominatimResults = searchNominatim(trimmed)
        if (nominatimResults.isSuccess) {
            val list = nominatimResults.getOrNull().orEmpty()
            if (list.isNotEmpty()) return Result.success(list)
        } else {
            lastFailure = nominatimResults.exceptionOrNull()
        }

        // 3. Android built-in Geocoder fallback
        val androidResults = searchWithAndroidGeocoder(context, trimmed)
        if (androidResults.isNotEmpty()) {
            return Result.success(androidResults)
        }

        return if (photonResults.isSuccess || nominatimResults.isSuccess) {
            Result.success(emptyList())
        } else {
            Result.failure(lastFailure ?: IllegalStateException("Search unavailable"))
        }
    }

    private suspend fun searchPhoton(query: String): Result<List<PlaceSearchResult>> {
        return withContext(Dispatchers.IO) {
            try {
                val url = "https://photon.komoot.io/api/".toHttpUrl().newBuilder()
                    .addQueryParameter("q", query)
                    .addQueryParameter("limit", "6")
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("HTTP ${response.code}"))
                    }
                    val body = response.body?.string() ?: return@withContext Result.success(emptyList())
                    val root = JSONObject(body)
                    val features = root.optJSONArray("features") ?: return@withContext Result.success(emptyList())
                    val results = mutableListOf<PlaceSearchResult>()
                    for (i in 0 until features.length()) {
                        val feature = features.optJSONObject(i) ?: continue
                        val coords = feature.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                        if (coords.length() < 2) continue
                        val lon = coords.optDouble(0, Double.NaN)
                        val lat = coords.optDouble(1, Double.NaN)
                        if (lat.isNaN() || lon.isNaN()) continue

                        val props = feature.optJSONObject("properties") ?: continue
                        val name = props.optString("name").takeIf { it.isNotBlank() }
                        val street = listOfNotNull(
                            props.optString("housenumber").takeIf { it.isNotBlank() },
                            props.optString("street").takeIf { it.isNotBlank() }
                        ).joinToString(" ").takeIf { it.isNotBlank() }
                        val city = props.optString("city").takeIf { it.isNotBlank() }
                            ?: props.optString("town").takeIf { it.isNotBlank() }
                            ?: props.optString("locality").takeIf { it.isNotBlank() }
                            ?: props.optString("county").takeIf { it.isNotBlank() }
                        val state = props.optString("state").takeIf { it.isNotBlank() }
                        val country = props.optString("country").takeIf { it.isNotBlank() }

                        val title = name ?: street ?: city ?: query
                        val subtitle = listOfNotNull(
                            street?.takeIf { it != title },
                            city?.takeIf { it != title },
                            state?.takeIf { it != title },
                            country?.takeIf { it != title }
                        ).distinct().joinToString(", ")

                        results.add(
                            PlaceSearchResult(
                                title = title,
                                subtitle = subtitle,
                                latitude = lat,
                                longitude = lon
                            )
                        )
                    }
                    Result.success(results)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private suspend fun searchNominatim(query: String): Result<List<PlaceSearchResult>> {
        return withContext(Dispatchers.IO) {
            try {
                val url = "https://nominatim.openstreetmap.org/search".toHttpUrl().newBuilder()
                    .addQueryParameter("format", "json")
                    .addQueryParameter("q", query)
                    .addQueryParameter("limit", "6")
                    .addQueryParameter("addressdetails", "1")
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("HTTP ${response.code}"))
                    }
                    val body = response.body?.string() ?: return@withContext Result.success(emptyList())
                    val arr = JSONArray(body)
                    val results = mutableListOf<PlaceSearchResult>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                        val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                        val display = obj.optString("display_name")
                        val parts = display.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        val title = obj.optString("name").takeIf { it.isNotBlank() }
                            ?: parts.firstOrNull()
                            ?: query
                        val subtitle = parts.drop(if (parts.firstOrNull() == title) 1 else 0)
                            .take(3)
                            .joinToString(", ")
                        results.add(
                            PlaceSearchResult(
                                title = title,
                                subtitle = subtitle,
                                latitude = lat,
                                longitude = lon
                            )
                        )
                    }
                    Result.success(results)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private suspend fun searchWithAndroidGeocoder(context: Context, query: String): List<PlaceSearchResult> {
        if (!Geocoder.isPresent()) return emptyList()
        return withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    withTimeoutOrNull(4_000L) {
                        suspendCancellableCoroutine { cont ->
                            geocoder.getFromLocationName(query, 5) { list ->
                                if (cont.isActive) cont.resume(list)
                            }
                        }
                    } ?: emptyList()
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocationName(query, 5) ?: emptyList()
                }
                addresses.map { addr ->
                    val title = formatAddress(addr) ?: query
                    val subtitle = addr.getAddressLine(0) ?: ""
                    PlaceSearchResult(
                        title = title,
                        subtitle = if (subtitle == title) "" else subtitle,
                        latitude = addr.latitude,
                        longitude = addr.longitude
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
