package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AdminConfig
import com.example.data.model.AppNotice
import com.example.data.model.QariSource
import com.example.data.model.QariSourceType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAdminUid(): String {
        val uid = auth.currentUser?.uid
        check(AdminConfig.isAdminUid(uid)) {
            "শুধুমাত্র অনুমোদিত অ্যাডমিন এই পরিবর্তন করতে পারবেন।"
        }
        return uid!!
    }

    fun observeNotices(): Flow<List<AppNotice>> =
        db.collection("app_notices")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AppNotice::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null) {
                    handleFirestoreError(toLog, OperationType.LIST, "app_notices")
                }
                throw error
            }

    fun observeQariSources(): Flow<List<QariSource>> =
        db.collection("qari_sources")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    QariSource::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null) {
                    handleFirestoreError(toLog, OperationType.LIST, "qari_sources")
                }
                throw error
            }

    suspend fun saveNotice(
        noticeId: String?,
        title: String,
        message: String,
        active: Boolean
    ): Result<Unit> {
        val targetPath = if (noticeId.isNullOrBlank()) "app_notices" else "app_notices/$noticeId"
        return try {
            requireAdminUid()
            val cleanTitle = title.trim()
            val cleanMessage = message.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) {
                "নোটিশের শিরোনাম ১ থেকে ১২০ অক্ষরের মধ্যে হতে হবে।"
            }
            require(cleanMessage.isNotEmpty() && cleanMessage.length <= 1000) {
                "নোটিশের বিবরণ ১ থেকে ১০০০ অক্ষরের মধ্যে হতে হবে।"
            }

            if (noticeId.isNullOrBlank()) {
                val docRef = db.collection("app_notices").document()
                docRef.set(
                    mapOf(
                        "title" to cleanTitle,
                        "message" to cleanMessage,
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("app_notices").document(noticeId).update(
                    mapOf(
                        "title" to cleanTitle,
                        "message" to cleanMessage,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (noticeId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, targetPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(noticeId: String): Result<Unit> {
        val path = "app_notices/$noticeId"
        return try {
            requireAdminUid()
            require(noticeId.isNotBlank()) { "নোটিশ আইডি খালি হতে পারবে না।" }
            db.collection("app_notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveQariSource(
        qariId: String?,
        name: String,
        audioPattern: String,
        sourceType: QariSourceType,
        active: Boolean
    ): Result<Unit> {
        val targetPath = if (qariId.isNullOrBlank()) "qari_sources" else "qari_sources/$qariId"
        return try {
            requireAdminUid()
            val cleanName = name.trim()
            val cleanPattern = audioPattern.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 120) {
                "ক্বারীর নাম ১ থেকে ১২০ অক্ষরের মধ্যে হতে হবে।"
            }
            require(cleanPattern.startsWith("https://") && cleanPattern.length in 8..300) {
                "সঠিক HTTPS অডিও লিংক দিন (সর্বোচ্চ ৩০০ অক্ষর)।"
            }

            if (qariId.isNullOrBlank()) {
                val docRef = db.collection("qari_sources").document()
                docRef.set(
                    mapOf(
                        "name" to cleanName,
                        "audioPattern" to cleanPattern,
                        "sourceType" to sourceType.name,
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("qari_sources").document(qariId).update(
                    mapOf(
                        "name" to cleanName,
                        "audioPattern" to cleanPattern,
                        "sourceType" to sourceType.name,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (qariId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, targetPath)
            Result.failure(e)
        }
    }

    suspend fun deleteQariSource(qariId: String): Result<Unit> {
        val path = "qari_sources/$qariId"
        return try {
            requireAdminUid()
            require(qariId.isNotBlank()) { "ক্বারী আইডি খালি হতে পারবে না।" }
            db.collection("qari_sources").document(qariId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
