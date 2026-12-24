package com.example.data.remote

import com.example.data.local.QuranDao
import com.example.data.model.AyahEntity
import com.example.data.model.JuzAyahEntity
import com.example.data.model.SurahBengaliNames
import com.example.data.model.SurahEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AlQuranCloudService(
    private val dao: QuranDao
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    suspend fun fetchAndCacheSurahList(): Result<List<SurahEntity>> = withContext(Dispatchers.IO) {
        try {
            val body = getJson(SURAH_LIST_URL)
            val root = JSONObject(body)
            val code = root.optInt("code", -1)
            if (code != 200) {
                error("API ত্রুটি (code: $code)")
            }
            val dataArray = root.getJSONArray("data")
            val surahs = ArrayList<SurahEntity>(dataArray.length())
            for (i in 0 until dataArray.length()) {
                val obj = dataArray.getJSONObject(i)
                val number = obj.getInt("number")
                val nameAr = obj.optString("name", "")
                val englishName = obj.optString("englishName", "")
                val revelationType = obj.optString("revelationType", "")
                val totalAyahs = obj.optInt("numberOfAyahs", 0)
                surahs.add(
                    SurahEntity(
                        number = number,
                        nameAr = nameAr,
                        nameBn = SurahBengaliNames.get(number, englishName),
                        nameEn = englishName,
                        revelationType = revelationType,
                        totalAyahs = totalAyahs,
                        audioUrl = null
                    )
                )
            }
            require(surahs.isNotEmpty()) { "সূরার তালিকা খালি পাওয়া গেছে।" }
            dao.insertSurahs(surahs)
            Result.success(surahs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchAndCacheSurahContent(surahNumber: Int): Result<List<AyahEntity>> =
        withContext(Dispatchers.IO) {
            try {
                require(surahNumber in 1..114) { "অবৈধ সূরা নম্বর।" }

                val (arabicRaw, bengaliRaw, audioRaw) = coroutineScope {
                    val arDeferred = async { getJson(arabicSurahUrl(surahNumber)) }
                    val bnDeferred = async { getJson(bengaliSurahUrl(surahNumber)) }
                    val audioDeferred = async { getJson(audioSurahUrl(surahNumber)) }
                    Triple(arDeferred.await(), bnDeferred.await(), audioDeferred.await())
                }

                val arData = parseDataObject(arabicRaw)
                val bnData = parseDataObject(bengaliRaw)
                val audioData = parseDataObject(audioRaw)

                val arAyahs = arData.getJSONArray("ayahs")
                val bnAyahs = bnData.getJSONArray("ayahs")
                val audioAyahs = audioData.getJSONArray("ayahs")

                // Map strictly by numberInSurah without modifying any text
                val bnTextByNum = HashMap<Int, String>(bnAyahs.length())
                for (i in 0 until bnAyahs.length()) {
                    val obj = bnAyahs.getJSONObject(i)
                    val num = obj.getInt("numberInSurah")
                    bnTextByNum[num] = obj.optString("text", "")
                }

                val audioUrlByNum = HashMap<Int, String>(audioAyahs.length())
                for (i in 0 until audioAyahs.length()) {
                    val obj = audioAyahs.getJSONObject(i)
                    val num = obj.getInt("numberInSurah")
                    val audio = obj.optString("audio", "")
                    if (audio.isNotEmpty()) {
                        audioUrlByNum[num] = audio
                    }
                }

                val merged = ArrayList<AyahEntity>(arAyahs.length())
                for (i in 0 until arAyahs.length()) {
                    val obj = arAyahs.getJSONObject(i)
                    val ayahNum = obj.getInt("numberInSurah")
                    val verbatimArabic = obj.optString("text", "")
                    val verbatimBengali = bnTextByNum[ayahNum] ?: ""
                    val audioUrl = audioUrlByNum[ayahNum]
                    merged.add(
                        AyahEntity(
                            surahNumber = surahNumber,
                            ayahNumber = ayahNum,
                            textAr = verbatimArabic,
                            textBn = verbatimBengali,
                            audioUrl = audioUrl
                        )
                    )
                }

                require(merged.isNotEmpty()) { "এই সূরার আয়াত পাওয়া যায়নি।" }
                dao.insertAyahs(merged)

                // Ensure Surah metadata exists if user jumped directly
                if (dao.getSurah(surahNumber) == null) {
                    dao.insertSurahs(
                        listOf(
                            SurahEntity(
                                number = surahNumber,
                                nameAr = arData.optString("name", ""),
                                nameBn = SurahBengaliNames.get(surahNumber, arData.optString("englishName", "")),
                                nameEn = arData.optString("englishName", ""),
                                revelationType = arData.optString("revelationType", ""),
                                totalAyahs = arData.optInt("numberOfAyahs", merged.size)
                            )
                        )
                    )
                }

                Result.success(merged)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchAndCacheSurahAudioOnly(surahNumber: Int): Result<List<AyahEntity>> =
        withContext(Dispatchers.IO) {
            try {
                require(surahNumber in 1..114) { "অবৈধ সূরা নম্বর।" }
                val existing = dao.getAyahs(surahNumber)
                if (existing.isEmpty()) {
                    return@withContext fetchAndCacheSurahContent(surahNumber)
                }
                val audioRaw = getJson(audioSurahUrl(surahNumber))
                val audioData = parseDataObject(audioRaw)
                val audioAyahs = audioData.getJSONArray("ayahs")
                val audioUrlByNum = HashMap<Int, String>(audioAyahs.length())
                for (i in 0 until audioAyahs.length()) {
                    val obj = audioAyahs.getJSONObject(i)
                    val num = obj.getInt("numberInSurah")
                    val audio = obj.optString("audio", "")
                    if (audio.isNotEmpty()) audioUrlByNum[num] = audio
                }
                val updated = existing.map { ayah ->
                    val newAudio = audioUrlByNum[ayah.ayahNumber] ?: ayah.audioUrl
                    ayah.copy(audioUrl = newAudio)
                }
                dao.insertAyahs(updated)
                Result.success(updated)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchAyahAudioUrlsFromEdition(
        editionUrlTemplate: String,
        surahNumber: Int
    ): Result<Map<Int, String>> = withContext(Dispatchers.IO) {
        try {
            require(surahNumber in 1..114) { "অবৈধ সূরা নম্বর।" }
            val resolvedUrl = editionUrlTemplate.trim()
                .replace("{surah}", surahNumber.toString())
                .replace("{number}", surahNumber.toString())
                .replace("{surah3}", surahNumber.toString().padStart(3, '0'))
            require(resolvedUrl.startsWith("https://")) { "শুধুমাত্র HTTPS লিংক অনুমোদিত।" }

            val raw = getJson(resolvedUrl)
            val data = parseDataObject(raw)
            val ayahs = data.getJSONArray("ayahs")
            val audioUrlByNum = HashMap<Int, String>(ayahs.length())
            for (i in 0 until ayahs.length()) {
                val obj = ayahs.getJSONObject(i)
                val num = obj.getInt("numberInSurah")
                val audio = obj.optString("audio", "")
                if (audio.startsWith("https://") || audio.startsWith("http://")) {
                    audioUrlByNum[num] = audio
                }
            }
            require(audioUrlByNum.isNotEmpty()) { "এই ক্বারী সোর্স থেকে কোনো অডিও লিংক পাওয়া যায়নি।" }
            Result.success(audioUrlByNum)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchAndCacheJuzContent(juzNumber: Int): Result<List<JuzAyahEntity>> =
        withContext(Dispatchers.IO) {
            try {
                require(juzNumber in 1..30) { "অবৈধ পারা নম্বর।" }

                val (arabicRaw, bengaliRaw) = coroutineScope {
                    val arDeferred = async { getJson(arabicJuzUrl(juzNumber)) }
                    val bnDeferred = async { getJson(bengaliJuzUrl(juzNumber)) }
                    arDeferred.await() to bnDeferred.await()
                }

                val arData = parseDataObject(arabicRaw)
                val bnData = parseDataObject(bengaliRaw)

                val arAyahs = arData.getJSONArray("ayahs")
                val bnAyahs = bnData.getJSONArray("ayahs")

                // Map Bengali translation strictly by (surahNumber, numberInSurah) without altering any text
                val bnTextByKey = HashMap<String, String>(bnAyahs.length())
                for (i in 0 until bnAyahs.length()) {
                    val obj = bnAyahs.getJSONObject(i)
                    val surahObj = obj.getJSONObject("surah")
                    val surahNum = surahObj.getInt("number")
                    val ayahNum = obj.getInt("numberInSurah")
                    bnTextByKey["${surahNum}_$ayahNum"] = obj.optString("text", "")
                }

                val merged = ArrayList<JuzAyahEntity>(arAyahs.length())
                for (i in 0 until arAyahs.length()) {
                    val obj = arAyahs.getJSONObject(i)
                    val surahObj = obj.getJSONObject("surah")
                    val surahNum = surahObj.getInt("number")
                    val surahNameAr = surahObj.optString("name", "")
                    val surahEnglishName = surahObj.optString("englishName", "")
                    val ayahNum = obj.getInt("numberInSurah")
                    val verbatimArabic = obj.optString("text", "")
                    val verbatimBengali = bnTextByKey["${surahNum}_$ayahNum"] ?: ""

                    merged.add(
                        JuzAyahEntity(
                            juzNumber = juzNumber,
                            orderIndex = i,
                            surahNumber = surahNum,
                            surahNameAr = surahNameAr,
                            surahNameBn = SurahBengaliNames.get(surahNum, surahEnglishName),
                            surahNameEn = surahEnglishName,
                            ayahNumber = ayahNum,
                            textAr = verbatimArabic,
                            textBn = verbatimBengali,
                            audioUrl = null
                        )
                    )
                }

                require(merged.isNotEmpty()) { "এই পারার আয়াত পাওয়া যায়নি।" }
                dao.insertJuzAyahs(merged)
                Result.success(merged)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchSurahTajweed(surahNumber: Int): Result<Map<String, String>> =
        withContext(Dispatchers.IO) {
            try {
                require(surahNumber in 1..114) { "অবৈধ সূরা নম্বর।" }
                val data = parseDataObject(getJson(tajweedSurahUrl(surahNumber)))
                val ayahs = data.getJSONArray("ayahs")
                val result = mutableMapOf<String, String>()
                for (i in 0 until ayahs.length()) {
                    val obj = ayahs.getJSONObject(i)
                    val ayahNum = obj.optInt("numberInSurah", i + 1)
                    val text = obj.optString("text", "").trim()
                    if (ayahNum > 0 && text.isNotEmpty()) {
                        result["$surahNumber:$ayahNum"] = text
                    }
                }
                require(result.isNotEmpty()) { "এই সূরার তাজবিদ ডেটা পাওয়া যায়নি।" }
                Result.success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun parseDataObject(rawJson: String): JSONObject {
        val root = JSONObject(rawJson)
        val code = root.optInt("code", -1)
        if (code != 200) {
            error("API ত্রুটি (code: $code)")
        }
        return root.getJSONObject("data")
    }

    private fun getJson(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("সার্ভার ত্রুটি (${response.code})")
            }
            response.body?.string() ?: error("সার্ভার থেকে খালি উত্তর পাওয়া গেছে।")
        }
    }

    companion object {
        const val SURAH_LIST_URL = "https://api.alquran.cloud/v1/surah"
        const val DATA_SOURCE_NAME = "Al Quran Cloud (quran-uthmani, bn.bengali, ar.alafasy)"
        const val TAJWEED_SOURCE_NAME = "Al Quran Cloud (quran-tajweed)"

        fun arabicSurahUrl(number: Int) = "https://api.alquran.cloud/v1/surah/$number/quran-uthmani"
        fun bengaliSurahUrl(number: Int) = "https://api.alquran.cloud/v1/surah/$number/bn.bengali"
        fun audioSurahUrl(number: Int) = "https://api.alquran.cloud/v1/surah/$number/ar.alafasy"
        fun tajweedSurahUrl(number: Int) = "https://api.alquran.cloud/v1/surah/$number/quran-tajweed"
        fun arabicJuzUrl(number: Int) = "https://api.alquran.cloud/v1/juz/$number/quran-uthmani"
        fun bengaliJuzUrl(number: Int) = "https://api.alquran.cloud/v1/juz/$number/bn.bengali"
    }
}
