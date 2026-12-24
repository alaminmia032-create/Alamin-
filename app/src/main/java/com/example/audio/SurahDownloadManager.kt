package com.example.audio

import android.content.Context
import com.example.data.local.QuranDao
import com.example.data.model.AudioUrlFormatter
import com.example.data.model.AyahEntity
import com.example.data.model.DownloadedSurahEntity
import com.example.data.model.SurahEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class SurahDownloadManager(
    private val context: Context,
    private val dao: QuranDao
) {
    private val baseDir = File(context.applicationContext.filesDir, "quran_audio").apply { mkdirs() }
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    private val _progressMap = MutableStateFlow<Map<Int, Float>>(emptyMap())
    val progressMap: StateFlow<Map<Int, Float>> = _progressMap.asStateFlow()

    suspend fun downloadSurah(
        surah: SurahEntity,
        ayahs: List<AyahEntity>,
        audioUrlPattern: String,
        overrideAyahAudioUrls: Map<Int, String>? = null,
        preferPatternOverCachedAudio: Boolean = false
    ): Result<DownloadedSurahEntity> = withContext(Dispatchers.IO) {
        try {
            val isAyahPattern = AudioUrlFormatter.isAyahPattern(audioUrlPattern)
            val ayahUrls = ayahs.mapNotNull { ayah ->
                val overrideUrl = overrideAyahAudioUrls?.get(ayah.ayahNumber)?.takeIf { it.isNotBlank() }
                val patternUrl = if (isAyahPattern) {
                    AudioUrlFormatter.formatAyahUrl(audioUrlPattern, surah.number, ayah.ayahNumber)
                } else ""
                val url = overrideUrl
                    ?: if (preferPatternOverCachedAudio && patternUrl.isNotBlank()) {
                        patternUrl
                    } else {
                        ayah.audioUrl?.takeIf { it.isNotBlank() } ?: patternUrl
                    }
                if (url.startsWith("http")) ayah.ayahNumber to url else null
            }

            if (ayahUrls.isNotEmpty()) {
                val surahDir = File(baseDir, "surah_${surah.number}").apply { mkdirs() }
                var totalBytes = 0L
                _progressMap.update { it + (surah.number to 0.01f) }

                ayahUrls.forEachIndexed { index, (ayahNum, url) ->
                    val fileName = "${surah.number.toString().padStart(3, '0')}${ayahNum.toString().padStart(3, '0')}.mp3"
                    val outFile = File(surahDir, fileName)
                    totalBytes += downloadUrlToFile(url, outFile)
                    val progress = (index + 1).toFloat() / ayahUrls.size.toFloat()
                    _progressMap.update { it + (surah.number to progress) }
                }

                val entity = DownloadedSurahEntity(
                    surahNumber = surah.number,
                    surahNameBn = surah.nameBn,
                    surahNameAr = surah.nameAr,
                    localFilePath = surahDir.absolutePath,
                    isAyahBased = true,
                    ayahCount = ayahUrls.size,
                    sizeBytes = totalBytes
                )
                dao.upsertDownloadedSurah(entity)
                _progressMap.update { it - surah.number }
                return@withContext Result.success(entity)
            }

            val surahPatternUrl = if (audioUrlPattern.isNotBlank() && !isAyahPattern) {
                AudioUrlFormatter.formatSurahUrl(audioUrlPattern, surah.number)
            } else ""
            val surahUrl = if (preferPatternOverCachedAudio && surahPatternUrl.isNotBlank()) {
                surahPatternUrl
            } else {
                surah.audioUrl?.takeIf { it.isNotBlank() } ?: surahPatternUrl
            }
            if (!surahUrl.startsWith("http")) {
                return@withContext Result.failure(
                    IllegalStateException("এই সূরার জন্য কোনো যাচাইকৃত অডিও লিংক পাওয়া যায়নি।")
                )
            }

            _progressMap.update { it + (surah.number to 0.05f) }
            val outFile = File(baseDir, "surah_${surah.number}.mp3")
            val sizeBytes = downloadUrlToFile(surahUrl, outFile) { fraction ->
                _progressMap.update { it + (surah.number to fraction.coerceIn(0.05f, 0.99f)) }
            }
            val entity = DownloadedSurahEntity(
                surahNumber = surah.number,
                surahNameBn = surah.nameBn,
                surahNameAr = surah.nameAr,
                localFilePath = outFile.absolutePath,
                isAyahBased = false,
                ayahCount = ayahs.size,
                sizeBytes = sizeBytes
            )
            dao.upsertDownloadedSurah(entity)
            _progressMap.update { it - surah.number }
            Result.success(entity)
        } catch (e: CancellationException) {
            _progressMap.update { it - surah.number }
            throw e
        } catch (e: Exception) {
            _progressMap.update { it - surah.number }
            Result.failure(e)
        }
    }

    suspend fun deleteDownload(entity: DownloadedSurahEntity) = withContext(Dispatchers.IO) {
        val target = File(entity.localFilePath)
        if (target.isDirectory) target.deleteRecursively() else target.delete()
        dao.deleteDownloadedSurah(entity.surahNumber)
    }

    private fun downloadUrlToFile(
        url: String,
        target: File,
        onProgress: ((Float) -> Unit)? = null
    ): Long {
        val request = Request.Builder().url(url).get().build()
        val tempFile = File(target.parentFile, "${target.name}.tmp")
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("ডাউনলোড ব্যর্থ (${response.code})")
            val body = response.body ?: error("খালি অডিও ফাইল")
            val contentLength = body.contentLength()
            var written = 0L
            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        written += read
                        if (contentLength > 0 && onProgress != null) {
                            onProgress(written.toFloat() / contentLength.toFloat())
                        }
                    }
                }
            }
            if (target.exists()) target.delete()
            if (!tempFile.renameTo(target)) {
                tempFile.copyTo(target, overwrite = true)
                tempFile.delete()
            }
            return written
        }
    }
}
