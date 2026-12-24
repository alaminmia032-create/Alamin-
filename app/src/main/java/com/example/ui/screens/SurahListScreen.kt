package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.BengaliAyahSearchResult
import com.example.data.model.AppBrandingConfig
import com.example.data.model.AppNotice
import com.example.data.model.AppReleaseInfoConfig
import com.example.data.model.DownloadedSurahEntity
import com.example.data.model.HomeCardItem
import com.example.data.model.LastReadPosition
import com.example.data.model.SurahBengaliNames
import com.example.data.model.SurahEntity
import com.example.data.model.toBengaliDigits
import com.example.ui.components.BrandLogoImage
import com.example.ui.components.HomeCardIcon
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldSoft

@Composable
fun SurahListScreen(
    surahs: List<SurahEntity>,
    bengaliSearchResults: List<BengaliAyahSearchResult>,
    totalSurahsCount: Int,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    lastRead: LastReadPosition?,
    lastReadJuzNumber: Int?,
    cachedJuzNumbers: Set<Int>,
    activeNotices: List<AppNotice>,
    isSignedIn: Boolean,
    isAdmin: Boolean = false,
    downloadedMap: Map<Int, DownloadedSurahEntity>,
    downloadProgressMap: Map<Int, Float>,
    isImporting: Boolean,
    isLoadingSurahList: Boolean,
    surahListError: String?,
    onRetryLoadSurahs: () -> Unit,
    onOpenSurah: (Int, Int?) -> Unit,
    onOpenJuz: (Int, Int?, Int?) -> Unit,
    onDownloadSurah: (SurahEntity) -> Unit,
    onImportJsonClick: () -> Unit,
    onConfigureApiClick: () -> Unit,
    onShowSchemaClick: () -> Unit,
    branding: AppBrandingConfig = AppBrandingConfig(),
    homeCards: List<HomeCardItem> = emptyList(),
    onHomeCardClick: (HomeCardItem) -> Unit = {},
    updateNotice: AppReleaseInfoConfig? = null,
    onOpenUpdateDownload: () -> Unit = {},
    onDismissUpdateNotice: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedHomeTab by rememberSaveable { mutableIntStateOf(0) }
    val paraNumbers = androidx.compose.runtime.remember { (1..30).toList() }
    val visibleHomeCards = androidx.compose.runtime.remember(homeCards) {
        homeCards.filter { it.enabled }.sortedBy { it.sortOrder }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val homeCardColumns = if (maxWidth >= 560.dp) 4 else 3
        val homeCardRows = androidx.compose.runtime.remember(visibleHomeCards, homeCardColumns) {
            visibleHomeCards.chunked(homeCardColumns)
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero") {
                EmeraldHeroHeader(
                    branding = branding,
                    totalSurahsCount = totalSurahsCount,
                    isSignedIn = isSignedIn
                )
            }

            if (updateNotice != null) {
                item(key = "update_notice_banner") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_update_notice_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "নতুন আপডেট পাওয়া গেছে" +
                                        if (updateNotice.latestVersionName.isNotBlank())
                                            " (v${updateNotice.latestVersionName})"
                                        else "",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onDismissUpdateNotice,
                                    modifier = Modifier.testTag("home_update_dismiss_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "বন্ধ করুন",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            if (updateNotice.updateMessage.isNotBlank()) {
                                Text(
                                    text = updateNotice.updateMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Button(
                                onClick = onOpenUpdateDownload,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("home_update_download_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("আপডেট ডাউনলোড করুন")
                            }
                        }
                    }
                }
            }

            if (activeNotices.isNotEmpty()) {
                items(activeNotices, key = { "notice_${it.id}" }) { notice ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_notice_banner_${notice.id}")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text(
                                text = notice.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = notice.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            if (lastRead != null) {
                item(key = "last_read") {
                    ContinueReadingCard(
                        lastRead = lastRead,
                        lastReadJuzNumber = lastReadJuzNumber,
                        isSynced = isSignedIn,
                        onClick = {
                            if (lastReadJuzNumber != null) {
                                onOpenJuz(lastReadJuzNumber, lastRead.surahNumber, lastRead.ayahNumber)
                            } else {
                                onOpenSurah(lastRead.surahNumber, lastRead.ayahNumber)
                            }
                        }
                    )
                }
            }

            if (visibleHomeCards.isNotEmpty()) {
                item(key = "dynamic_home_cards") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "সকল ফিচার",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            homeCardRows.forEach { rowCards ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowCards.forEach { card ->
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                            ),
                                            tonalElevation = 1.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    if (card.cardType == "BUILTIN" && card.actionTarget == "PARA_TAB") {
                                                        selectedHomeTab = 1
                                                    } else if (card.cardType == "BUILTIN" && card.actionTarget == "SURAH_TAB") {
                                                        selectedHomeTab = 0
                                                    } else {
                                                        onHomeCardClick(card)
                                                    }
                                                }
                                                .testTag("home_card_${card.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                HomeCardIcon(
                                                    iconKey = card.iconKey,
                                                    iconUrl = card.iconUrl,
                                                    contentDescription = card.title,
                                                    size = 46.dp
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = card.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 2,
                                                    lineHeight = 16.sp
                                                )
                                                if (card.subtitle.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(1.dp))
                                                    Text(
                                                        text = card.subtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2,
                                                        lineHeight = 14.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    repeat(homeCardColumns - rowCards.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "home_tabs") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TabRow(
                        selectedTabIndex = selectedHomeTab,
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary,
                        indicator = { tabPositions ->
                            if (selectedHomeTab < tabPositions.size) {
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedHomeTab]),
                                    color = MaterialTheme.colorScheme.secondary,
                                    height = 3.dp
                                )
                            }
                        }
                    ) {
                        Tab(
                            selected = selectedHomeTab == 0,
                            onClick = { selectedHomeTab = 0 },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_panel_sura),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "সূরা",
                                        fontWeight = if (selectedHomeTab == 0) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            },
                            modifier = Modifier.testTag("home_tab_surah")
                        )
                        Tab(
                            selected = selectedHomeTab == 1,
                            onClick = { selectedHomeTab = 1 },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_panel_para),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "পারা",
                                        fontWeight = if (selectedHomeTab == 1) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            },
                            modifier = Modifier.testTag("home_tab_para")
                        )
                    }
                }
            }

            if (selectedHomeTab == 1) {
                items(paraNumbers, key = { "para_$it" }) { juzNum ->
                    JuzListCard(
                        juzNumber = juzNum,
                        isCachedOffline = cachedJuzNumbers.contains(juzNum),
                        isLastReadJuz = lastReadJuzNumber == juzNum,
                        onClick = { onOpenJuz(juzNum, null, null) }
                    )
                }
            } else {
                if (totalSurahsCount > 0) {
                    item(key = "search_bar") {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("সূরার নাম, নম্বর বা বাংলা অনুবাদের শব্দ খুঁজুন") },
                            leadingIcon = {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_panel_search),
                                    contentDescription = "সার্চ",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cancel)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.secondary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("surah_search_input")
                        )
                    }
                }

                if (isImporting || isLoadingSurahList) {
                    item(key = "importing") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = if (isLoadingSurahList) {
                                        "Al Quran Cloud থেকে ১১৪টি সূরার তালিকা লোড হচ্ছে..."
                                    } else {
                                        "যাচাইকৃত কুরআন ডেটা ইম্পোর্ট হচ্ছে..."
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }

                if (totalSurahsCount == 0 && !isImporting && !isLoadingSurahList) {
                    item(key = "load_error_or_setup") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (surahListError != null) "সূরার তালিকা লোড করা যায়নি" else "Al Quran Cloud থেকে লোড করুন",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = surahListError ?: "ইন্টারনেট সংযোগ চালু রেখে ১১৪টি সূরার তালিকা লোড করুন। একবার লোড হলে অফলাইনেও পড়া যাবে।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onRetryLoadSurahs,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("retry_load_surahs_button")
                                ) {
                                    Text("পুনরায় চেষ্টা করুন")
                                }
                            }
                        }
                    }
                    if (isAdmin) {
                        item(key = "verified_data_card") {
                            VerifiedDataSetupCard(
                                onImportJsonClick = onImportJsonClick,
                                onConfigureApiClick = onConfigureApiClick,
                                onShowSchemaClick = onShowSchemaClick
                            )
                        }
                    }
                } else if (surahs.isEmpty() && bengaliSearchResults.isEmpty() && searchQuery.isNotBlank()) {
                    item(key = "no_search_results") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_panel_search),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "\"$searchQuery\" দিয়ে কোনো সূরা বা বাংলা অনুবাদ পাওয়া যায়নি",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "টিপস: যেসব সূরা অন্তত একবার খোলা হয়েছে, সেগুলোর বাংলা অনুবাদে খোঁজা যায়।",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    if (surahs.isNotEmpty()) {
                        items(surahs, key = { it.number }) { surah ->
                            SurahCard(
                                surah = surah,
                                isDownloaded = downloadedMap.containsKey(surah.number),
                                downloadProgress = downloadProgressMap[surah.number],
                                onClick = { onOpenSurah(surah.number, null) },
                                onDownloadClick = { onDownloadSurah(surah) }
                            )
                        }
                    }
                    if (searchQuery.trim().length >= 2 && bengaliSearchResults.isNotEmpty()) {
                        item(key = "bn_results_header") {
                            Text(
                                text = "বাংলা অনুবাদে মিল পাওয়া গেছে (${toBengaliDigits(bengaliSearchResults.size)}টি)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(
                            items = bengaliSearchResults,
                            key = { "bn_hit_${it.surahNumber}_${it.ayahNumber}" }
                        ) { hit ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSurah(hit.surahNumber, hit.ayahNumber) }
                                    .testTag("bn_search_hit_${hit.surahNumber}_${hit.ayahNumber}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "${SurahBengaliNames.displayName(hit.surahNumber, hit.surahNameBn)} • আয়াত ${toBengaliDigits(hit.ayahNumber)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = hit.textBn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }
}

@Composable
private fun EmeraldHeroHeader(
    branding: AppBrandingConfig,
    totalSurahsCount: Int,
    isSignedIn: Boolean
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val deeperColor = androidx.compose.ui.graphics.lerp(primaryColor, Color.Black, 0.45f)
    val lighterColor = androidx.compose.ui.graphics.lerp(primaryColor, Color.White, 0.12f)
    Surface(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
        tonalElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(deeperColor, primaryColor, lighterColor)
                    )
                )
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandLogoImage(
                    logoUrl = branding.logoUrl,
                    contentDescription = stringResource(R.string.logo_content_desc),
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .border(2.dp, GoldBright, CircleShape)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = branding.appName.ifBlank { stringResource(R.string.app_full_name) },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 21.sp,
                            lineHeight = 27.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = GoldBright,
                        softWrap = true,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (totalSurahsCount > 0) {
                            "${toBengaliDigits(totalSurahsCount)}টি সূরা অফলাইনে সংরক্ষিত"
                        } else {
                            "Al Quran Cloud API সংযুক্ত"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE0F1E6)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = Color(0x33E8C15A),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSignedIn) Icons.Rounded.CloudDone else Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = GoldSoft,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isSignedIn) "ক্লাউড সিঙ্ক সক্রিয়" else "অফলাইন/গেস্ট মোড",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldSoft
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JuzListCard(
    juzNumber: Int,
    isCachedOffline: Boolean,
    isLastReadJuz: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("juz_card_$juzNumber"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (isLastReadJuz) 1.5.dp else 1.dp,
            if (isLastReadJuz) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        tonalElevation = if (isLastReadJuz) 3.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        if (isLastReadJuz) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = toBengaliDigits(juzNumber),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isLastReadJuz) MaterialTheme.colorScheme.onSecondary
                    else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "পারা ${toBengaliDigits(juzNumber)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        isLastReadJuz && isCachedOffline -> "শেষ পড়া • অফলাইনে সংরক্ষিত"
                        isLastReadJuz -> "শেষ পড়া পারা"
                        isCachedOffline -> "অফলাইনে সংরক্ষিত"
                        else -> "পড়তে ট্যাপ করুন (অফলাইনে সংরক্ষিত হবে)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isCachedOffline || isLastReadJuz) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isCachedOffline) {
                Icon(
                    imageVector = Icons.Rounded.OfflinePin,
                    contentDescription = "অফলাইনে সংরক্ষিত",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.ic_panel_para),
                    contentDescription = "পারা",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        }
    }
}

