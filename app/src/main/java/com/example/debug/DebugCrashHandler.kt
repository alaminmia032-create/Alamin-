package com.example.debug

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DebugCrashHandler {
    private const val TAG = "DebugCrashHandler"
    private const val CRASH_FILE_NAME = "last_debug_crash.txt"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (!BuildConfig.DEBUG || installed) return
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                writeCrashLog(appContext, thread, throwable)
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to persist debug crash log", t)
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
        installed = true
    }

    private fun writeCrashLog(context: Context, thread: Thread, throwable: Throwable) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())
        val report = buildString {
            appendLine("=== Alamin কোরআন Debug Crash Report ===")
            appendLine("Time: $timestamp")
            appendLine("App: ${BuildConfig.APPLICATION_ID}")
            appendLine("Version: ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            appendLine("Thread: ${thread.name} (id=${thread.id})")
            appendLine("Exception: ${throwable.javaClass.name}: ${throwable.message}")
            appendLine()
            appendLine("--- Stack Trace ---")
            appendLine(Log.getStackTraceString(throwable))
        }
        val file = File(context.filesDir, CRASH_FILE_NAME)
        file.writeText(report, Charsets.UTF_8)
        Log.e(TAG, "Saved debug crash report to ${file.absolutePath}")
    }

    fun readCrashLog(context: Context): String? {
        if (!BuildConfig.DEBUG) return null
        return try {
            val file = File(context.filesDir, CRASH_FILE_NAME)
            if (file.exists() && file.length() > 0L) {
                file.readText(Charsets.UTF_8).takeIf { it.isNotBlank() }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun clearCrashLog(context: Context) {
        try {
            val file = File(context.filesDir, CRASH_FILE_NAME)
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Throwable) {
            // Ignore cleanup failure
        }
    }
}
