package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.data.local.WordByWordToken
import com.example.data.model.AyahEntity
import com.example.data.model.SurahBengaliNames
import com.example.data.model.SurahEntity
import com.example.data.model.bookmarkDocId
import com.example.data.model.toBengaliDigits
import com.example.ui.components.AyahShareImageDialog
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.components.TajweedColorParser
import com.example.ui.theme.AmiriFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    surah: SurahEntity,
    ayahs: List<AyahEntity>,
    isLoadingAyahs: Boolean,
    ayahsError: String?,
    onRetryLoad: () -> Unit,
    arabicFontSizeSp: Float,
    bengaliFontSizeSp: Float,
    bookmarkedIds: Set<String>,
    lastReadAyah: Int?,
    playbackState: AudioPlaybackState,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    pendingScrollAyah: Int?,
    onScrollConsumed: () -> Unit,
    onBack: () -> Unit,
    onArabicFontChange: (Float) -> Unit,
    onBengaliFontChange: (Float) -> Unit,
    onPlayAyah: (Int) -> Unit,
    onPlayHifzRange: (startAyah: Int, endAyah: Int, repeatCount: Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextAyah: () -> Unit,
    onPreviousAyah: () -> Unit,
    onCloseAudio: () -> Unit,
    onToggleBookmark: (Int, Boolean) -> Unit,
    onMarkLastRead: (Int) -> Unit,
    onDownloadSurah: () -> Unit,
    onOpenTafsir: (() -> Unit)? = null,
    tajweedEnabled: Boolean = false,
    tajweedMap: Map<String, String> = emptyMap(),
    onOpenTajweedSettings: (() -> Unit)? = null,
    wordByWordMap: Map<String, List<WordByWordToken>> = emptyMap(),
    onErrorMessage: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val listState = rememberLazyListState()
    var showFontSheet by remember { mutableStateOf(false) }
    var showHifzSheet by remember { mutableStateOf(false) }
    var shareDialogAyah by remember { mutableStateOf<AyahEntity?>(null) }

    val maxAyahNumber = remember(ayahs, surah.totalAyahs) {
        ayahs.maxOfOrNull { it.ayahNumber } ?: surah.totalAyahs.coerceAtLeast(1)
    }
    var hifzStartAyah by remember(surah.number) { mutableIntStateOf(1) }
    var hifzEndAyah by remember(surah.number, maxAyahNumber) {
        mutableIntStateOf(minOf(5, maxAyahNumber).coerceAtLeast(1))
    }
    var hifzRepeatCount by remember(surah.number) { mutableIntStateOf(3) }
    var hideArabicForTest by remember(surah.number) { mutableStateOf(false) }
    var hideBengaliForTest by remember(surah.number) { mutableStateOf(false) }
    var revealedArabicAyahs by remember(surah.number, hideArabicForTest) { mutableStateOf(setOf<Int>()) }
    var revealedBengaliAyahs by remember(surah.number, hideBengaliForTest) { mutableStateOf(setOf<Int>()) }

    val activeAyahForThisSurah = if (playbackState.currentSurahNumber == surah.number) {
        playbackState.currentAyahNumber
    } else null

    val showHifzBanner = hideArabicForTest || hideBengaliForTest || playbackState.isHifzActive
    val showQuickActionsRow = onOpenTafsir != null || onOpenTajweedSettings != null
    val headerItemCount = (if (showQuickActionsRow) 1 else 0) + (if (showHifzBanner) 1 else 0)

    LaunchedEffect(pendingScrollAyah, ayahs.size, headerItemCount) {
        if (pendingScrollAyah != null && ayahs.isNotEmpty()) {
            val idx = ayahs.indexOfFirst { it.ayahNumber == pendingScrollAyah }
            if (idx >= 0) {
                listState.animateScrollToItem(idx + headerItemCount)
            }
            onScrollConsumed()
        }
    }

    LaunchedEffect(activeAyahForThisSurah, headerItemCount) {
        if (activeAyahForThisSurah != null && ayahs.isNotEmpty()) {
            val idx = ayahs.indexOfFirst { it.ayahNumber == activeAyahForThisSurah }
            if (idx >= 0) {
                listState.animateScrollToItem(idx + headerItemCount)
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = SurahBengaliNames.displayName(surah.number, surah.nameBn),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            lineHeight = 20.sp
                        )
                        if (surah.nameAr.isNotBlank()) {
                            Text(
                                text = surah.nameAr,
                                fontFamily = AmiriFontFamily,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showHifzSheet = true },
                        modifier = Modifier.testTag("reader_hifz_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = "হিফজ মোড",
                            tint = if (hideArabicForTest || hideBengaliForTest || playbackState.isHifzActive) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    IconButton(
                        onClick = { showFontSheet = true },
                        modifier = Modifier.testTag("reader_font_size_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatSize,
                            contentDescription = stringResource(R.string.font_size_title)
                        )
                    }
                    IconButton(
                        onClick = onDownloadSurah,
                        modifier = Modifier.testTag("reader_download_button")
                    ) {
                        when {
                            downloadProgress != null -> CircularProgressIndicator(
                                progress = { downloadProgress },
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            isDownloaded -> Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = stringResource(R.string.downloaded_offline),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            else -> Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.download_surah)
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (playbackState.currentSurahNumber != null) {
                Box(modifier = Modifier.navigationBarsPadding()) {
                    MiniAudioPlayerBar(
                        playbackState = playbackState,
                        onTogglePlayPause = onTogglePlayPause,
                        onPrevious = onPreviousAyah,
                        onNext = onNextAyah,
                        onClose = onCloseAudio
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (isLoadingAyahs && ayahs.isEmpty()) {
                Column(
                    modifier = Modifier
                        .padding(32.dp)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Al Quran Cloud থেকে আরবি, বাংলা ও অডিও লোড হচ্ছে...",
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (ayahs.isEmpty()) {
                Column(
                    modifier = Modifier
                        .padding(32.dp)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = ayahsError ?: "এই সূরার আয়াত এখনও লোড হয়নি।",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    androidx.compose.material3.Button(
                        onClick = onRetryLoad,
                        modifier = Modifier.testTag("retry_load_ayahs_button")
                    ) {
                        Text("পুনরায় চেষ্টা করুন")
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (showQuickActionsRow) {
                        item(key = "reader_quick_actions_row") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (onOpenTafsir != null) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onOpenTafsir() }
                                            .testTag("reader_tafsir_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_panel_tafsir),
                                                contentDescription = "তাফসীর",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "তাফসীর",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2
                                                )
                                                Text(
                                                    text = "উৎস যুক্ত করুন",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2
                                                )
                                            }
                                        }
                                    }
                                }
                                if (onOpenTajweedSettings != null) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (tajweedEnabled) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (tajweedEnabled) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onOpenTajweedSettings() }
                                            .testTag("reader_tajweed_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Palette,
                                                contentDescription = "তাজবিদ রঙিন পাঠ",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "তাজবিদ",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2
                                                )
                                                Text(
                                                    text = if (tajweedEnabled) "চালু আছে" else "বন্ধ আছে",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (showHifzBanner) {
                        item(key = "hifz_active_banner") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showHifzSheet = true }
                                    .testTag("hifz_active_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_panel_hifz),
                                            contentDescription = "হিফজ মোড",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        val statusText = buildString {
                                            if (playbackState.isHifzActive && playbackState.hifzRepeatLabel.isNotBlank()) {
                                                append(playbackState.hifzRepeatLabel)
                                            } else {
                                                append("হিফজ মোড সক্রিয়")
                                            }
                                            if (hideArabicForTest) append(" • আরবি লুকানো")
                                            if (hideBengaliForTest) append(" • বাংলা লুকানো")
                                        }
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    Text(
                                        text = "পরিবর্তন",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    itemsIndexed(ayahs, key = { _, item -> "${item.surahNumber}_${item.ayahNumber}" }) { _, ayah ->
                        val docId = bookmarkDocId(ayah.surahNumber, ayah.ayahNumber)
                        val isBookmarked = bookmarkedIds.contains(docId)
                        val isHighlighted = activeAyahForThisSurah == ayah.ayahNumber
                        val isPlayingThis = isHighlighted && playbackState.isPlaying
                        val isLastRead = lastReadAyah == ayah.ayahNumber
                        val isArabicHidden = hideArabicForTest && !revealedArabicAyahs.contains(ayah.ayahNumber)
                        val isBengaliHidden = hideBengaliForTest && !revealedBengaliAyahs.contains(ayah.ayahNumber)

                        val ayahKey = "${ayah.surahNumber}:${ayah.ayahNumber}"
                        AyahCard(
                            surah = surah,
                            ayah = ayah,
                            arabicFontSizeSp = arabicFontSizeSp,
                            bengaliFontSizeSp = bengaliFontSizeSp,
                            isBookmarked = isBookmarked,
                            isHighlighted = isHighlighted,
                            isPlayingThis = isPlayingThis,
                            isLastRead = isLastRead,
                            isArabicHidden = isArabicHidden,
                            isBengaliHidden = isBengaliHidden,
                            isHideArabicMode = hideArabicForTest,
                            isHideBengaliMode = hideBengaliForTest,
                            tajweedEnabled = tajweedEnabled,
                            tajweedMarkup = tajweedMap[ayahKey],
                            wordByWordTokens = wordByWordMap[ayahKey],
                            onRevealArabic = {
                                revealedArabicAyahs = if (revealedArabicAyahs.contains(ayah.ayahNumber)) {
                                    revealedArabicAyahs - ayah.ayahNumber
                                } else {
                                    revealedArabicAyahs + ayah.ayahNumber
                                }
                            },
                            onRevealBengali = {
                                revealedBengaliAyahs = if (revealedBengaliAyahs.contains(ayah.ayahNumber)) {
                                    revealedBengaliAyahs - ayah.ayahNumber
                                } else {
                                    revealedBengaliAyahs + ayah.ayahNumber
                                }
                            },
                            onPlayClick = {
                                if (isHighlighted) onTogglePlayPause()
                                else onPlayAyah(ayah.ayahNumber)
                            },
                            onBookmarkClick = { onToggleBookmark(ayah.ayahNumber, isBookmarked) },
                            onMarkLastReadClick = { onMarkLastRead(ayah.ayahNumber) },
                            onShareClick = { shareDialogAyah = ayah }
                        )
                    }
                    item(key = "reader_bottom_spacer") {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    if (showFontSheet) {
        ModalBottomSheet(onDismissRequest = { showFontSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.font_size_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.arabic_font_label), style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${toBengaliDigits(arabicFontSizeSp.toInt())} sp",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Slider(
                        value = arabicFontSizeSp,
                        onValueChange = onArabicFontChange,
                        valueRange = 18f..44f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.secondary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("reader_arabic_font_slider")
                    )
                }
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.bengali_font_label), style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${toBengaliDigits(bengaliFontSizeSp.toInt())} sp",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Slider(
                        value = bengaliFontSizeSp,
                        onValueChange = onBengaliFontChange,
                        valueRange = 12f..28f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.secondary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("reader_bengali_font_slider")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showHifzSheet) {
        HifzModeBottomSheet(
            maxAyah = maxAyahNumber,
            startAyah = hifzStartAyah.coerceIn(1, maxAyahNumber),
            endAyah = hifzEndAyah.coerceIn(1, maxAyahNumber),
            repeatCount = hifzRepeatCount,
            hideArabic = hideArabicForTest,
            hideBengali = hideBengaliForTest,
            onStartAyahChange = {
                hifzStartAyah = it.coerceIn(1, maxAyahNumber)
                if (hifzEndAyah < hifzStartAyah) hifzEndAyah = hifzStartAyah
            },
            onEndAyahChange = {
                hifzEndAyah = it.coerceIn(1, maxAyahNumber)
                if (hifzStartAyah > hifzEndAyah) hifzStartAyah = hifzEndAyah
            },
            onRepeatChange = { hifzRepeatCount = it },
            onHideArabicChange = { hideArabicForTest = it },
            onHideBengaliChange = { hideBengaliForTest = it },
            onPlayHifz = {
                showHifzSheet = false
                onPlayHifzRange(hifzStartAyah, hifzEndAyah, hifzRepeatCount)
            },
            onDismiss = { showHifzSheet = false }
        )
    }

    val sharingAyah = shareDialogAyah
    if (sharingAyah != null) {
        AyahShareImageDialog(
            surah = surah,
            ayah = sharingAyah,
            onSharePlainText = {
                val title = "${SurahBengaliNames.displayName(surah.number, surah.nameBn)} : আয়াত ${toBengaliDigits(sharingAyah.ayahNumber)}"
                val shareText = buildString {
                    appendLine(title)
                    if (sharingAyah.textAr.isNotBlank()) {
                        appendLine()
                        appendLine(sharingAyah.textAr)
                    }
                    if (sharingAyah.textBn.isNotBlank()) {
                        appendLine()
                        appendLine(sharingAyah.textBn)
                    }
                    appendLine()
                    append("— Alamin এর কোরআন শরীফ")
                }
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(sendIntent, title))
            },
            onError = onErrorMessage,
            onDismiss = { shareDialogAyah = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HifzModeBottomSheet(
    maxAyah: Int,
    startAyah: Int,
    endAyah: Int,
    repeatCount: Int,
    hideArabic: Boolean,
    hideBengali: Boolean,
    onStartAyahChange: (Int) -> Unit,
    onEndAyahChange: (Int) -> Unit,
    onRepeatChange: (Int) -> Unit,
    onHideArabicChange: (Boolean) -> Unit,
    onHideBengaliChange: (Boolean) -> Unit,
    onPlayHifz: () -> Unit,
    onDismiss: () -> Unit
) {
    val repeatOptions = listOf(1 to "১ বার", 3 to "৩ বার", 5 to "৫ বার", 10 to "১০ বার", -1 to "বারবার")

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_panel_hifz),
                    contentDescription = "হিফজ মোড",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "হিফজ মোড (মুখস্থ ও পুনরাবৃত্তি)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AyahStepperControl(
                    label = "শুরুর আয়াত",
                    value = startAyah,
                    minValue = 1,
                    maxValue = maxAyah,
                    onValueChange = onStartAyahChange,
                    testTagPrefix = "hifz_start",
                    modifier = Modifier.weight(1f)
                )
                AyahStepperControl(
                    label = "শেষের আয়াত",
                    value = endAyah,
                    minValue = 1,
                    maxValue = maxAyah,
                    onValueChange = onEndAyahChange,
                    testTagPrefix = "hifz_end",
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "কতবার শুনবেন",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeatOptions.forEach { (value, label) ->
                        FilterChip(
                            selected = repeatCount == value,
                            onClick = { onRepeatChange(value) },
                            label = { Text(text = label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("hifz_repeat_$value")
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "নিজেকে পরীক্ষা করুন (আয়াতে ট্যাপ করে দেখুন)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (hideArabic) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("আরবি লুকান")
                        }
                        Switch(
                            checked = hideArabic,
                            onCheckedChange = onHideArabicChange,
                            modifier = Modifier.testTag("hifz_hide_arabic_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (hideBengali) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("বাংলা অনুবাদ লুকান")
                        }
                        Switch(
                            checked = hideBengali,
                            onCheckedChange = onHideBengaliChange,
                            modifier = Modifier.testTag("hifz_hide_bengali_switch")
                        )
                    }
                }
            }

            Button(
                onClick = onPlayHifz,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("hifz_play_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val repeatText = if (repeatCount < 0) "বারবার" else "${toBengaliDigits(repeatCount)} বার"
                Text("শুনুন (${toBengaliDigits(startAyah)}–${toBengaliDigits(endAyah)}, $repeatText)")
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun AyahStepperControl(
    label: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedIconButton(
                    onClick = { if (value > minValue) onValueChange(value - 1) },
                    enabled = value > minValue,
                    modifier = Modifier.testTag("${testTagPrefix}_minus")
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "কমান")
                }
                Text(
                    text = toBengaliDigits(value),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                OutlinedIconButton(
                    onClick = { if (value < maxValue) onValueChange(value + 1) },
                    enabled = value < maxValue,
                    modifier = Modifier.testTag("${testTagPrefix}_plus")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "বাড়ান")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahCard(
    surah: SurahEntity,
    ayah: AyahEntity,
    arabicFontSizeSp: Float,
    bengaliFontSizeSp: Float,
    isBookmarked: Boolean,
    isHighlighted: Boolean,
    isPlayingThis: Boolean,
    isLastRead: Boolean,
    isArabicHidden: Boolean,
    isBengaliHidden: Boolean,
    isHideArabicMode: Boolean,
    isHideBengaliMode: Boolean,
    tajweedEnabled: Boolean = false,
    tajweedMarkup: String? = null,
    wordByWordTokens: List<WordByWordToken>? = null,
    onRevealArabic: () -> Unit,
    onRevealBengali: () -> Unit,
    onPlayClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onMarkLastReadClick: () -> Unit,
    onShareClick: () -> Unit
) {
    val containerColor = if (isHighlighted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        isHighlighted -> MaterialTheme.colorScheme.secondary
        isLastRead -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ayah_card_${ayah.surahNumber}_${ayah.ayahNumber}"),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(if (isHighlighted) 2.dp else 1.dp, borderColor),
        tonalElevation = if (isHighlighted) 4.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (isHighlighted) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = toBengaliDigits(ayah.ayahNumber),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isHighlighted) MaterialTheme.colorScheme.onSecondary
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (isHighlighted) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.playing_now),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    } else if (isLastRead) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "শেষ পড়া",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPlayClick,
                        modifier = Modifier.testTag("play_ayah_${ayah.ayahNumber}")
                    ) {
                        Icon(
                            imageVector = if (isPlayingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (isPlayingThis) R.string.pause else R.string.play),
                            tint = if (isHighlighted) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onMarkLastReadClick,
                        modifier = Modifier.testTag("last_read_ayah_${ayah.ayahNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = stringResource(R.string.last_read_saved),
                            tint = if (isLastRead) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onBookmarkClick,
                        modifier = Modifier.testTag("bookmark_ayah_${ayah.ayahNumber}")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = stringResource(R.string.nav_bookmarks),
                            tint = if (isBookmarked) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onShareClick,
                        modifier = Modifier.testTag("share_ayah_${ayah.ayahNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "শেয়ার",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (ayah.textAr.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                if (isArabicHidden) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onRevealArabic)
                            .testTag("reveal_arabic_${ayah.ayahNumber}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = "আরবি দেখুন",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "আরবি লুকানো — দেখতে ট্যাপ করুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        if (tajweedEnabled && !tajweedMarkup.isNullOrBlank()) {
                            val styled = remember(tajweedMarkup) {
                                TajweedColorParser.parseToAnnotatedString(tajweedMarkup)
                            }
                            Text(
                                text = styled,
                                fontFamily = AmiriFontFamily,
                                fontSize = arabicFontSizeSp.sp,
                                lineHeight = (arabicFontSizeSp * 1.9f).sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Right,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isHideArabicMode) Modifier.clickable(onClick = onRevealArabic)
                                        else Modifier
                                    )
                            )
                        } else {
                            Text(
                                text = ayah.textAr,
                                fontFamily = AmiriFontFamily,
                                fontSize = arabicFontSizeSp.sp,
                                lineHeight = (arabicFontSizeSp * 1.9f).sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Right,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isHideArabicMode) Modifier.clickable(onClick = onRevealArabic)
                                        else Modifier
                                    )
                            )
                        }
                    }
                    if (!wordByWordTokens.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                wordByWordTokens.forEach { token ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = token.arabic,
                                                fontFamily = AmiriFontFamily,
                                                fontSize = 18.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (token.meaningBn.isNotBlank()) {
                                                Text(
                                                    text = token.meaningBn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (ayah.textBn.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                if (isBengaliHidden) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onRevealBengali)
                            .testTag("reveal_bengali_${ayah.ayahNumber}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = "বাংলা দেখুন",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "বাংলা অনুবাদ লুকানো — দেখতে ট্যাপ করুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    Text(
                        text = ayah.textBn,
                        fontSize = bengaliFontSizeSp.sp,
                        lineHeight = (bengaliFontSizeSp * 1.65f).sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isHideBengaliMode) Modifier.clickable(onClick = onRevealBengali)
                                else Modifier
                            )
                    )
                }
            }
        }
    }
}
