package com.example.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class WordByWordToken(
    val arabic: String,
    val meaningBn: String
)

data class DuaZikrItem(
    val id: String,
    val category: String,
    val title: String,
    val arabic: String,
    val transliteration: String = "",
    val translationBn: String,
    val reference: String
)

data class AsmaulHusnaItem(
    val number: Int,
    val arabic: String,
    val pronunciationBn: String,
    val meaningBn: String
)

object VerifiedExtraContentStore {
    private const val DIR_NAME = "verified_extra"
    private const val FILE_DUA = "dua_zikr.json"
    private const val FILE_ASMA = "asmaul_husna.json"
    private const val FILE_WBW = "word_by_word.json"
    private const val FILE_TAJWEED = "tajweed.json"

    private fun fileFor(context: Context, name: String): File {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, name)
    }

    private suspend fun readUriText(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("ফাইল পড়া যায়নি।")
    }

    // ---- Dua & Zikr ----
    suspend fun loadDuas(context: Context): List<DuaZikrItem> = withContext(Dispatchers.IO) {
        val f = fileFor(context, FILE_DUA)
        if (!f.exists()) return@withContext emptyList()
        parseDuas(f.readText(Charsets.UTF_8))
    }

    suspend fun importDuasFromUri(context: Context, uri: Uri): Result<List<DuaZikrItem>> =
        withContext(Dispatchers.IO) {
            try {
                val raw = readUriText(context, uri)
                val items = parseDuas(raw)
                if (items.isEmpty()) error("ফাইলে কোনো বৈধ দোয়া/যিকির পাওয়া যায়নি।")
                fileFor(context, FILE_DUA).writeText(raw, Charsets.UTF_8)
                Result.success(items)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun parseDuas(raw: String): List<DuaZikrItem> {
        val arr = if (raw.trimStart().startsWith("[")) JSONArray(raw)
        else JSONObject(raw).optJSONArray("items") ?: JSONObject(raw).optJSONArray("duas") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                val arabic = obj.optString("arabic", obj.optString("ar", "")).trim()
                val bn = obj.optString("translationBn", obj.optString("bn", "")).trim()
                val ref = obj.optString("reference", obj.optString("source", "")).trim()
                if (title.isBlank() && arabic.isBlank() && bn.isBlank()) continue
                add(
                    DuaZikrItem(
                        id = obj.optString("id", "dua_$i"),
                        category = obj.optString("category", "সাধারণ").ifBlank { "সাধারণ" },
                        title = title,
                        arabic = arabic,
                        transliteration = obj.optString("transliteration", ""),
                        translationBn = bn,
                        reference = ref
                    )
                )
            }
        }
    }

    // ---- Asmaul Husna ----
    suspend fun loadAsmaulHusna(context: Context): List<AsmaulHusnaItem> = withContext(Dispatchers.IO) {
        val f = fileFor(context, FILE_ASMA)
        if (!f.exists()) return@withContext emptyList()
        parseAsmaulHusna(f.readText(Charsets.UTF_8))
    }

    suspend fun importAsmaulHusnaFromUri(context: Context, uri: Uri): Result<List<AsmaulHusnaItem>> =
        withContext(Dispatchers.IO) {
            try {
                val raw = readUriText(context, uri)
                val items = parseAsmaulHusna(raw)
                if (items.isEmpty()) error("ফাইলে কোনো বৈধ নাম পাওয়া যায়নি।")
                fileFor(context, FILE_ASMA).writeText(raw, Charsets.UTF_8)
                Result.success(items)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun parseAsmaulHusna(raw: String): List<AsmaulHusnaItem> {
        val arr = if (raw.trimStart().startsWith("[")) JSONArray(raw)
        else JSONObject(raw).optJSONArray("names") ?: JSONObject(raw).optJSONArray("data") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val ar = obj.optString("arabic", obj.optString("ar", "")).trim()
                val bn = obj.optString("meaningBn", obj.optString("bn", "")).trim()
                if (ar.isBlank() && bn.isBlank()) continue
                add(
                    AsmaulHusnaItem(
                        number = obj.optInt("number", i + 1),
                        arabic = ar,
                        pronunciationBn = obj.optString("pronunciationBn", obj.optString("transliteration", "")).trim(),
                        meaningBn = bn
                    )
                )
            }
        }.sortedBy { it.number }
    }

    // ---- Word-by-word ----
    suspend fun loadWordByWord(context: Context): Map<String, List<WordByWordToken>> =
        withContext(Dispatchers.IO) {
            val f = fileFor(context, FILE_WBW)
            if (!f.exists()) return@withContext emptyMap()
            parseWordByWord(f.readText(Charsets.UTF_8))
        }

    suspend fun importWordByWordFromUri(context: Context, uri: Uri): Result<Map<String, List<WordByWordToken>>> =
        withContext(Dispatchers.IO) {
            try {
                val raw = readUriText(context, uri)
                val map = parseWordByWord(raw)
                if (map.isEmpty()) error("ফাইলে কোনো বৈধ শব্দে শব্দে অর্থ পাওয়া যায়নি।")
                fileFor(context, FILE_WBW).writeText(raw, Charsets.UTF_8)
                Result.success(map)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun parseWordByWord(raw: String): Map<String, List<WordByWordToken>> {
        val result = mutableMapOf<String, List<WordByWordToken>>()
        val trimmed = raw.trimStart()
        if (trimmed.startsWith("[")) {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val s = obj.optInt("surah", -1)
                val a = obj.optInt("ayah", -1)
                val wordsArr = obj.optJSONArray("words") ?: continue
                if (s <= 0 || a <= 0) continue
                val tokens = buildList {
                    for (j in 0 until wordsArr.length()) {
                        val w = wordsArr.optJSONObject(j) ?: continue
                        val ar = w.optString("ar", w.optString("arabic", "")).trim()
                        val bn = w.optString("bn", w.optString("meaning", "")).trim()
                        if (ar.isNotEmpty() || bn.isNotEmpty()) add(WordByWordToken(ar, bn))
                    }
                }
                if (tokens.isNotEmpty()) result["$s:$a"] = tokens
            }
        } else {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val wordsArr = root.optJSONArray(key) ?: continue
                val tokens = buildList {
                    for (j in 0 until wordsArr.length()) {
                        val w = wordsArr.optJSONObject(j) ?: continue
                        val ar = w.optString("ar", w.optString("arabic", "")).trim()
                        val bn = w.optString("bn", w.optString("meaning", "")).trim()
                        if (ar.isNotEmpty() || bn.isNotEmpty()) add(WordByWordToken(ar, bn))
                    }
                }
                if (tokens.isNotEmpty()) result[key] = tokens
            }
        }
        return result
    }

    // ---- Tajweed verified markup (imported JSON + per-surah API cache) ----
    suspend fun loadTajweedMap(context: Context): Map<String, String> = withContext(Dispatchers.IO) {
        val result = mutableMapOf<String, String>()
        val f = fileFor(context, FILE_TAJWEED)
        if (f.exists()) {
            try { result.putAll(parseTajweed(f.readText(Charsets.UTF_8))) } catch (_: Exception) {}
        }
        val dir = File(context.filesDir, DIR_NAME)
        if (dir.exists()) {
            dir.listFiles { file ->
                file.isFile && file.name.startsWith("tajweed_surah_") && file.name.endsWith(".json")
            }?.forEach { file ->
                try { result.putAll(parseTajweed(file.readText(Charsets.UTF_8))) } catch (_: Exception) {}
            }
        }
        result
    }

    suspend fun loadCachedTajweedForSurah(context: Context, surahNumber: Int): Map<String, String> =
        withContext(Dispatchers.IO) {
            val f = fileFor(context, "tajweed_surah_$surahNumber.json")
            if (!f.exists()) return@withContext emptyMap()
            try { parseTajweed(f.readText(Charsets.UTF_8)) } catch (_: Exception) { emptyMap() }
        }

    suspend fun saveCachedTajweedForSurah(
        context: Context,
        surahNumber: Int,
        map: Map<String, String>
    ) = withContext(Dispatchers.IO) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        fileFor(context, "tajweed_surah_$surahNumber.json").writeText(obj.toString(), Charsets.UTF_8)
    }

    suspend fun importTajweedFromUri(context: Context, uri: Uri): Result<Map<String, String>> =
        withContext(Dispatchers.IO) {
            try {
                val raw = readUriText(context, uri)
                val map = parseTajweed(raw)
                if (map.isEmpty()) error("ফাইলে কোনো বৈধ তাজবিদ ডেটা পাওয়া যায়নি।")
                fileFor(context, FILE_TAJWEED).writeText(raw, Charsets.UTF_8)
                Result.success(map)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun parseTajweed(raw: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val trimmed = raw.trimStart()
        if (trimmed.startsWith("[")) {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val s = obj.optInt("surah", -1)
                val a = obj.optInt("ayah", -1)
                val text = obj.optString("text", obj.optString("tajweed", "")).trim()
                if (s > 0 && a > 0 && text.isNotEmpty()) result["$s:$a"] = text
            }
        } else {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val text = root.optString(key, "").trim()
                if (text.isNotEmpty()) result[key] = text
            }
        }
        return result
    }
}
