package com.example.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class HijriDayEntry(
    val gregorianDay: Int,
    val gregorianMonth: Int,
    val gregorianYear: Int,
    val weekdayEn: String,
    val hijriDay: Int,
    val hijriMonthNumber: Int,
    val hijriMonthName: String,
    val hijriYear: Int
)

data class HijriMonthCalendar(
    val gregorianMonth: Int,
    val gregorianYear: Int,
    val days: List<HijriDayEntry>
) {
    fun toJsonString(): String = JSONObject().apply {
        put("gregorianMonth", gregorianMonth)
        put("gregorianYear", gregorianYear)
        val arr = JSONArray()
        days.forEach { d ->
            arr.put(JSONObject().apply {
                put("gd", d.gregorianDay)
                put("gm", d.gregorianMonth)
                put("gy", d.gregorianYear)
                put("wd", d.weekdayEn)
                put("hd", d.hijriDay)
                put("hm", d.hijriMonthNumber)
                put("hmn", d.hijriMonthName)
                put("hy", d.hijriYear)
            })
        }
        put("days", arr)
    }.toString()

    companion object {
        fun fromJsonString(raw: String): HijriMonthCalendar? = try {
            val obj = JSONObject(raw)
            val arr = obj.getJSONArray("days")
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    add(
                        HijriDayEntry(
                            gregorianDay = item.getInt("gd"),
                            gregorianMonth = item.getInt("gm"),
                            gregorianYear = item.getInt("gy"),
                            weekdayEn = item.optString("wd", ""),
                            hijriDay = item.getInt("hd"),
                            hijriMonthNumber = item.getInt("hm"),
                            hijriMonthName = item.optString("hmn", ""),
                            hijriYear = item.getInt("hy")
                        )
                    )
                }
            }
            HijriMonthCalendar(
                gregorianMonth = obj.getInt("gregorianMonth"),
                gregorianYear = obj.getInt("gregorianYear"),
                days = list
            )
        } catch (_: Exception) {
            null
        }
    }
}

