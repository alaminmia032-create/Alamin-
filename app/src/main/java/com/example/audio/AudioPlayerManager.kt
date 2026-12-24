package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.AudioUrlFormatter
import com.example.data.model.AyahEntity
import com.example.data.model.DownloadedSurahEntity
import com.example.data.model.SurahBengaliNames
import com.example.data.model.SurahEntity
import com.example.data.model.toBengaliDigits
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentSurahNumber: Int? = null,
    val currentAyahNumber: Int? = null,
    val currentSurahNameBn: String = "",
    val currentTitle: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val isOfflinePlayback: Boolean = false,
    val isHifzActive: Boolean = false,
    val hifzRepeatLabel: String = "",
    val errorMessage: String? = null
)

class AudioPlayerManager(private val context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var pendingAction: ((MediaController) -> Unit)? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startProgressUpdates() else stopProgressUpdates()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = controller?.duration?.coerceAtLeast(0L) ?: it.durationMs
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncCurrentMediaItem(mediaItem)
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "অডিও চালানো যায়নি। লিংক বা ইন্টারনেট সংযোগ যাচাই করুন।"
                )
            }
        }
    }

    private fun ensureController(onReady: (MediaController) -> Unit) {
        val existing = controller
        if (existing != null && existing.isConnected) {
            onReady(existing)
            return
        }
        pendingAction = onReady
        if (controllerFuture != null) return

        val token = SessionToken(appContext, ComponentName(appContext, QuranPlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val mediaController = future.get()
                    controller = mediaController
                    mediaController.addListener(playerListener)
                    pendingAction?.invoke(mediaController)
                    pendingAction = null
                } catch (e: Exception) {
                    _state.update {
                        it.copy(errorMessage = "প্লেয়ার সার্ভিস চালু করা যায়নি: ${e.localizedMessage ?: "ত্রুটি"}")
                    }
                    controllerFuture = null
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    fun playSurahFromAyah(
        surah: SurahEntity,
        ayahs: List<AyahEntity>,
        startAyahNumber: Int,
        audioUrlPattern: String,
        downloadedSurah: DownloadedSurahEntity?,
        overrideAyahAudioUrls: Map<Int, String>? = null,
        preferPatternOverCachedAudio: Boolean = false
    ): Boolean {
        val mediaItems = buildMediaItems(
            surah = surah,
            ayahs = ayahs,
            audioUrlPattern = audioUrlPattern,
            downloadedSurah = downloadedSurah,
            overrideAyahAudioUrls = overrideAyahAudioUrls,
            preferPatternOverCachedAudio = preferPatternOverCachedAudio
        )
        if (mediaItems.isEmpty()) {
            return false
        }

        val startIndex = mediaItems.indexOfFirst {
            it.mediaMetadata.extras?.getInt(EXTRA_AYAH_NUMBER, -1) == startAyahNumber
        }.coerceAtLeast(0)

        val isOffline = overrideAyahAudioUrls == null &&
            !preferPatternOverCachedAudio &&
            downloadedSurah != null &&
            File(downloadedSurah.localFilePath).exists()
        _state.update {
            it.copy(
                errorMessage = null,
                isOfflinePlayback = isOffline,
                isHifzActive = false,
                hifzRepeatLabel = ""
            )
        }

        ensureController { player ->
            player.repeatMode = Player.REPEAT_MODE_OFF
            player.setMediaItems(mediaItems, startIndex, 0L)
            player.prepare()
            player.play()
            syncCurrentMediaItem(player.currentMediaItem)
        }
        return true
    }

    fun playHifzRange(
        surah: SurahEntity,
        ayahs: List<AyahEntity>,
        startAyahNumber: Int,
        endAyahNumber: Int,
        repeatCount: Int, // -1 means infinite loop
        audioUrlPattern: String,
        downloadedSurah: DownloadedSurahEntity?,
        overrideAyahAudioUrls: Map<Int, String>? = null,
        preferPatternOverCachedAudio: Boolean = false
    ): Boolean {
        val allItems = buildMediaItems(
            surah = surah,
            ayahs = ayahs,
            audioUrlPattern = audioUrlPattern,
            downloadedSurah = downloadedSurah,
            overrideAyahAudioUrls = overrideAyahAudioUrls,
            preferPatternOverCachedAudio = preferPatternOverCachedAudio
        )
        if (allItems.isEmpty()) return false

        val lo = minOf(startAyahNumber, endAyahNumber)
        val hi = maxOf(startAyahNumber, endAyahNumber)
        val rangeItems = allItems.filter { item ->
            val num = item.mediaMetadata.extras?.getInt(EXTRA_AYAH_NUMBER, -1) ?: -1
            num in lo..hi
        }
        if (rangeItems.isEmpty()) return false

        val isInfinite = repeatCount < 0
        val effectiveRepeat = if (isInfinite) 1 else repeatCount.coerceIn(1, 20)
        // Build distinct MediaItem instances with unique mediaIds so Media3 transitions cleanly on every repeat
        val playlist = if (isInfinite) {
            rangeItems
        } else {
            val repeated = ArrayList<MediaItem>(rangeItems.size * effectiveRepeat)
            for (round in 1..effectiveRepeat) {
                for (item in rangeItems) {
                    repeated.add(
                        item.buildUpon()
                            .setMediaId("${item.mediaId}_r$round")
                            .build()
                    )
                }
            }
            repeated
        }

        val label = if (isInfinite) "হিফজ: ${toBengaliDigits(lo)}–${toBengaliDigits(hi)} (বারবার)"
        else "হিফজ: ${toBengaliDigits(lo)}–${toBengaliDigits(hi)} (${toBengaliDigits(effectiveRepeat)} বার)"

        val isOffline = overrideAyahAudioUrls == null &&
            !preferPatternOverCachedAudio &&
            downloadedSurah != null &&
            File(downloadedSurah.localFilePath).exists()
        _state.update {
            it.copy(
                errorMessage = null,
                isOfflinePlayback = isOffline,
                isHifzActive = true,
                hifzRepeatLabel = label
            )
        }

        ensureController { player ->
            player.repeatMode = if (isInfinite) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
            player.setMediaItems(playlist, 0, 0L)
            player.prepare()
            player.play()
            syncCurrentMediaItem(player.currentMediaItem)
        }
        return true
    }

    private fun buildMediaItems(
        surah: SurahEntity,
        ayahs: List<AyahEntity>,
        audioUrlPattern: String,
        downloadedSurah: DownloadedSurahEntity?,
        overrideAyahAudioUrls: Map<Int, String>? = null,
        preferPatternOverCachedAudio: Boolean = false
    ): List<MediaItem> {
        val items = mutableListOf<MediaItem>()

        // 1. Prefer offline downloaded files when not explicitly overriding with another Qari
        if (overrideAyahAudioUrls == null && !preferPatternOverCachedAudio && downloadedSurah != null) {
            val localTarget = File(downloadedSurah.localFilePath)
            if (downloadedSurah.isAyahBased && localTarget.isDirectory) {
                for (ayah in ayahs) {
                    val f = File(localTarget, "${surah.number.toString().padStart(3, '0')}${ayah.ayahNumber.toString().padStart(3, '0')}.mp3")
                    if (f.exists() && f.length() > 0L) {
                        items.add(createMediaItem(surah, ayah.ayahNumber, Uri.fromFile(f).toString()))
                    }
                }
                if (items.isNotEmpty()) return items
            } else if (!downloadedSurah.isAyahBased && localTarget.isFile && localTarget.length() > 0L) {
                return listOf(createMediaItem(surah, 1, Uri.fromFile(localTarget).toString()))
            }
        }

        // 2. Per-ayah URLs from selected Qari override, custom pattern, or cached audio
        val hasAyahPattern = AudioUrlFormatter.isAyahPattern(audioUrlPattern)
        for (ayah in ayahs) {
            val overrideUrl = overrideAyahAudioUrls?.get(ayah.ayahNumber)?.takeIf { it.isNotBlank() }
            val patternUrl = if (hasAyahPattern) {
                AudioUrlFormatter.formatAyahUrl(audioUrlPattern, surah.number, ayah.ayahNumber)
            } else ""
            val resolvedUrl = overrideUrl
                ?: if (preferPatternOverCachedAudio && patternUrl.isNotBlank()) {
                    patternUrl
                } else {
                    ayah.audioUrl?.takeIf { it.isNotBlank() } ?: patternUrl
                }
            if (resolvedUrl.isNotBlank()) {
                items.add(createMediaItem(surah, ayah.ayahNumber, resolvedUrl))
            }
        }
        if (items.isNotEmpty()) return items

        // 3. Fallback: whole-surah audio URL from pattern or imported data
        val surahPatternUrl = if (audioUrlPattern.isNotBlank() && !hasAyahPattern) {
            AudioUrlFormatter.formatSurahUrl(audioUrlPattern, surah.number)
        } else ""
        val surahUrl = if (preferPatternOverCachedAudio && surahPatternUrl.isNotBlank()) {
            surahPatternUrl
        } else {
            surah.audioUrl?.takeIf { it.isNotBlank() } ?: surahPatternUrl
        }
        if (surahUrl.isNotBlank()) {
            return listOf(createMediaItem(surah, 1, surahUrl))
        }

        return emptyList()
    }

    private fun createMediaItem(surah: SurahEntity, ayahNumber: Int, uriString: String): MediaItem {
        val labelBn = SurahBengaliNames.displayName(surah.number, surah.nameBn)
        val title = "$labelBn • আয়াত ${toBengaliDigits(ayahNumber)}"
        val extras = Bundle().apply {
            putInt(EXTRA_SURAH_NUMBER, surah.number)
            putInt(EXTRA_AYAH_NUMBER, ayahNumber)
            putString(EXTRA_SURAH_NAME_BN, labelBn)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist("Alamin এর কোরআন শরীফ")
            .setAlbumTitle(surah.nameAr.ifBlank { labelBn })
            .setExtras(extras)
            .build()

        return MediaItem.Builder()
            .setMediaId("${surah.number}_$ayahNumber")
            .setUri(uriString)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun syncCurrentMediaItem(mediaItem: MediaItem?) {
        val p = controller
        val extras = mediaItem?.mediaMetadata?.extras
        val surahNum = extras?.getInt(EXTRA_SURAH_NUMBER, -1)?.takeIf { it > 0 }
        val ayahNum = extras?.getInt(EXTRA_AYAH_NUMBER, -1)?.takeIf { it > 0 }
        val surahName = extras?.getString(EXTRA_SURAH_NAME_BN).orEmpty()
        _state.update {
            it.copy(
                currentSurahNumber = surahNum ?: it.currentSurahNumber,
                currentAyahNumber = ayahNum ?: it.currentAyahNumber,
                currentSurahNameBn = surahName.ifBlank { it.currentSurahNameBn },
                currentTitle = mediaItem?.mediaMetadata?.title?.toString() ?: it.currentTitle,
                hasPrevious = p?.hasPreviousMediaItem() == true,
                hasNext = p?.hasNextMediaItem() == true,
                durationMs = p?.duration?.coerceAtLeast(0L) ?: 0L,
                positionMs = p?.currentPosition?.coerceAtLeast(0L) ?: 0L
            )
        }
    }

    fun togglePlayPause() {
        val p = controller ?: return
        if (p.isPlaying) {
            p.pause()
        } else {
            p.play()
        }
    }

    fun nextAyah() {
        val p = controller ?: return
        if (p.hasNextMediaItem()) {
            p.seekToNextMediaItem()
            p.play()
        }
    }

    fun previousAyah() {
        val p = controller ?: return
        if (p.hasPreviousMediaItem()) {
            p.seekToPreviousMediaItem()
            p.play()
        } else {
            p.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun stopAndClear() {
        controller?.stop()
        controller?.clearMediaItems()
        stopProgressUpdates()
        _state.value = AudioPlaybackState()
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val p = controller
                if (p != null) {
                    _state.update {
                        it.copy(
                            positionMs = p.currentPosition.coerceAtLeast(0L),
                            durationMs = p.duration.coerceAtLeast(0L),
                            hasPrevious = p.hasPreviousMediaItem(),
                            hasNext = p.hasNextMediaItem()
                        )
                    }
                }
                delay(400L)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        stopProgressUpdates()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        controllerFuture = null
    }

    companion object {
        private const val EXTRA_SURAH_NUMBER = "extra_surah_number"
        private const val EXTRA_AYAH_NUMBER = "extra_ayah_number"
        private const val EXTRA_SURAH_NAME_BN = "extra_surah_name_bn"
    }
}
