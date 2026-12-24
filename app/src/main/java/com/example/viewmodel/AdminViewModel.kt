package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppBrandingConfig
import com.example.data.model.AppNotice
import com.example.data.model.AppReleaseInfoConfig
import com.example.data.model.CloudDuaItem
import com.example.data.model.FeedbackCategory
import com.example.data.model.FeedbackMessageItem
import com.example.data.model.HomeCardItem
import com.example.data.model.QariSource
import com.example.data.model.QariSourceType
import com.example.data.model.QuizQuestionItem
import com.example.data.remote.AdminContentRepository
import com.example.data.remote.AdminRepository
import com.example.data.remote.ReleaseAndFeedbackRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    private val repository: AdminRepository,
    private val contentRepository: AdminContentRepository,
    private val releaseFeedbackRepository: ReleaseAndFeedbackRepository
) : ViewModel() {

    private val isAdminFlow = MutableStateFlow(false)

    fun setAdminStatus(isAdmin: Boolean) {
        isAdminFlow.value = isAdmin
    }

    private fun <T> observeAsCloudState(
        flow: kotlinx.coroutines.flow.Flow<T>,
        errorMessage: String
    ): StateFlow<CloudUiState<T>> =
        flow.map<T, CloudUiState<T>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, errorMessage, rootError)
                emit(CloudUiState.Error(rootError.message ?: errorMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudUiState.Loading
            )

    val noticesState: StateFlow<CloudUiState<List<AppNotice>>> =
        observeAsCloudState(repository.observeNotices(), "নোটিশ লোড করা যায়নি।")

    val qariSourcesState: StateFlow<CloudUiState<List<QariSource>>> =
        observeAsCloudState(repository.observeQariSources(), "ক্বারীর তালিকা লোড করা যায়নি।")

    val brandingState: StateFlow<CloudUiState<AppBrandingConfig?>> =
        observeAsCloudState(contentRepository.observeBranding(), "ব্র্যান্ডিং সেটিং লোড করা যায়নি।")

    val homeCardsState: StateFlow<CloudUiState<List<HomeCardItem>>> =
        observeAsCloudState(contentRepository.observeHomeCards(), "হোম কার্ড লোড করা যায়নি।")

    val cloudDuasState: StateFlow<CloudUiState<List<CloudDuaItem>>> =
        observeAsCloudState(contentRepository.observeCloudDuas(), "দোয়া তালিকা লোড করা যায়নি।")

    val quizzesState: StateFlow<CloudUiState<List<QuizQuestionItem>>> =
        observeAsCloudState(contentRepository.observeQuizzes(), "কুইজ লোড করা যায়নি।")

    val releaseInfoState: StateFlow<CloudUiState<AppReleaseInfoConfig?>> =
        observeAsCloudState(releaseFeedbackRepository.observeReleaseInfo(), "শেয়ার ও আপডেট তথ্য লোড করা যায়নি।")

    val feedbackMessagesState: StateFlow<CloudUiState<List<FeedbackMessageItem>>> =
        isAdminFlow.flatMapLatest { isAdmin ->
            releaseFeedbackRepository.observeFeedbackMessages(isAdmin)
                .map<List<FeedbackMessageItem>, CloudUiState<List<FeedbackMessageItem>>> { CloudUiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "ফিডব্যাক লোড করা যায়নি।", rootError)
                    emit(CloudUiState.Error(rootError.message ?: "ফিডব্যাক লোড করা যায়নি।"))
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudUiState.Success(emptyList())
        )

    fun saveNotice(
        noticeId: String?,
        title: String,
        message: String,
        active: Boolean,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.saveNotice(noticeId, title, message, active)
                .onSuccess {
                    onFeedback(if (noticeId.isNullOrBlank()) "নোটিশ যোগ করা হয়েছে।" else "নোটিশ আপডেট হয়েছে।")
                }
                .onFailure { err -> onFeedback(err.message ?: "নোটিশ সংরক্ষণ করা যায়নি।") }
        }
    }

    fun deleteNotice(noticeId: String, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            repository.deleteNotice(noticeId)
                .onSuccess { onFeedback("নোটিশ মুছে ফেলা হয়েছে।") }
                .onFailure { err -> onFeedback(err.message ?: "নোটিশ মোছা যায়নি।") }
        }
    }

    fun saveQariSource(
        qariId: String?,
        name: String,
        audioPattern: String,
        sourceType: QariSourceType,
        active: Boolean,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.saveQariSource(qariId, name, audioPattern, sourceType, active)
                .onSuccess {
                    onFeedback(if (qariId.isNullOrBlank()) "ক্বারী অডিও যোগ করা হয়েছে।" else "ক্বারী অডিও আপডেট হয়েছে।")
                }
                .onFailure { err -> onFeedback(err.message ?: "ক্বারী অডিও সংরক্ষণ করা যায়নি।") }
        }
    }

    fun deleteQariSource(qariId: String, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            repository.deleteQariSource(qariId)
                .onSuccess { onFeedback("ক্বারী অডিও মুছে ফেলা হয়েছে।") }
                .onFailure { err -> onFeedback(err.message ?: "ক্বারী অডিও মোছা যায়নি।") }
        }
    }

    fun saveBranding(config: AppBrandingConfig, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            contentRepository.saveBranding(config)
                .onSuccess { onFeedback("অ্যাপের নাম, লোগো ও থিম সংরক্ষিত হয়েছে।") }
                .onFailure { err -> onFeedback(err.message ?: "ব্র্যান্ডিং সংরক্ষণ করা যায়নি।") }
        }
    }

    fun saveHomeCard(item: HomeCardItem, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            contentRepository.saveHomeCard(item)
                .onSuccess {
                    onFeedback(if (item.id.isBlank()) "নতুন কার্ড যোগ করা হয়েছে।" else "কার্ড আপডেট হয়েছে।")
                }
                .onFailure { err -> onFeedback(err.message ?: "কার্ড সংরক্ষণ করা যায়নি।") }
        }
    }

    fun deleteHomeCard(cardId: String, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            contentRepository.deleteHomeCard(cardId)
                .onSuccess { onFeedback("কার্ড মুছে ফেলা হয়েছে।") }
                .onFailure { err -> onFeedback(err.message ?: "কার্ড মোছা যায়নি।") }
        }
    }

    fun seedDefaultHomeCards(current: List<HomeCardItem>, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            contentRepository.seedDefaultHomeCardsIfEmpty(current)
                .onSuccess { onFeedback("ডিফল্ট হোম কার্ডগুলো যুক্ত হয়েছে। এখন ইচ্ছেমতো পরিবর্তন করুন।") }
                .onFailure { err -> onFeedback(err.message ?: "ডিফল্ট কার্ড যুক্ত করা যায়নি।") }
        }
    }

    fun swapHomeCardOrder(first: HomeCardItem, second: HomeCardItem, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            val firstOrder = first.sortOrder
            val secondOrder = second.sortOrder
            val newFirstOrder = if (firstOrder == secondOrder) secondOrder + 1 else secondOrder
            val r1 = contentRepository.saveHomeCard(first.copy(sortOrder = newFirstOrder))
            val r2 = contentRepository.saveHomeCard(second.copy(sortOrder = firstOrder))
            if (r1.isFailure || r2.isFailure) {
                onFeedback("ক্রম পরিবর্তন করা যায়নি।")
            }
        }
    }

    fun saveCloudDua(item: CloudDuaItem, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            contentRepository.saveCloudDua(item)
                .onSuccess {
                    onFeedback(if (item.id.isBlank()) "দোয়া যোগ করা হয়েছে।" else "দোয়া আপডেট হয়েছে।")
                }
                .onFailure { err -> onFeedback(err.message ?: "দোয়া সংরক্ষণ করা যায়নি।") }
        }
    }

    fun deleteCloudDua(duaId: String, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            contentRepository.deleteCloudDua(duaId)
                .onSuccess { onFeedback("দোয়া মুছে ফেলা হয়েছে।") }
                .onFailure { err -> onFeedback(err.message ?: "দোয়া মোছা যায়নি।") }
        }
    }

    fun saveQuiz(item: QuizQuestionItem, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            contentRepository.saveQuiz(item)
                .onSuccess {
                    onFeedback(if (item.id.isBlank()) "কুইজ প্রশ্ন যোগ করা হয়েছে।" else "কুইজ প্রশ্ন আপডেট হয়েছে।")
                }
                .onFailure { err -> onFeedback(err.message ?: "কুইজ সংরক্ষণ করা যায়নি।") }
        }
    }

    fun deleteQuiz(quizId: String, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            contentRepository.deleteQuiz(quizId)
                .onSuccess { onFeedback("কুইজ প্রশ্ন মুছে ফেলা হয়েছে।") }
                .onFailure { err -> onFeedback(err.message ?: "কুইজ মোছা যায়নি।") }
        }
    }

    fun saveReleaseInfo(config: AppReleaseInfoConfig, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            releaseFeedbackRepository.saveReleaseInfo(config)
                .onSuccess { onFeedback("শেয়ার লিংক, আপডেট নোটিশ ও যোগাযোগের তথ্য সংরক্ষিত হয়েছে।") }
                .onFailure { err -> onFeedback(err.message ?: "তথ্য সংরক্ষণ করা যায়নি।") }
        }
    }

    fun submitFeedback(
        category: FeedbackCategory,
        subject: String,
        message: String,
        appVersionCode: Int,
        appVersionName: String,
        onSuccess: () -> Unit,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            releaseFeedbackRepository.submitFeedback(category, subject, message, appVersionCode, appVersionName)
                .onSuccess {
                    onSuccess()
                    onFeedback("ধন্যবাদ! আপনার ফিডব্যাক সফলভাবে পাঠানো হয়েছে।")
                }
                .onFailure { err -> onFeedback(err.message ?: "ফিডব্যাক পাঠানো যায়নি।") }
        }
    }

    fun deleteFeedback(feedbackId: String, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            releaseFeedbackRepository.deleteFeedback(feedbackId)
                .onSuccess { onFeedback("ফিডব্যাক মুছে ফেলা হয়েছে।") }
                .onFailure { err -> onFeedback(err.message ?: "ফিডব্যাক মোছা যায়নি।") }
        }
    }

    private companion object {
        const val TAG = "AdminVM"
    }
}
