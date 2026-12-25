package com.example.data.remote

import com.example.data.model.AdminConfig
import com.example.data.model.AppBrandingConfig
import com.example.data.model.CloudDuaItem
import com.example.data.model.HomeCardItem
import com.example.data.model.HomeCardType
import com.example.data.model.QuizQuestionItem
import com.example.data.model.ThemePreset
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminContentRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?
) {
    private fun requireFirestore(): FirebaseFirestore {
        return db ?: throw IllegalStateException("Firebase সংযুক্ত নেই (অফলাইন মোড)।")
    }

    private fun requireAdminUid(): String {
        val uid = auth?.currentUser?.uid
        check(AdminConfig.isAdminUid(uid)) {
            "শুধুমাত্র অনুমোদিত অ্যাডমিন এই পরিবর্তন করতে পারবেন।"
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

    fun observeBranding(): Flow<AppBrandingConfig?> {
        val firestore = db ?: return flowOf(null)
        return firestore.collection("app_config").document("branding")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(
                    AppBrandingConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .handleFirestoreErrors("app_config/branding")
    }

    fun observeHomeCards(): Flow<List<HomeCardItem>> {
        val firestore = db ?: return flowOf(emptyList())
        return firestore.collection("home_cards")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    HomeCardItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.sortOrder }
            }
            .handleFirestoreErrors("home_cards")
    }

    fun observeCloudDuas(): Flow<List<CloudDuaItem>> {
        val firestore = db ?: return flowOf(emptyList())
        return firestore.collection("app_duas")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CloudDuaItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.sortOrder }
            }
            .handleFirestoreErrors("app_duas")
    }

    fun observeQuizzes(): Flow<List<QuizQuestionItem>> {
        val firestore = db ?: return flowOf(emptyList())
        return firestore.collection("app_quizzes")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    QuizQuestionItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.sortOrder }
            }
            .handleFirestoreErrors("app_quizzes")
    }

    suspend fun saveBranding(config: AppBrandingConfig): Result<Unit> {
        val path = "app_config/branding"
        return try {
            requireAdminUid()
            val name = config.appName.trim()
            val logo = config.logoUrl.trim()
            val preset = ThemePreset.fromRaw(config.themePreset).name
            val primary = config.primaryColorHex.trim()
            val accent = config.accentColorHex.trim()

            require(name.isNotEmpty() && name.length <= 80) {
                "অ্যাপের নাম ১ থেকে ৮০ অক্ষরের মধ্যে হতে হবে।"
            }
            require(logo.isEmpty() || (logo.startsWith("https://") && logo.length <= 400)) {
                "লোগো লিংক খালি অথবা সঠিক https:// URL হতে হবে (সর্বোচ্চ ৪০০ অক্ষর)।"
            }
            require(AppBrandingConfig.isValidHexColor(primary)) {
                "সঠিক প্রাইমারি হেক্স রং দিন (যেমন #0A5C36)।"
            }
            require(AppBrandingConfig.isValidHexColor(accent)) {
                "সঠিক অ্যাকসেন্ট হেক্স রং দিন (যেমন #C89B2B)।"
            }

            val ref = requireFirestore().collection("app_config").document("branding")
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "appName" to name,
                        "logoUrl" to logo,
                        "themePreset" to preset,
                        "primaryColorHex" to primary,
                        "accentColorHex" to accent,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "appName" to name,
                        "logoUrl" to logo,
                        "themePreset" to preset,
                        "primaryColorHex" to primary,
                        "accentColorHex" to accent,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveHomeCard(item: HomeCardItem): Result<Unit> {
        val isCreate = item.id.isBlank()
        val path = if (isCreate) "home_cards" else "home_cards/${item.id}"
        return try {
            requireAdminUid()
            val title = item.title.trim()
            val subtitle = item.subtitle.trim()
            val iconKey = item.iconKey.trim().ifBlank { "article" }.take(40)
            val iconUrl = item.iconUrl.trim()
            val order = item.sortOrder.coerceIn(0, 999)
            val type = HomeCardType.fromRaw(item.cardType)
            val target = item.actionTarget.trim()
            val content = item.pageContent.trim()

            require(title.isNotEmpty() && title.length <= 80) {
                "কার্ডের নাম ১ থেকে ৮০ অক্ষরের মধ্যে হতে হবে।"
            }
            require(subtitle.length <= 160) {
                "উপশিরোনাম সর্বোচ্চ ১৬০ অক্ষর হতে পারবে।"
            }
            require(iconUrl.isEmpty() || (iconUrl.startsWith("https://") && iconUrl.length <= 400)) {
                "আইকন ছবির লিংক খালি অথবা সঠিক https:// URL হতে হবে।"
            }
            if (type == HomeCardType.WEB_LINK) {
                require(target.startsWith("https://") && target.length in 8..400) {
                    "ওয়েব লিংক অবশ্যই https:// দিয়ে শুরু হতে হবে।"
                }
            }
            require(content.length <= 8000) {
                "লেখার পাতা সর্বোচ্চ ৮০০০ অক্ষরের হতে পারবে।"
            }

            val firestore = requireFirestore()
            if (isCreate) {
                firestore.collection("home_cards").document().set(
                    mapOf(
                        "title" to title,
                        "subtitle" to subtitle,
                        "iconKey" to iconKey,
                        "iconUrl" to iconUrl,
                        "sortOrder" to order,
                        "enabled" to item.enabled,
                        "cardType" to type.name,
                        "actionTarget" to target,
                        "pageContent" to content,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                firestore.collection("home_cards").document(item.id).update(
                    mapOf(
                        "title" to title,
                        "subtitle" to subtitle,
                        "iconKey" to iconKey,
                        "iconUrl" to iconUrl,
                        "sortOrder" to order,
                        "enabled" to item.enabled,
                        "cardType" to type.name,
                        "actionTarget" to target,
                        "pageContent" to content,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHomeCard(cardId: String): Result<Unit> {
        val path = "home_cards/$cardId"
        return try {
            requireAdminUid()
            require(cardId.isNotBlank()) { "কার্ড আইডি খালি।" }
            requireFirestore().collection("home_cards").document(cardId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedDefaultHomeCardsIfEmpty(current: List<HomeCardItem>): Result<Unit> {
        return try {
            requireAdminUid()
            if (current.isNotEmpty()) return Result.success(Unit)
            val firestore = requireFirestore()
            val batch = firestore.batch()
            HomeCardItem.DEFAULT_HOME_CARDS.forEachIndexed { idx, card ->
                val ref = firestore.collection("home_cards").document(card.id)
                batch.set(
                    ref,
                    mapOf(
                        "title" to card.title,
                        "subtitle" to card.subtitle,
                        "iconKey" to card.iconKey,
                        "iconUrl" to "",
                        "sortOrder" to idx,
                        "enabled" to card.enabled,
                        "cardType" to card.cardType,
                        "actionTarget" to card.actionTarget,
                        "pageContent" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "home_cards")
            Result.failure(e)
        }
    }

    suspend fun saveCloudDua(item: CloudDuaItem): Result<Unit> {
        val isCreate = item.id.isBlank()
        val path = if (isCreate) "app_duas" else "app_duas/${item.id}"
        return try {
            requireAdminUid()
            val category = item.category.trim().ifBlank { "সাধারণ" }.take(60)
            val title = item.title.trim()
            val arabic = item.arabic.trim()
            val translit = item.transliteration.trim()
            val bn = item.translationBn.trim()
            val ref = item.reference.trim()
            val order = item.sortOrder.coerceIn(0, 999)

            require(title.isNotEmpty() && title.length <= 120) { "দোয়ার শিরোনাম ১ থেকে ১২০ অক্ষর হতে হবে।" }
            require(arabic.length <= 2000 && translit.length <= 1500 && bn.length <= 2000 && ref.length <= 300) {
                "দোয়ার লেখা অনুমোদিত সীমার বেশি।"
            }

            val firestore = requireFirestore()
            if (isCreate) {
                firestore.collection("app_duas").document().set(
                    mapOf(
                        "category" to category,
                        "title" to title,
                        "arabic" to arabic,
                        "transliteration" to translit,
                        "translationBn" to bn,
                        "reference" to ref,
                        "active" to item.active,
                        "sortOrder" to order,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                firestore.collection("app_duas").document(item.id).update(
                    mapOf(
                        "category" to category,
                        "title" to title,
                        "arabic" to arabic,
                        "transliteration" to translit,
                        "translationBn" to bn,
                        "reference" to ref,
                        "active" to item.active,
                        "sortOrder" to order,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudDua(duaId: String): Result<Unit> {
        val path = "app_duas/$duaId"
        return try {
            requireAdminUid()
            require(duaId.isNotBlank()) { "দোয়া আইডি খালি।" }
            requireFirestore().collection("app_duas").document(duaId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveQuiz(item: QuizQuestionItem): Result<Unit> {
        val isCreate = item.id.isBlank()
        val path = if (isCreate) "app_quizzes" else "app_quizzes/${item.id}"
        return try {
            requireAdminUid()
            val category = item.category.trim().ifBlank { "সাধারণ" }.take(60)
            val question = item.question.trim()
            val opts = item.options.map { it.trim() }.filter { it.isNotEmpty() }
            val explanation = item.explanation.trim()
            val ref = item.reference.trim()
            val order = item.sortOrder.coerceIn(0, 999)

            require(question.isNotEmpty() && question.length <= 400) { "প্রশ্ন ১ থেকে ৪০০ অক্ষর হতে হবে।" }
            require(opts.size in 2..6) { "২ থেকে ৬টি অপশন দিতে হবে।" }
            val correctIdx = item.correctIndex.coerceIn(0, opts.lastIndex)
            require(explanation.length <= 1000 && ref.length <= 300) { "ব্যাখ্যা বা উৎস অনুমোদিত সীমার বেশি।" }

            val firestore = requireFirestore()
            if (isCreate) {
                firestore.collection("app_quizzes").document().set(
                    mapOf(
                        "category" to category,
                        "question" to question,
                        "options" to opts,
                        "correctIndex" to correctIdx,
                        "explanation" to explanation,
                        "reference" to ref,
                        "active" to item.active,
                        "sortOrder" to order,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                firestore.collection("app_quizzes").document(item.id).update(
                    mapOf(
                        "category" to category,
                        "question" to question,
                        "options" to opts,
                        "correctIndex" to correctIdx,
                        "explanation" to explanation,
                        "reference" to ref,
                        "active" to item.active,
                        "sortOrder" to order,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteQuiz(quizId: String): Result<Unit> {
        val path = "app_quizzes/$quizId"
        return try {
            requireAdminUid()
            require(quizId.isNotBlank()) { "কুইজ আইডি খালি।" }
            requireFirestore().collection("app_quizzes").document(quizId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
