package com.example.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.PreferencesRepository
import com.example.data.remote.PrayerTimesData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

object PrayerReminderScheduler {
    const val CHANNEL_ID = "prayer_times_reminder_channel"
    private const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    private const val EXTRA_PRAYER_NAME_BN = "extra_prayer_name_bn"

    val PRAYER_LIST = listOf(
        "Fajr" to "ফজর",
        "Dhuhr" to "যোহর",
        "Asr" to "আসর",
        "Maghrib" to "মাগরিব",
        "Isha" to "ইশা"
    )

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "নামাজের সময়ের রিমাইন্ডার",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "প্রতিদিন নির্ধারিত ওয়াক্তে নামাজের সময়ের স্মরণ"
            }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    fun syncAlarms(
        context: Context,
        prayerData: PrayerTimesData?,
        enabledPrayers: Set<String>
    ) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        ensureChannel(appContext)

        PRAYER_LIST.forEachIndexed { idx, (key, nameBn) ->
            val requestCode = 3100 + idx
            val intent = Intent(appContext, PrayerReminderReceiver::class.java).apply {
                putExtra(EXTRA_PRAYER_KEY, key)
                putExtra(EXTRA_PRAYER_NAME_BN, nameBn)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                appContext,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val rawTime = prayerData?.timeForPrayer(key).orEmpty()
            val parts = rawTime.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()
            val minute = parts.getOrNull(1)?.toIntOrNull()

            if (!enabledPrayers.contains(key) || hour == null || minute == null) {
                alarmManager.cancel(pendingIntent)
            } else {
                val now = Calendar.getInstance()
                val trigger = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                    set(Calendar.MINUTE, minute.coerceIn(0, 59))
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= now.timeInMillis + 1_000L) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    trigger.timeInMillis,
                    pendingIntent
                )
            }
        }
    }

    fun postNotification(context: Context, prayerKey: String, prayerNameBn: String) {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(appContext)
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            appContext,
            3200 + prayerKey.hashCode().and(0xFF),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$prayerNameBn নামাজের ওয়াক্ত হয়েছে")
            .setContentText("হানাফি হিসাব অনুযায়ী এখন $prayerNameBn নামাজের সময়।")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(appContext)
                .notify(3300 + prayerKey.hashCode().and(0xFF), notification)
        } catch (_: SecurityException) {
        }
    }
}

class PrayerReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerKey = intent.getStringExtra("extra_prayer_key") ?: return
        val prayerNameBn = intent.getStringExtra("extra_prayer_name_bn") ?: prayerKey
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesRepository(appContext).preferencesFlow.first()
                if (prefs.enabledPrayerReminders.contains(prayerKey)) {
                    PrayerReminderScheduler.postNotification(appContext, prayerKey, prayerNameBn)
                    val cached = PrayerTimesData.fromJsonString(prefs.cachedPrayerTimesJson)
                    PrayerReminderScheduler.syncAlarms(
                        appContext,
                        cached,
                        prefs.enabledPrayerReminders
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
