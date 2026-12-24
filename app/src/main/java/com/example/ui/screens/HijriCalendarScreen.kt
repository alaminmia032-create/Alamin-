package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.toBengaliDigits
import com.example.data.remote.HijriDateHelper
import com.example.data.remote.HijriMonthCalendar
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldSoft
import java.util.Calendar

private val GREG_MONTHS_BN = mapOf(
    1 to "জানুয়ারি", 2 to "ফেব্রুয়ারি", 3 to "মার্চ", 4 to "এপ্রিল",
    5 to "মে", 6 to "জুন", 7 to "জুলাই", 8 to "আগস্ট",
    9 to "সেপ্টেম্বর", 10 to "অক্টোবর", 11 to "নভেম্বর", 12 to "ডিসেম্বর"
)

private val WEEKDAYS_BN = mapOf(
    "Saturday" to "শনিবার", "Sunday" to "রবিবার", "Monday" to "সোমবার",
    "Tuesday" to "মঙ্গলবার", "Wednesday" to "বুধবার",
    "Thursday" to "বৃহস্পতিবার", "Friday" to "শুক্রবার"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HijriCalendarScreen(
    calendarData: HijriMonthCalendar?,
    isLoading: Boolean,
    errorMessage: String?,
    hijriDayOffset: Int,
    onBack: () -> Unit,
    onLoadMonth: (month: Int, year: Int) -> Unit,
    onOffsetChange: (Int) -> Unit
) {
    BackHandler(onBack = onBack)

    val now = remember { Calendar.getInstance() }
    val todayDay = now.get(Calendar.DAY_OF_MONTH)
    val todayMonth = now.get(Calendar.MONTH) + 1
    val todayYear = now.get(Calendar.YEAR)

    var viewMonth by remember { mutableIntStateOf(todayMonth) }
    var viewYear by remember { mutableIntStateOf(todayYear) }

    LaunchedEffect(viewMonth, viewYear) {
        if (calendarData == null || calendarData.gregorianMonth != viewMonth || calendarData.gregorianYear != viewYear) {
            onLoadMonth(viewMonth, viewYear)
        }
    }

    val todayEntry = calendarData?.days?.firstOrNull {
        it.gregorianDay == todayDay && it.gregorianMonth == todayMonth && it.gregorianYear == todayYear
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("hijri_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                title = {
                    Text("হিজরি ক্যালেন্ডার", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (todayEntry != null) {
                    item(key = "hijri_today_hero") {
                        val (adjDay, adjMonth, adjYear) = HijriDateHelper.applyOffset(
                            todayEntry.hijriDay, todayEntry.hijriMonthNumber, todayEntry.hijriYear, hijriDayOffset
                        )
                        Surface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldPrimary)))
                                    .padding(18.dp)
                            ) {
                                Column {
                                    Text("আজকের হিজরি তারিখ", style = MaterialTheme.typography.labelMedium, color = GoldSoft)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${toBengaliDigits(adjDay)} ${HijriDateHelper.monthNameBn(adjMonth, todayEntry.hijriMonthName)} ${toBengaliDigits(adjYear)} হিজরি",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldBright
                                    )
                                    if (hijriDayOffset != 0) {
                                        Text(
                                            text = "চাঁদ দেখা সমন্বয়: ${if (hijriDayOffset > 0) "+" else ""}${toBengaliDigits(hijriDayOffset)} দিন",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldSoft
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "hijri_offset_control") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("চাঁদ দেখা অনুযায়ী তারিখ সমন্বয়", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "± ২ দিন পর্যন্ত কম-বেশি করতে পারবেন",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedIconButton(
                                    onClick = { onOffsetChange((hijriDayOffset - 1).coerceIn(-2, 2)) },
                                    enabled = hijriDayOffset > -2,
                                    modifier = Modifier.testTag("hijri_offset_minus")
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "১ দিন কমান")
                                }
                                Text(
                                    text = "${if (hijriDayOffset > 0) "+" else ""}${toBengaliDigits(hijriDayOffset)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                OutlinedIconButton(
                                    onClick = { onOffsetChange((hijriDayOffset + 1).coerceIn(-2, 2)) },
                                    enabled = hijriDayOffset < 2,
                                    modifier = Modifier.testTag("hijri_offset_plus")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "১ দিন বাড়ান")
                                }
                            }
                        }
                    }
                }

                item(key = "hijri_month_nav") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (viewMonth == 1) {
                                    viewMonth = 12
                                    viewYear -= 1
                                } else viewMonth -= 1
                            },
                            modifier = Modifier.testTag("hijri_prev_month")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "আগের মাস")
                        }
                        Text(
                            text = "${GREG_MONTHS_BN[viewMonth] ?: viewMonth} ${toBengaliDigits(viewYear)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = {
                                if (viewMonth == 12) {
                                    viewMonth = 1
                                    viewYear += 1
                                } else viewMonth += 1
                            },
                            modifier = Modifier.testTag("hijri_next_month")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের মাস")
                        }
                    }
                }

                if (isLoading) {
                    item(key = "hijri_loading") {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                } else if (!errorMessage.isNullOrBlank()) {
                    item(key = "hijri_error") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(errorMessage, color = MaterialTheme.colorScheme.onErrorContainer)
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(onClick = { onLoadMonth(viewMonth, viewYear) }) {
                                    Text("পুনরায় চেষ্টা করুন")
                                }
                            }
                        }
                    }
                } else if (calendarData != null) {
                    items(calendarData.days, key = { "${it.gregorianYear}_${it.gregorianMonth}_${it.gregorianDay}" }) { entry ->
                        val isToday = entry.gregorianDay == todayDay &&
                            entry.gregorianMonth == todayMonth &&
                            entry.gregorianYear == todayYear
                        val (adjDay, adjMonth, adjYear) = HijriDateHelper.applyOffset(
                            entry.hijriDay, entry.hijriMonthNumber, entry.hijriYear, hijriDayOffset
                        )
                        val isRamadan = adjMonth == 9
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isToday -> MaterialTheme.colorScheme.primaryContainer
                                isRamadan -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                if (isToday) 1.5.dp else 1.dp,
                                if (isToday) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = toBengaliDigits(entry.gregorianDay),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = WEEKDAYS_BN[entry.weekdayEn] ?: entry.weekdayEn,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${GREG_MONTHS_BN[entry.gregorianMonth] ?: entry.gregorianMonth} ${toBengaliDigits(entry.gregorianYear)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${toBengaliDigits(adjDay)} ${HijriDateHelper.monthNameBn(adjMonth, entry.hijriMonthName)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "${toBengaliDigits(adjYear)} হিজরি",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
