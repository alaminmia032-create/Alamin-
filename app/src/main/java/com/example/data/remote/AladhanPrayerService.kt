package com.example.data.remote

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class PrayerTimesData(
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val dateReadable: String,
    val hijriReadable: String,
    val latitude: Double,
    val longitude: Double,
    val fetchedAtMillis: Long = System.currentTimeMillis()
) {
    fun timeForPrayer(key: String): String = when (key) {
        "Fajr" -> fajr
        "Dhuhr" -> dhuhr
        "Asr" -> asr
        "Maghrib" -> maghrib
        "Isha" -> isha
        else -> ""
    }

    fun toJsonString(): String = JSONObject().apply {
        put("fajr", fajr)
        put("sunrise", sunrise)
        put("dhuhr", dhuhr)
        put("asr", asr)
        put("maghrib", maghrib)
        put("isha", isha)
        put("dateReadable", dateReadable)
        put("hijriReadable", hijriReadable)
        put("latitude", latitude)
        put("longitude", longitude)
        put("fetchedAtMillis", fetchedAtMillis)
    }.toString()

    companion object {
        fun fromJsonString(raw: String): PrayerTimesData? = try {
            val obj = JSONObject(raw)
            PrayerTimesData(
                fajr = obj.getString("fajr"),
                sunrise = obj.optString("sunrise", ""),
                dhuhr = obj.getString("dhuhr"),
                asr = obj.getString("asr"),
                maghrib = obj.getString("maghrib"),
                isha = obj.getString("isha"),
                dateReadable = obj.optString("dateReadable", ""),
                hijriReadable = obj.optString("hijriReadable", ""),
                latitude = obj.optDouble("latitude", 0.0),
                longitude = obj.optDouble("longitude", 0.0),
                fetchedAtMillis = obj.optLong("fetchedAtMillis", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }
}

class AladhanPrayerService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun fetchTimings(latitude: Double, longitude: Double): Result<PrayerTimesData> =
        withContext(Dispatchers.IO) {
            try {
                val epochSec = System.currentTimeMillis() / 1000L
                val url = "https://api.aladhan.com/v1/timings/$epochSec" +
                    "?latitude=$latitude&longitude=$longitude&method=1&school=1"

                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .get()
                    .build()

                val body = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("নামাজের সময় আনা যায়নি (${response.code})")
                    }
                    response.body?.string() ?: error("সার্ভার থেকে খালি উত্তর পাওয়া গেছে।")
                }

                val root = JSONObject(body)
                val code = root.optInt("code", -1)
                if (code != 200) error("Aladhan API ত্রুটি (code: $code)")

                val data = root.getJSONObject("data")
                val timings = data.getJSONObject("timings")
                val dateObj = data.optJSONObject("date")
                val readable = dateObj?.optString("readable", "").orEmpty()
                val hijriObj = dateObj?.optJSONObject("hijri")
                val hijriStr = if (hijriObj != null) {
                    val day = hijriObj.optString("day", "")
                    val month = hijriObj.optJSONObject("month")?.optString("en", "").orEmpty()
                    val year = hijriObj.optString("year", "")
                    listOf(day, month, year).filter { it.isNotBlank() }.joinToString(" ")
                } else ""

                fun cleanTime(raw: String): String = raw.substringBefore(" ").trim()

                Result.success(
                    PrayerTimesData(
                        fajr = cleanTime(timings.getString("Fajr")),
                        sunrise = cleanTime(timings.optString("Sunrise", "")),
                        dhuhr = cleanTime(timings.getString("Dhuhr")),
                        asr = cleanTime(timings.getString("Asr")),
                        maghrib = cleanTime(timings.getString("Maghrib")),
                        isha = cleanTime(timings.getString("Isha")),
                        dateReadable = readable,
                        hijriReadable = hijriStr,
                        latitude = latitude,
                        longitude = longitude
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}

object DeviceLocationHelper {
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
    suspend fun getCurrentLocation(context: Context): Location? {
        if (!hasLocationPermission(context)) return null
        val manager = context.applicationContext.getSystemService(LocationManager::class.java) ?: return null

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )

        var bestLast: Location? = null
        for (provider in providers) {
            try {
                val loc = manager.getLastKnownLocation(provider)
                if (loc != null && (bestLast == null || loc.time > bestLast.time)) {
                    bestLast = loc
                }
            } catch (_: Exception) {
            }
        }

        // If we have a recent location (within 15 min), return it immediately
        if (bestLast != null && System.currentTimeMillis() - bestLast.time < 15 * 60 * 1000L) {
            return bestLast
        }

        val activeProvider = when {
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> return bestLast
        }

        val fresh = withTimeoutOrNull(8_000L) {
            withContext(Dispatchers.Main) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            manager.removeUpdates(this)
                            if (cont.isActive) cont.resume(location)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                        override fun onProviderEnabled(provider: String) {}
                        override fun onProviderDisabled(provider: String) {}
                    }
                    try {
                        manager.requestLocationUpdates(
                            activeProvider,
                            0L,
                            0f,
                            listener,
                            Looper.getMainLooper()
                        )
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                    cont.invokeOnCancellation {
                        try {
                            manager.removeUpdates(listener)
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }
        return fresh ?: bestLast
    }
}
