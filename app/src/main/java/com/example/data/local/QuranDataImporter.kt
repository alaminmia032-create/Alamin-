package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.data.model.AyahEntity
import com.example.data.model.SurahEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ImportSummary(
    val surahCount: Int,
    val ayahCount: Int,
    val sourceLabel: String
)

class QuranDataImporter(
    private val context: Context,
    private val dao: QuranDao
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun importFromUri(uri: Uri, displayLabel: String = "স্থানীয় JSON ফাইল"): Result<ImportSummary> =
        withContext(Dispatchers.IO) {
            try {
                val jsonText = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?: return@withContext Result.failure(IllegalArgumentException("ফাইলটি পড়া যায়নি।"))

                val summary = parseAndPersist(jsonText, displayLabel)
                Result.success(summary)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(IllegalArgumentException("ডেটা ইম্পোর্ট ব্যর্থ: ${e.localizedMessage ?: "অবৈধ JSON ফরম্যাট"}", e))
            }
        }

    suspend fun importFromApiUrl(rawUrl: String): Result<ImportSummary> =
        withContext(Dispatchers.IO) {
            try {
                val cleanUrl = rawUrl.trim()
                require(cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
                    "সঠিক HTTP/HTTPS লিংক দিন।"
                }
                val request = Request.Builder().url(cleanUrl).get().build()
                val bodyText = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("সার্ভার ত্রুটি (${response.code})")
                    }
                    response.body?.string() ?: error("সার্ভার থেকে খালি ডেটা পাওয়া গেছে।")
                }
                val summary = parseAndPersist(bodyText, cleanUrl)
                Result.success(summary)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(IllegalArgumentException("API থেকে লোড ব্যর্থ: ${e.localizedMessage ?: "সংযোগ ত্রুটি"}", e))
            }
        }

    private suspend fun parseAndPersist(jsonText: String, sourceLabel: String): ImportSummary {
        val trimmed = jsonText.trim()
        require(trimmed.isNotEmpty()) { "JSON ফাইলটি খালি।" }

        val surahs = mutableListOf<SurahEntity>()
        val ayahs = mutableListOf<AyahEntity>()

        when {
            trimmed.startsWith("[") -> {
                parseSurahArray(JSONArray(trimmed), surahs, ayahs)
            }
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                val nestedArray = root.optJSONArray("surahs")
                    ?: root.optJSONArray("chapters")
                    ?: root.optJSONArray("data")
                when {
                    nestedArray != null -> parseSurahArray(nestedArray, surahs, ayahs)
                    root.has("number") || root.has("id") -> parseSingleSurah(root, surahs, ayahs)
                    else -> error("অজানা JSON কাঠামো। 'surahs' তালিকা বা সূরার অ্যারে দিন।")
                }
            }
            else -> error("বৈধ JSON ফাইল নয়।")
        }

        require(surahs.isNotEmpty()) { "ফাইলে কোনো সূরা পাওয়া যায়নি।" }

        dao.clearAyahs()
        dao.clearSurahs()
        dao.insertSurahs(surahs)
        if (ayahs.isNotEmpty()) {
            ayahs.chunked(500).forEach { chunk ->
                dao.insertAyahs(chunk)
            }
        }
        return ImportSummary(
            surahCount = surahs.size,
            ayahCount = ayahs.size,
            sourceLabel = sourceLabel
        )
    }

    private fun parseSurahArray(
        array: JSONArray,
        surahsOut: MutableList<SurahEntity>,
        ayahsOut: MutableList<AyahEntity>
    ) {
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            parseSingleSurah(obj, surahsOut, ayahsOut)
        }
    }

    private fun parseSingleSurah(
        obj: JSONObject,
        surahsOut: MutableList<SurahEntity>,
        ayahsOut: MutableList<AyahEntity>
    ) {
        val number = obj.optInt("number", obj.optInt("id", -1))
        if (number !in 1..114) return

        val nameAr = obj.firstNonBlank("nameAr", "name_ar", "nameArabic", "name")
        val nameBn = obj.firstNonBlank("nameBn", "name_bn", "nameBengali", "banglaName", "transliteration")
        val nameEn = obj.firstNonBlank("nameEn", "name_en", "englishName")
        val revelation = obj.firstNonBlank("revelationType", "revelation_type", "type")
        val surahAudioUrl = obj.firstNonBlank("audioUrl", "audio_url").ifBlank { null }

        val ayahArray = obj.optJSONArray("ayahs") ?: obj.optJSONArray("verses")
        var parsedAyahCount = 0
        if (ayahArray != null) {
            for (j in 0 until ayahArray.length()) {
                val a = ayahArray.optJSONObject(j) ?: continue
                val ayahNum = a.optInt("number", a.optInt("numberInSurah", a.optInt("ayahNumber", a.optInt("id", j + 1))))
                if (ayahNum !in 1..286) continue
                val arabic = a.firstNonBlank("arabic", "textAr", "text_ar", "text")
                val bengali = a.firstNonBlank("bengali", "textBn", "text_bn", "translation", "bn")
                val ayahAudio = a.firstNonBlank("audioUrl", "audio_url", "audio").ifBlank { null }
                ayahsOut.add(
                    AyahEntity(
                        surahNumber = number,
                        ayahNumber = ayahNum,
                        textAr = arabic,
                        textBn = bengali,
                        audioUrl = ayahAudio
                    )
                )
                parsedAyahCount++
            }
        }

        val totalAyahs = obj.optInt("totalAyahs", obj.optInt("total_ayahs", obj.optInt("numberOfAyahs", parsedAyahCount)))
        surahsOut.add(
            SurahEntity(
                number = number,
                nameAr = nameAr,
                nameBn = nameBn,
                nameEn = nameEn,
                revelationType = revelation,
                totalAyahs = totalAyahs.coerceAtLeast(parsedAyahCount),
                audioUrl = surahAudioUrl
            )
        )
    }

    private fun JSONObject.firstNonBlank(vararg keys: String): String {
        for (k in keys) {
            if (has(k) && !isNull(k)) {
                val v = optString(k, "").trim()
                if (v.isNotEmpty()) return v
            }
        }
        return ""
    }

    companion object {
        val SCHEMA_EXAMPLE: String = """
{
  "surahs": [
    {
      "number": 1,
      "nameAr": "<যাচাইকৃত আরবি নাম>",
      "nameBn": "<বাংলা নাম>",
      "nameEn": "<English name>",
      "revelationType": "<মাক্কী/মাদানী>",
      "totalAyahs": 7,
      "ayahs": [
        {
          "number": 1,
          "arabic": "<যাচাইকৃত আরবি আয়াত>",
          "bengali": "<যাচাইকৃত বাংলা অনুবাদ>",
          "audioUrl": "https://.../001001.mp3"
        }
      ]
    }
  ]
}
        """.trimIndent()
    }
}
