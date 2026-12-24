package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BookmarkItem
import com.example.data.model.LastReadPosition
import com.example.data.model.ReadingStateDoc
import com.example.data.model.SurahEntity
import com.example.data.remote.FirestoreRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

class CloudSyncViewModel(
    private val repository: FirestoreRepository,
    private val currentUserId: String
) : ViewModel() {

    val bookmarksState: StateFlow<CloudUiState<List<BookmarkItem>>> =
        repository.observeBookmarks(currentUserId)
            .map<List<BookmarkItem>, CloudUiState<List<BookmarkItem>>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing bookmarks", rootError)
                emit(CloudUiState.Error(rootError.message ?: "বুকমার্ক সিঙ্ক ব্যর্থ হয়েছে।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudUiState.Loading
            )

    val lastReadState: StateFlow<CloudUiState<ReadingStateDoc?>> =
        repository.observeLastRead(currentUserId)
            .map<ReadingStateDoc?, CloudUiState<ReadingStateDoc?>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing reading state", rootError)
                emit(CloudUiState.Error(rootError.message ?: "শেষ পড়া আয়াত লোড ব্যর্থ হয়েছে।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudUiState.Loading
            )

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    fun toggleBookmark(
        surah: SurahEntity,
        ayahNumber: Int,
        existingBookmarkId: String?,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            if (existingBookmarkId != null) {
                repository.deleteBookmark(currentUserId, existingBookmarkId)
                    .onSuccess { onFeedback("ক্লাউড বুকমার্ক সরানো হয়েছে।") }
                    .onFailure { onFeedback("বুকমার্ক সরানো যায়নি।") }
            } else {
                repository.upsertBookmark(
                    userId = currentUserId,
                    surahNumber = surah.number,
                    ayahNumber = ayahNumber,
                    surahNameBn = surah.nameBn,
                    surahNameAr = surah.nameAr
                )
                    .onSuccess { onFeedback("বুকমার্ক ক্লাউডে সংরক্ষিত হয়েছে।") }
                    .onFailure { onFeedback("বুকমার্ক সংরক্ষণ করা যায়নি।") }
            }
        }
    }

    fun deleteBookmark(docId: String, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            repository.deleteBookmark(currentUserId, docId)
                .onSuccess { onFeedback("বুকমার্ক সরানো হয়েছে।") }
                .onFailure { onFeedback("বুকমার্ক সরানো যায়নি।") }
        }
    }

    fun saveLastRead(surah: SurahEntity, ayahNumber: Int) {
        viewModelScope.launch {
            repository.saveLastRead(
                currentUserId,
                LastReadPosition(
                    surahNumber = surah.number,
                    ayahNumber = ayahNumber,
                    surahNameBn = surah.nameBn,
                    surahNameAr = surah.nameAr
                )
            )
        }
    }

    fun clearMessage() {
        _syncMessage.value = null
    }

    private companion object {
        const val TAG = "CloudSyncVM"
    }
}
