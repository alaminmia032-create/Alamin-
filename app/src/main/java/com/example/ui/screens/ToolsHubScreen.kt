package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.toBengaliDigits
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright

@Composable
fun ToolsHubScreen(
    dailyGoal: Int,
    todayReadCount: Int,
    uniqueReadCount: Int,
    tasbihCount: Int,
    tasbihTarget: Int,
    tajweedEnabled: Boolean = false,
    hasTafsir: Boolean = false,
    hasDuas: Boolean = false,
    hasAsmaulHusna: Boolean = false,
    hasWordByWord: Boolean = false,
    onOpenPrayerTimes: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenTafsirInfo: () -> Unit,
    onOpenHijriCalendar: () -> Unit = {},
    onOpenRamadan: () -> Unit = {},
    onOpenDuaZikr: () -> Unit = {},
    onOpenAsmaulHusna: () -> Unit = {},
    onOpenWordByWord: () -> Unit = {},
    onOpenTajweed: () -> Unit = {},
    onOpenQuiz: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "tools_header") {
                Column {
                    Text(
                        text = "ইসলামিক টুলস",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "নামাজ, কিবলা, রমজান, হিজরি ক্যালেন্ডার, তাজবিদ ও আরও অনেক কিছু",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "tool_prayer") {
                ToolCard(
                    iconRes = R.drawable.ic_panel_prayer_time,
                    title = "নামাজের সময়",
                    subtitle = "হানাফি হিসাব (Aladhan API) ও ওয়াক্ত রিমাইন্ডার",
                    onClick = onOpenPrayerTimes,
                    testTag = "tool_card_prayer"
                )
            }

            item(key = "tool_qibla") {
                ToolCard(
                    iconRes = R.drawable.ic_panel_qibla,
                    title = "কিবলার দিক",
                    subtitle = "অবস্থান ও ফোনের কম্পাস সেন্সর দিয়ে সঠিক দিক",
                    onClick = onOpenQibla,
                    testTag = "tool_card_qibla"
                )
            }

            item(key = "tool_tasbih") {
                ToolCard(
                    iconRes = R.drawable.ic_panel_tasbih,
                    title = "ডিজিটাল তাসবিহ",
                    subtitle = "গণনা: ${toBengaliDigits(tasbihCount)} / ${toBengaliDigits(tasbihTarget)} • অফলাইনে সংরক্ষিত",
                    onClick = onOpenTasbih,
                    testTag = "tool_card_tasbih"
                )
            }

            item(key = "tool_progress") {
                ToolCard(
                    iconRes = R.drawable.ic_panel_progress,
                    title = "পড়ার অগ্রগতি ও খতম",
                    subtitle = "আজ: ${toBengaliDigits(todayReadCount)}/${toBengaliDigits(dailyGoal)} • মোট: ${toBengaliDigits(uniqueReadCount)}/৬২৩৬ আয়াত",
                    onClick = onOpenProgress,
                    testTag = "tool_card_progress"
                )
            }

            if (hasTafsir) {
                item(key = "tool_tafsir") {
                    ToolCard(
                        iconRes = R.drawable.ic_panel_tafsir,
                        title = "তাফসীর",
                        subtitle = "যাচাইকৃত তাফসীর উৎস সংযুক্ত করুন",
                        onClick = onOpenTafsirInfo,
                        testTag = "tool_card_tafsir"
                    )
                }
            }

            item(key = "tool_hijri") {
                ToolIconCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "হিজরি ক্যালেন্ডার",
                    subtitle = "মাসিক হিজরি ও ইংরেজি তারিখ • চাঁদ দেখা ±২ দিন সমন্বয়",
                    onClick = onOpenHijriCalendar,
                    testTag = "tool_card_hijri"
                )
            }

            item(key = "tool_ramadan") {
                ToolIconCard(
                    icon = Icons.Rounded.NightsStay,
                    title = "রমজান (সেহরি ও ইফতার)",
                    subtitle = "অবস্থান অনুযায়ী সেহরি ও ইফতারের সময় এবং রিমাইন্ডার",
                    onClick = onOpenRamadan,
                    testTag = "tool_card_ramadan"
                )
            }

            if (hasDuas) {
                item(key = "tool_dua_zikr") {
                    ToolIconCard(
                        icon = Icons.Rounded.VolunteerActivism,
                        title = "দোয়া ও যিকির",
                        subtitle = "বিভাগ ও সূত্রসহ দোয়া তালিকা",
                        onClick = onOpenDuaZikr,
                        testTag = "tool_card_dua"
                    )
                }
            }

            if (hasAsmaulHusna) {
                item(key = "tool_asmaul_husna") {
                    ToolIconCard(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "আসমাউল হুসনা (৯৯টি নাম)",
                        subtitle = "উচ্চারণ ও বাংলা অর্থসহ",
                        onClick = onOpenAsmaulHusna,
                        testTag = "tool_card_asmaul_husna"
                    )
                }
            }

            if (hasWordByWord) {
                item(key = "tool_word_by_word") {
                    ToolIconCard(
                        icon = Icons.Rounded.Translate,
                        title = "শব্দে শব্দে অর্থ",
                        subtitle = "প্রতিটি আরবি শব্দের বাংলা অর্থ",
                        onClick = onOpenWordByWord,
                        testTag = "tool_card_word_by_word"
                    )
                }
            }

            item(key = "tool_tajweed") {
                ToolIconCard(
                    icon = Icons.Rounded.Palette,
                    title = "তাজবিদ রঙিন পাঠ",
                    subtitle = "${if (tajweedEnabled) "চালু আছে" else "বন্ধ আছে"} • Al Quran Cloud (quran-tajweed) ও রঙের ব্যাখ্যা",
                    onClick = onOpenTajweed,
                    testTag = "tool_card_tajweed"
                )
            }

            item(key = "tool_quiz") {
                ToolIconCard(
                    icon = Icons.Rounded.Quiz,
                    title = "ইসলামিক কুইজ",
                    subtitle = "অ্যাডমিন প্যানেল থেকে যুক্ত প্রশ্ন ও ব্যাখ্যাসহ অনুশীলন",
                    onClick = onOpenQuiz,
                    testTag = "tool_card_quiz"
                )
            }

            item(key = "tools_bottom_spacer") {
                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }
}

@Composable
private fun ToolCard(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ToolIconCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(EmeraldPrimary, EmeraldDeep)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = GoldBright,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
