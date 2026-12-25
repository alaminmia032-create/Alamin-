package com.example.data.remote

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

data class FirebaseServices(
    val db: FirebaseFirestore?,
    val auth: FirebaseAuth?,
    val isAvailable: Boolean,
    val errorMessage: String? = null
)

object FirebaseRuntime {
    private const val TAG = "FirebaseRuntime"
    private const val OFFLINE_MSG = "Firebase সংযুক্ত নেই (অফলাইন মোডে চলছে)।"

    @Volatile
    private var cached: FirebaseServices? = null

    fun initializeSafely(context: Context): FirebaseServices {
        cached?.let { return it }
        return synchronized(this) {
            cached?.let { return it }
            val appCtx = context.applicationContext
            val services = try {
                val apps = FirebaseApp.getApps(appCtx)
                val firebaseApp = if (apps.isEmpty()) {
                    FirebaseApp.initializeApp(appCtx)
                } else {
                    apps.first()
                }
                if (firebaseApp == null) {
                    Log.w(TAG, "FirebaseApp is not configured; continuing in offline mode.")
                    FirebaseServices(
                        db = null,
                        auth = null,
                        isAvailable = false,
                        errorMessage = OFFLINE_MSG
                    )
                } else {
                    val auth = try {
                        Firebase.auth
                    } catch (t: Throwable) {
                        Log.w(TAG, "FirebaseAuth init failed; continuing without auth.", t)
                        null
                    }
                    val db = try {
                        val dbIdRes = appCtx.resources.getIdentifier(
                            "firestore_database_id",
                            "string",
                            appCtx.packageName
                        )
                        val dbId = if (dbIdRes != 0) appCtx.getString(dbIdRes).trim() else ""
                        if (dbId.isNotEmpty()) {
                            FirebaseFirestore.getInstance(firebaseApp, dbId)
                        } else {
                            FirebaseFirestore.getInstance(firebaseApp)
                        }
                    } catch (t: Throwable) {
                        Log.w(TAG, "Firestore init failed; continuing in offline mode.", t)
                        null
                    }
                    FirebaseServices(
                        db = db,
                        auth = auth,
                        isAvailable = db != null || auth != null,
                        errorMessage = if (db == null && auth == null) OFFLINE_MSG else null
                    )
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Firebase initialization failed; continuing in offline mode.", t)
                FirebaseServices(
                    db = null,
                    auth = null,
                    isAvailable = false,
                    errorMessage = t.message?.takeIf { it.isNotBlank() }?.let {
                        "$OFFLINE_MSG ($it)"
                    } ?: OFFLINE_MSG
                )
            }
            cached = services
            services
        }
    }

    fun getAuthOrNull(context: Context): FirebaseAuth? = initializeSafely(context).auth

    fun getFirestoreOrNull(context: Context): FirebaseFirestore? = initializeSafely(context).db
}