@Composable
private fun ContinueReadingCard(
    lastRead: LastReadPosition,
    lastReadJuzNumber: Int?,
    isSynced: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("continue_reading_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_panel_last_read),
                contentDescription = stringResource(R.string.continue_reading),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.continue_reading),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                )
                val labelPrefix = if (lastReadJuzNumber != null) {
                    "পারা ${toBengaliDigits(lastReadJuzNumber)} • "
                } else ""
                Text(
                    text = "$labelPrefix${SurahBengaliNames.displayName(lastRead.surahNumber, lastRead.surahNameBn)} • আয়াত ${toBengaliDigits(lastRead.ayahNumber)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            if (isSynced) {
                Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = stringResource(R.string.synced_with_cloud),
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun VerifiedDataSetupCard(
    onImportJsonClick: () -> Unit,
    onConfigureApiClick: () -> Unit,
    onShowSchemaClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verified_data_setup_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.verified_data_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.verified_data_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onImportJsonClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("import_json_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.UploadFile,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.import_json_button))
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onConfigureApiClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("configure_api_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.configure_api_button))
            }

            Spacer(modifier = Modifier.height(4.dp))

            TextButton(
                onClick = onShowSchemaClick,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("schema_guide_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.schema_guide_button))
            }
        }
    }
}

@Composable
private fun SurahCard(
    surah: SurahEntity,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("surah_card_${surah.number}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = toBengaliDigits(surah.number),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = SurahBengaliNames.displayName(surah.number, surah.nameBn),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    lineHeight = 21.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (surah.revelationType.isNotBlank()) {
                        val revLabel = when (surah.revelationType.lowercase()) {
                            "meccan" -> "মাক্কী"
                            "medinan" -> "মাদানী"
                            else -> surah.revelationType
                        }
                        Text(
                            text = revLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (surah.totalAyahs > 0) {
                        Text(
                            text = "${toBengaliDigits(surah.totalAyahs)} আয়াত",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (surah.nameAr.isNotBlank()) {
                Text(
                    text = surah.nameAr,
                    fontFamily = AmiriFontFamily,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }

            IconButton(
                onClick = onDownloadClick,
                modifier = Modifier.testTag("download_surah_${surah.number}")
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
                        contentDescription = stringResource(R.string.download_surah),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