data class RamadanTimingsData(
    val imsak: String,
    val fajr: String,
    val maghrib: String,
    val dateReadable: String,
    val hijriDay: Int,
    val hijriMonthNumber: Int,
    val hijriMonthName: String,
    val hijriYear: Int,
    val latitude: Double,
    val longitude: Double,
    val fetchedAtMillis: Long = System.currentTimeMillis()
) {
    fun toJsonString(): String = JSONObject().apply {
        put("imsak", imsak)
        put("fajr", fajr)
        put("maghrib", maghrib)
        put("dateReadable", dateReadable)
        put("hijriDay", hijriDay)
        put("hijriMonthNumber", hijriMonthNumber)
        put("hijriMonthName", hijriMonthName)
        put("hijriYear", hijriYear)
        put("latitude", latitude)
        put("longitude", longitude)
        put("fetchedAtMillis", fetchedAtMillis)
    }.toString()

    companion object {
        fun fromJsonString(raw: String): RamadanTimingsData? = try {
            val obj = JSONObject(raw)
            RamadanTimingsData(
                imsak = obj.getString("imsak"),
                fajr = obj.getString("fajr"),
                maghrib = obj.getString("maghrib"),
                dateReadable = obj.optString("dateReadable", ""),
                hijriDay = obj.optInt("hijriDay", 1),
                hijriMonthNumber = obj.optInt("hijriMonthNumber", 1),
                hijriMonthName = obj.optString("hijriMonthName", ""),
                hijriYear = obj.optInt("hijriYear", 1448),
                latitude = obj.optDouble("latitude", 0.0),
                longitude = obj.optDouble("longitude", 0.0),
                fetchedAtMillis = obj.optLong("fetchedAtMillis", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }
}

object HijriDateHelper {
    private val HIJRI_MONTHS_BN = mapOf(
        1 to "মুহাররম",
        2 to "সফর",
        3 to "রবিউল আউয়াল",
        4 to "রবিউস সানি",
        5 to "জমাদিউল আউয়াল",
        6 to "জমাদিউস সানি",
        7 to "রজব",
        8 to "শাবান",
        9 to "রমজান",
        10 to "শাওয়াল",
        11 to "জিলকদ",
        12 to "জিলহজ"
    )

    fun monthNameBn(monthNumber: Int, fallback: String = ""): String =
        HIJRI_MONTHS_BN[monthNumber] ?: fallback

    fun applyOffset(
        day: Int,
        monthNumber: Int,
        year: Int,
        offsetDays: Int
    ): Triple<Int, Int, Int> {
        var d = day + offsetDays.coerceIn(-2, 2)
        var m = monthNumber.coerceIn(1, 12)
        var y = year
        if (d < 1) {
            m -= 1
            if (m < 1) {
                m = 12
                y -= 1
            }
            d += 30
        } else if (d > 30) {
            d -= 30
            m += 1
            if (m > 12) {
                m = 1
                y += 1
            }
        }
        return Triple(d, m, y)
    }
}

class AladhanCalendarService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun fetchGregorianToHijriMonth(month: Int, year: Int): Result<HijriMonthCalendar> =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://api.aladhan.com/v1/gToHCalendar/$month/$year"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .get()
                    .build()

                val body = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("হিজরি ক্যালেন্ডার আনা যায়নি (${response.code})")
                    }
                    response.body?.string() ?: error("সার্ভার থেকে খালি উত্তর পাওয়া গেছে।")
                }

                val root = JSONObject(body)
                if (root.optInt("code", -1) != 200) {
                    error("Aladhan API ত্রুটি (${root.optInt("code", -1)})")
                }

                val dataArr = root.getJSONArray("data")
                val entries = buildList {
                    for (i in 0 until dataArr.length()) {
                        val dayObj = dataArr.getJSONObject(i)
                        val greg = dayObj.getJSONObject("gregorian")
                        val hijri = dayObj.getJSONObject("hijri")
                        val gMonthObj = greg.getJSONObject("month")
                        val hMonthObj = hijri.getJSONObject("month")
                        add(
                            HijriDayEntry(
                                gregorianDay = greg.getString("day").toIntOrNull() ?: (i + 1),
                                gregorianMonth = gMonthObj.getInt("number"),
                                gregorianYear = greg.getString("year").toIntOrNull() ?: year,
                                weekdayEn = greg.optJSONObject("weekday")?.optString("en", "").orEmpty(),
                                hijriDay = hijri.getString("day").toIntOrNull() ?: 1,
                                hijriMonthNumber = hMonthObj.getInt("number"),
                                hijriMonthName = hMonthObj.optString("en", ""),
                                hijriYear = hijri.getString("year").toIntOrNull() ?: 1448
                            )
                        )
                    }
                }
                Result.success(
                    HijriMonthCalendar(
                        gregorianMonth = month,
                        gregorianYear = year,
                        days = entries
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchRamadanTimings(latitude: Double, longitude: Double): Result<RamadanTimingsData> =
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
                        error("সেহরি ও ইফতারের সময় আনা যায়নি (${response.code})")
                    }
                    response.body?.string() ?: error("সার্ভার থেকে খালি উত্তর পাওয়া গেছে।")
                }

                val root = JSONObject(body)
                if (root.optInt("code", -1) != 200) {
                    error("Aladhan API ত্রুটি (${root.optInt("code", -1)})")
                }

                val data = root.getJSONObject("data")
                val timings = data.getJSONObject("timings")
                val dateObj = data.optJSONObject("date")
                val hijriObj = dateObj?.optJSONObject("hijri")
                val hMonthObj = hijriObj?.optJSONObject("month")

                fun cleanTime(raw: String): String = raw.substringBefore(" ").trim()

                Result.success(
                    RamadanTimingsData(
                        imsak = cleanTime(timings.optString("Imsak", timings.getString("Fajr"))),
                        fajr = cleanTime(timings.getString("Fajr")),
                        maghrib = cleanTime(timings.getString("Maghrib")),
                        dateReadable = dateObj?.optString("readable", "").orEmpty(),
                        hijriDay = hijriObj?.optString("day", "1")?.toIntOrNull() ?: 1,
                        hijriMonthNumber = hMonthObj?.optInt("number", 1) ?: 1,
                        hijriMonthName = hMonthObj?.optString("en", "").orEmpty(),
                        hijriYear = hijriObj?.optString("year", "1448")?.toIntOrNull() ?: 1448,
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
