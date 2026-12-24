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
import com.example.data.remote.RamadanTimingsData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

object RamadanReminderScheduler {
    const val CHANNEL_ID = "ramadan_sehri_iftar_channel"
    const val TYPE_SEHRI = "sehri"
    const val TYPE_IFTAR = "iftar"
    private const val EXTRA_TYPE = "extra_ramadan_type"
    private const val REQUEST_SEHRI = 4101
    private const val REQUEST_IFTAR = 4102

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "রমজান সেহরি ও ইফতার রিমাইন্ডার",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "সেহরির শেষ সময় ও ইফতারের সময়ের স্মরণ"
            }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    fun syncAlarms(
        context: Context,
        data: RamadanTimingsData?,
        sehriEnabled: Boolean,
        iftarEnabled: Boolean
    ) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        ensureChannel(appContext)

        scheduleSingle(
            context = appContext,
            alarmManager = alarmManager,
            requestCode = REQUEST_SEHRI,
            type = TYPE_SEHRI,
            rawTime = data?.imsak.orEmpty(),
            enabled = sehriEnabled,
            leadMinutes = 10
        )
        scheduleSingle(
            context = appContext,
            alarmManager = alarmManager,
            requestCode = REQUEST_IFTAR,
            type = TYPE_IFTAR,
            rawTime = data?.maghrib.orEmpty(),
            enabled = iftarEnabled,
            leadMinutes = 0
        )
    }

    private fun scheduleSingle(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        type: String,
        rawTime: String,
        enabled: Boolean,
        leadMinutes: Int
    ) {
        val intent = Intent(context, RamadanReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, type)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val parts = rawTime.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()
        val minute = parts.getOrNull(1)?.toIntOrNull()

        if (!enabled || hour == null || minute == null) {
            alarmManager.cancel(pi)
            return
        }

        val now = Calendar.getInstance()
        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -leadMinutes)
            if (timeInMillis <= now.timeInMillis + 1_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            trigger.timeInMillis,
            pi
        )
    }

    fun postNotification(context: Context, type: String) {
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
        val contentPi = PendingIntent.getActivity(
            appContext,
            if (type == TYPE_SEHRI) 4201 else 4202,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (type == TYPE_SEHRI) "সেহরির শেষ সময় আসন্ন" else "ইফতারের সময় হয়েছে"
        val text = if (type == TYPE_SEHRI) {
            "আর প্রায় ১০ মিনিট পর সেহরির শেষ সময় (ইমসাক) হবে।"
        } else {
            "হানাফি হিসাব অনুযায়ী এখন ইফতারের (মাগরিব) সময় হয়েছে।"
        }

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()
        try {
            NotificationManagerCompat.from(appContext)
                .notify(if (type == TYPE_SEHRI) 4301 else 4302, notification)
        } catch (_: SecurityException) {
        }
    }
}

class RamadanReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra("extra_ramadan_type") ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesRepository(appContext).preferencesFlow.first()
                val shouldPost = (type == RamadanReminderScheduler.TYPE_SEHRI && prefs.sehriReminderEnabled) ||
                    (type == RamadanReminderScheduler.TYPE_IFTAR && prefs.iftarReminderEnabled)
                if (shouldPost) {
                    RamadanReminderScheduler.postNotification(appContext, type)
                    val cached = RamadanTimingsData.fromJsonString(prefs.cachedRamadanJson)
                    RamadanReminderScheduler.syncAlarms(
                        appContext,
                        cached,
                        prefs.sehriReminderEnabled,
                        prefs.iftarReminderEnabled
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
