package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.toBengaliDigits
import com.example.data.remote.DeviceLocationHelper
import com.example.data.remote.HijriDateHelper
import com.example.data.remote.RamadanTimingsData
import com.example.reminder.DailyReminderScheduler
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldSoft
import kotlinx.coroutines.delay
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamadanScreen(
    ramadanData: RamadanTimingsData?,
    hijriDayOffset: Int,
    isLoading: Boolean,
    errorMessage: String?,
    sehriReminderEnabled: Boolean,
    iftarReminderEnabled: Boolean,
    onBack: () -> Unit,
    onFetchForCurrentLocation: () -> Unit,
    onToggleReminders: (sehri: Boolean, iftar: Boolean) -> Unit,
    onPermissionMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var hasLocationPermission by remember {
        mutableStateOf(DeviceLocationHelper.hasLocationPermission(context))
    }
    var pendingToggle by remember { mutableStateOf<Pair<Boolean, Boolean>?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) onFetchForCurrentLocation()
        else onPermissionMessage("সেহরি ও ইফতারের সময় আনতে অবস্থানের অনুমতি প্রয়োজন।")
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingToggle
        pendingToggle = null
        if (granted && pending != null) {
            onToggleReminders(pending.first, pending.second)
        } else if (!granted) {
            onPermissionMessage("সেহরি/ইফতার রিমাইন্ডারের জন্য নোটিফিকেশন অনুমতি প্রয়োজন।")
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission && ramadanData == null && !isLoading) {
            onFetchForCurrentLocation()
        }
    }

    fun requestLocation() {
        locationLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    fun handleReminderChange(sehri: Boolean, iftar: Boolean) {
        if (!sehri && !iftar) {
            onToggleReminders(false, false)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingToggle = sehri to iftar
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        onToggleReminders(sehri, iftar)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ramadan_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                title = {
                    Column {
                        Text("রমজান (সেহরি ও ইফতার)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("হানাফি হিসাব (Aladhan API)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { if (hasLocationPermission) onFetchForCurrentLocation() else requestLocation() },
                        modifier = Modifier.testTag("ramadan_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "আপডেট করুন")
                    }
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
                if (ramadanData != null) {
                    item(key = "ramadan_hero") {
                        val (adjDay, adjMonth, adjYear) = HijriDateHelper.applyOffset(
                            ramadanData.hijriDay, ramadanData.hijriMonthNumber, ramadanData.hijriYear, hijriDayOffset
                        )
                        val nextInfo = computeNextRamadanEvent(ramadanData, nowMillis)
                        Surface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldPrimary)))
                                    .padding(20.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "${toBengaliDigits(adjDay)} ${HijriDateHelper.monthNameBn(adjMonth, ramadanData.hijriMonthName)} ${toBengaliDigits(adjYear)} হিজরি",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldBright
                                    )
                                    Text(
                                        text = nextInfo,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = GoldSoft
                                    )
                                    if (ramadanData.dateReadable.isNotBlank()) {
                                        Text(
                                            text = "${ramadanData.dateReadable} • ${"%.3f".format(ramadanData.latitude)}, ${"%.3f".format(ramadanData.longitude)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFE0F1E6)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "ramadan_times_row") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("সেহরির শেষ", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = formatHmBn(ramadanData.imsak),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "ফজর: ${formatHmBn(ramadanData.fajr)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.WbTwilight, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("ইফতারের সময়", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = formatHmBn(ramadanData.maghrib),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "মাগরিবের ওয়াক্ত",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item(key = "ramadan_reminders_card") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("রিমাইন্ডার সেটিংস", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("সেহরি রিমাইন্ডার", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text("সেহরির শেষ সময়ের ১০ মিনিট আগে জানাবে", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = sehriReminderEnabled,
                                        onCheckedChange = { handleReminderChange(it, iftarReminderEnabled) },
                                        modifier = Modifier.testTag("sehri_reminder_switch")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("ইফতার রিমাইন্ডার", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text("ইফতারের (মাগরিব) সময়ে জানাবে", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = iftarReminderEnabled,
                                        onCheckedChange = { handleReminderChange(sehriReminderEnabled, it) },
                                        modifier = Modifier.testTag("iftar_reminder_switch")
                                    )
                                }
                            }
                        }
                    }
                }

                if (!hasLocationPermission && ramadanData == null) {
                    item(key = "ramadan_location_prompt") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(44.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("অবস্থানের অনুমতি দিন", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "আপনার অবস্থান অনুযায়ী সঠিক সেহরি ও ইফতারের সময় আনতে লোকেশন অনুমতি প্রয়োজন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { requestLocation() },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("grant_location_ramadan_button")
                                ) {
                                    Text("অবস্থানের অনুমতি দিন")
                                }
                            }
                        }
                    }
                }

                if (isLoading) {
                    item(key = "ramadan_loading") {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    item(key = "ramadan_error") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(errorMessage, color = MaterialTheme.colorScheme.onErrorContainer)
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(onClick = { if (hasLocationPermission) onFetchForCurrentLocation() else requestLocation() }) {
                                    Text("পুনরায় চেষ্টা করুন")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatHmBn(raw24: String): String {
    val parts = raw24.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull()
    val m = parts.getOrNull(1)?.toIntOrNull()
    return if (h != null && m != null) DailyReminderScheduler.formatTimeBn(h, m) else toBengaliDigits(raw24)
}

private fun computeNextRamadanEvent(data: RamadanTimingsData, nowMillis: Long): String {
    fun todayTimeMs(raw: String): Long? {
        val parts = raw.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val imsakMs = todayTimeMs(data.imsak) ?: return "আজকের সেহরি ও ইফতারের সময়"
    val maghribMs = todayTimeMs(data.maghrib) ?: return "আজকের সেহরি ও ইফতারের সময়"
    val (label, diffMs) = when {
        nowMillis < imsakMs -> "সেহরির শেষ হতে বাকি" to (imsakMs - nowMillis)
        nowMillis < maghribMs -> "ইফতারের সময় হতে বাকি" to (maghribMs - nowMillis)
        else -> "পরবর্তী সেহরি পর্যন্ত বাকি" to (imsakMs + 24 * 60 * 60 * 1000L - nowMillis)
    }
    val totalMin = (diffMs / 60_000L).coerceAtLeast(0L)
    val hrs = totalMin / 60L
    val mins = totalMin % 60L
    return "$label: ${toBengaliDigits(hrs.toInt())} ঘণ্টা ${toBengaliDigits(mins.toInt())} মিনিট"
}
