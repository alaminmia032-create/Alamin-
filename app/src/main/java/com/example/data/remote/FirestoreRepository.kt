package com.example.data.remote

import android.content.Context
import com.example.data.model.BookmarkItem
import com.example.data.model.LastReadPosition
import com.example.data.model.ReadingStateDoc
import com.example.data.model.bookmarkDocId
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?
) {
    constructor(context: Context) : this(
        FirebaseRuntime.initializeSafely(context).db,
        FirebaseRuntime.initializeSafely(context).auth
    )

    private fun requireFirestore(): FirebaseFirestore {
        return db ?: throw IllegalStateException("Firebase সংযুক্ত নেই (অফলাইন মোড)।")
    }

    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("Google দিয়ে লগইন করা প্রয়োজন।")
    }

    fun observeBookmarks(userId: String): Flow<List<BookmarkItem>> {
        val firestore = db ?: return flowOf(emptyList())
        return flow {
            val path = "users/$userId/bookmarks"
            emitAll(
                firestore.collection("users").document(userId).collection("bookmarks")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            BookmarkItem::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeLastRead(userId: String): Flow<ReadingStateDoc?> {
        val firestore = db ?: return flowOf(null)
        return flow {
            val path = "users/$userId/reading_state/last_read"
            emitAll(
                firestore.collection("users").document(userId).collection("reading_state").document("last_read")
                    .snapshots()
                    .map { snapshot ->
                        if (!snapshot.exists()) null
                        else snapshot.toObject(
                            ReadingStateDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.GET, path)
                        }
                        throw error
                    }
            )
        }
    }

    suspend fun upsertBookmark(
        userId: String,
        surahNumber: Int,
        ayahNumber: Int,
        surahNameBn: String,
        surahNameAr: String,
        note: String? = null
    ): Result<Unit> {
        val docId = bookmarkDocId(surahNumber, ayahNumber)
        val path = "users/$userId/bookmarks/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "লগইন অ্যাকাউন্ট পরিবর্তিত হয়েছে।" }
            require(surahNumber in 1..114) { "অবৈধ সূরা নম্বর।" }
            require(ayahNumber in 1..286) { "অবৈধ আয়াত নম্বর।" }

            val safeBn = surahNameBn.take(120)
            val safeAr = surahNameAr.take(120)
            val safeNote = note?.trim()?.take(500)?.ifEmpty { null }

            val docRef = requireFirestore().collection("users").document(uid)
                .collection("bookmarks").document(docId)
            val snapshot = docRef.get().await()

            if (snapshot.exists()) {
                val updatePayload = buildMap<String, Any> {
                    put("surahNameBn", safeBn)
                    put("surahNameAr", safeAr)
                    if (safeNote != null) put("note", safeNote)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("surahNumber", surahNumber)
                    put("ayahNumber", ayahNumber)
                    put("surahNameBn", safeBn)
                    put("surahNameAr", safeAr)
                    if (safeNote != null) put("note", safeNote)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBookmark(userId: String, docId: String): Result<Unit> {
        val path = "users/$userId/bookmarks/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "লগইন অ্যাকাউন্ট পরিবর্তিত হয়েছে।" }
            require(docId.isNotBlank()) { "বুকমার্ক আইডি খালি হতে পারবে না।" }
            requireFirestore().collection("users").document(uid)
                .collection("bookmarks").document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLastRead(userId: String, position: LastReadPosition): Result<Unit> {
        val path = "users/$userId/reading_state/last_read"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "লগইন অ্যাকাউন্ট পরিবর্তিত হয়েছে।" }
            require(position.surahNumber in 1..114) { "অবৈধ সূরা নম্বর।" }
            require(position.ayahNumber in 1..286) { "অবৈধ আয়াত নম্বর।" }

            val safeBn = position.surahNameBn.take(120)
            val safeAr = position.surahNameAr.take(120)

            val docRef = requireFirestore().collection("users").document(uid)
                .collection("reading_state").document("last_read")
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "surahNumber" to position.surahNumber,
                        "ayahNumber" to position.ayahNumber,
                        "surahNameBn" to safeBn,
                        "surahNameAr" to safeAr,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "surahNumber" to position.surahNumber,
                        "ayahNumber" to position.ayahNumber,
                        "surahNameBn" to safeBn,
                        "surahNameAr" to safeAr,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
