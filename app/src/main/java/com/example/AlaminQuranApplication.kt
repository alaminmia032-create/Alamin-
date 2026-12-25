package com.example

import android.app.Application
import com.example.data.remote.FirebaseRuntime
import com.example.debug.DebugCrashHandler

class AlaminQuranApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            DebugCrashHandler.install(this)
        }
        FirebaseRuntime.initializeSafely(this)
    }
}
