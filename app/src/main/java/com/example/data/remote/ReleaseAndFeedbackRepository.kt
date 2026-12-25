package com.example.data.remote

import com.example.data.model.AdminConfig
import com.example.data.model.AppReleaseInfoConfig
import com.example.data.model.FeedbackCategory
import com.example.data.model.FeedbackMessageItem
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ReleaseAndFeedbackRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?
) {
    private fun requireFirestore(): FirebaseFirestore {
        return db ?: throw IllegalStateException("Firebase সংযুক্ত নেই (অফলাইন মোড)।")
    }

    private fun requireAdminUid(): String {
        val uid = auth?.currentUser?.uid
        check(AdminConfig.isAdminUid(uid)) {
            "শুধুমাত্র অনুমোদিত অ্যাডমিন এই কাজটি করতে পারবেন।"
        }
        return uid!!
    }

    private fun <T> Flow<T>.handleFirestoreErrors(path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null) handleFirestoreError(toLog, OperationType.LIST, path)
        throw error
    }

    fun observeReleaseInfo(): Flow<AppReleaseInfoConfig?> {
        val firestore = db ?: return flowOf(null)
        return firestore.collection("app_config").document("release_info")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(
                    AppReleaseInfoConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .handleFirestoreErrors("app_config/release_info")
    }

    suspend fun saveReleaseInfo(config: AppReleaseInfoConfig): Result<Unit> {
        val path = "app_config/release_info"
        return try {
            requireAdminUid()
            val shareUrl = config.shareUrl.trim()
            val shareMessage = config.shareMessage.trim()
            val latestCode = config.latestVersionCode
            val latestName = config.latestVersionName.trim()
            val updateMsg = config.updateMessage.trim()
            val downloadUrl = config.downloadUrl.trim()
            val email = config.contactEmail.trim()

            require(shareUrl.isEmpty() || (shareUrl.startsWith("https://") && shareUrl.length <= 400)) {
                "শেয়ার লিংক খালি অথবা সঠিক https:// URL হতে হবে।"
            }
            require(shareMessage.length <= 300) {
                "শেয়ার বার্তা সর্বোচ্চ ৩০০ অক্ষর হতে পারবে।"
            }
            require(latestCode in 1..1_000_000) {
                "versionCode ১ থেকে ১০০০০০০ এর মধ্যে হতে হবে।"
            }
            require(latestName.length <= 40) {
                "ভার্সনের নাম সর্বোচ্চ ৪০ অক্ষর হতে পারবে।"
            }
            require(updateMsg.length <= 600) {
                "আপডেট বার্তা সর্বোচ্চ ৬০০ অক্ষর হতে পারবে।"
            }
            require(downloadUrl.isEmpty() || (downloadUrl.startsWith("https://") && downloadUrl.length <= 400)) {
                "ডাউনলোড লিংক খালি অথবা সঠিক https:// URL হতে হবে।"
            }
            if (config.updateEnabled) {
                require(downloadUrl.startsWith("https://") && downloadUrl.length in 8..400) {
                    "আপডেট নোটিশ চালু করতে সঠিক https:// ডাউনলোড লিংক দিন।"
                }
            }
            require(AppReleaseInfoConfig.isValidOptionalEmail(email)) {
                "সঠিক যোগাযোগের ইমেইল দিন অথবা খালি রাখুন।"
            }

            val ref = requireFirestore().collection("app_config").document("release_info")
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "shareUrl" to shareUrl,
                        "shareMessage" to shareMessage,
                        "updateEnabled" to config.updateEnabled,
                        "latestVersionCode" to latestCode,
                        "latestVersionName" to latestName,
                        "updateMessage" to updateMsg,
                        "downloadUrl" to downloadUrl,
                        "contactEmail" to email,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "shareUrl" to shareUrl,
                        "shareMessage" to shareMessage,
                        "updateEnabled" to config.updateEnabled,
                        "latestVersionCode" to latestCode,
                        "latestVersionName" to latestName,
                        "updateMessage" to updateMsg,
                        "downloadUrl" to downloadUrl,
                        "contactEmail" to email,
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

    suspend fun submitFeedback(
        category: FeedbackCategory,
        subject: String,
        message: String,
        appVersionCode: Int,
        appVersionName: String
    ): Result<Unit> {
        val path = "feedback_messages"
        return try {
            val user = auth?.currentUser
                ?: throw IllegalStateException("ফিডব্যাক পাঠাতে আগে Google দিয়ে লগইন করুন।")
            val cleanSubject = subject.trim()
            val cleanMessage = message.trim()
            val cleanVersionName = appVersionName.trim().ifBlank { "1.0" }.take(40)

            require(cleanSubject.length <= 80) {
                "বিষয় সর্বোচ্চ ৮০ অক্ষরের হতে পারবে।"
            }
            require(cleanMessage.length in 10..800) {
                "ফিডব্যাক বার্তা কমপক্ষে ১০ এবং সর্বোচ্চ ৮০০ অক্ষরের হতে হবে।"
            }

            val firestore = requireFirestore()
            val rateLimitRef = firestore.collection("feedback_rate_limits").document(user.uid)
            val feedbackRef = firestore.collection("feedback_messages").document()

            val batch = firestore.batch()
            batch.set(
                rateLimitRef,
                mapOf("lastSubmittedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                feedbackRef,
                mapOf(
                    "userId" to user.uid,
                    "category" to category.name,
                    "subject" to cleanSubject,
                    "message" to cleanMessage,
                    "appVersionCode" to appVersionCode.coerceIn(1, 1_000_000),
                    "appVersionName" to cleanVersionName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            val mapped = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                IllegalStateException("অনুগ্রহ করে ৬০ সেকেন্ড অপেক্ষা করে আবার ফিডব্যাক পাঠান।", e)
            } else {
                e
            }
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(mapped)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeFeedbackMessages(isAdmin: Boolean): Flow<List<FeedbackMessageItem>> {
        if (!isAdmin) return flowOf(emptyList())
        val firestore = db ?: return flowOf(emptyList())
        return firestore.collection("feedback_messages")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FeedbackMessageItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .handleFirestoreErrors("feedback_messages")
    }

    suspend fun deleteFeedback(feedbackId: String): Result<Unit> {
        val path = "feedback_messages/$feedbackId"
        return try {
            requireAdminUid()
            require(feedbackId.isNotBlank()) { "অবৈধ ফিডব্যাক আইডি।" }
            requireFirestore().collection("feedback_messages").document(feedbackId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
