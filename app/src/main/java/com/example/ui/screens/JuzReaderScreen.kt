package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.data.model.JuzAyahEntity
import com.example.data.model.SurahBengaliNames
import com.example.data.model.bookmarkDocId
import com.example.data.model.toBengaliDigits
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldSoft
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun JuzReaderScreen(
    juzNumber: Int,
    ayahs: List<JuzAyahEntity>,
    isLoading: Boolean,
    errorMessage: String?,
    arabicFontSizeSp: Float,
    bengaliFontSizeSp: Float,
    bookmarkedIds: Set<String>,
    lastReadSurahNumber: Int?,
    lastReadAyahNumber: Int?,
    playbackState: AudioPlaybackState,
    pendingScrollTarget: Pair<Int, Int>?,
    onScrollConsumed: () -> Unit,
    onRetryLoad: () -> Unit,
    onBack: () -> Unit,
    onArabicFontChange: (Float) -> Unit,
    onBengaliFontChange: (Float) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextAyah: () -> Unit,
    onPreviousAyah: () -> Unit,
    onCloseAudio: () -> Unit,
    onToggleBookmark: (JuzAyahEntity, Boolean) -> Unit,
    onMarkLastRead: (JuzAyahEntity) -> Unit,
    onAutoSaveLastRead: (JuzAyahEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val listState = rememberLazyListState()
    var showFontSheet by remember { mutableStateOf(false) }

    // Scroll to saved ayah inside this Para when resuming from Continue Reading
    LaunchedEffect(pendingScrollTarget, ayahs.size) {
        if (pendingScrollTarget != null && ayahs.isNotEmpty()) {
            val (targetSurah, targetAyah) = pendingScrollTarget
            val idx = ayahs.indexOfFirst {
                it.surahNumber == targetSurah && it.ayahNumber == targetAyah
            }
            if (idx >= 0) {
                listState.scrollToItem(idx)
            }
            onScrollConsumed()
        }
    }

    // Automatically remember the user's reading position as they scroll through the Para
    LaunchedEffect(juzNumber, ayahs.size) {
        if (ayahs.isNotEmpty()) {
            snapshotFlow { listState.firstVisibleItemIndex }
                .distinctUntilChanged()
                .debounce(900L)
                .collect { index ->
                    val ayah = ayahs.getOrNull(index)
                    if (ayah != null) {
                        onAutoSaveLastRead(ayah)
                    }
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
                        modifier = Modifier.testTag("juz_reader_back_button")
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
                            text = "পারা ${toBengaliDigits(juzNumber)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = if (ayahs.isNotEmpty()) {
                            "${toBengaliDigits(ayahs.size)}টি আয়াত • অফলাইনে সংরক্ষিত"
                        } else {
                            "Al Quran Cloud"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (ayahs.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.OfflinePin,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 2
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showFontSheet = true },
                        modifier = Modifier.testTag("juz_reader_font_size_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatSize,
                            contentDescription = stringResource(R.string.font_size_title)
                        )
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
            if (isLoading && ayahs.isEmpty()) {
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
                        text = "পারা ${toBengaliDigits(juzNumber)} লোড হচ্ছে...",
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
                        text = errorMessage ?: "এই পারার আয়াত এখনও লোড হয়নি।",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onRetryLoad,
                        modifier = Modifier.testTag("retry_load_juz_button")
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
                    itemsIndexed(
                        items = ayahs,
                        key = { _, item -> "juz_${item.juzNumber}_${item.orderIndex}" }
                    ) { index, ayah ->
                        val isNewSurah = index == 0 || ayahs[index - 1].surahNumber != ayah.surahNumber
                        val docId = bookmarkDocId(ayah.surahNumber, ayah.ayahNumber)
                        val isBookmarked = bookmarkedIds.contains(docId)
                        val isLastRead = lastReadSurahNumber == ayah.surahNumber &&
                            lastReadAyahNumber == ayah.ayahNumber

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (isNewSurah) {
                                JuzSurahBoundaryHeader(
                                    surahNumber = ayah.surahNumber,
                                    surahNameBn = ayah.surahNameBn,
                                    surahNameAr = ayah.surahNameAr
                                )
                            }

                            JuzAyahCard(
                                ayah = ayah,
                                arabicFontSizeSp = arabicFontSizeSp,
                                bengaliFontSizeSp = bengaliFontSizeSp,
                                isBookmarked = isBookmarked,
                                isLastRead = isLastRead,
                                onBookmarkClick = { onToggleBookmark(ayah, isBookmarked) },
                                onMarkLastReadClick = { onMarkLastRead(ayah) },
                                onShareClick = {
                                    val title = "পারা ${toBengaliDigits(juzNumber)} • ${SurahBengaliNames.displayName(ayah.surahNumber, ayah.surahNameBn)} : আয়াত ${toBengaliDigits(ayah.ayahNumber)}"
                                    val shareText = buildString {
                                        appendLine(title)
                                        if (ayah.textAr.isNotBlank()) {
                                            appendLine()
                                            appendLine(ayah.textAr)
                                        }
                                        if (ayah.textBn.isNotBlank()) {
                                            appendLine()
                                            appendLine(ayah.textBn)
                                        }
                                        appendLine()
                                        append("— Alamin এর কোরআন শরীফ")
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, title))
                                }
                            )
                        }
                    }
                    item(key = "juz_reader_bottom_spacer") {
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
                        modifier = Modifier.testTag("juz_reader_arabic_font_slider")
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
                        modifier = Modifier.testTag("juz_reader_bengali_font_slider")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun JuzSurahBoundaryHeader(
    surahNumber: Int,
    surahNameBn: String,
    surahNameAr: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("juz_surah_header_$surahNumber")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldPrimary)))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(GoldBright.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = toBengaliDigits(surahNumber),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = GoldBright
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "সূরা ${SurahBengaliNames.displayName(surahNumber, surahNameBn)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            lineHeight = 20.sp
                        )
                        Text(
                            text = "সূরা নম্বর ${toBengaliDigits(surahNumber)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldSoft
                        )
                    }
                }
                if (surahNameAr.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = surahNameAr,
                        fontFamily = AmiriFontFamily,
                        fontSize = 20.sp,
                        color = GoldBright,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun JuzAyahCard(
    ayah: JuzAyahEntity,
    arabicFontSizeSp: Float,
    bengaliFontSizeSp: Float,
    isBookmarked: Boolean,
    isLastRead: Boolean,
    onBookmarkClick: () -> Unit,
    onMarkLastReadClick: () -> Unit,
    onShareClick: () -> Unit
) {
    val borderColor = if (isLastRead) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("juz_ayah_card_${ayah.surahNumber}_${ayah.ayahNumber}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isLastRead) 1.5.dp else 1.dp, borderColor),
        tonalElevation = if (isLastRead) 3.dp else 1.dp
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
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = toBengaliDigits(ayah.ayahNumber),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (isLastRead) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "শেষ পড়া",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMarkLastReadClick,
                        modifier = Modifier.testTag("juz_last_read_${ayah.surahNumber}_${ayah.ayahNumber}")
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
                        modifier = Modifier.testTag("juz_bookmark_${ayah.surahNumber}_${ayah.ayahNumber}")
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
                        modifier = Modifier.testTag("juz_share_${ayah.surahNumber}_${ayah.ayahNumber}")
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
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = ayah.textAr,
                        fontFamily = AmiriFontFamily,
                        fontSize = arabicFontSizeSp.sp,
                        lineHeight = (arabicFontSizeSp * 1.9f).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (ayah.textBn.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = ayah.textBn,
                    fontSize = bengaliFontSizeSp.sp,
                    lineHeight = (bengaliFontSizeSp * 1.65f).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
