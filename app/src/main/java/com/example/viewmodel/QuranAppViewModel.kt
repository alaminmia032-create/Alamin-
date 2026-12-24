package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackState
import com.example.audio.AudioPlayerManager
import com.example.audio.SurahDownloadManager
import com.example.data.local.AsmaulHusnaItem
import com.example.data.local.BengaliAyahSearchResult
import com.example.data.local.DuaZikrItem
import com.example.data.local.PreferencesRepository
import com.example.data.local.QuranDataImporter
import com.example.data.local.QuranDatabase
import com.example.data.local.UserPreferences
import com.example.data.local.VerifiedExtraContentStore
import com.example.data.local.WordByWordToken
import com.example.data.model.AyahEntity
import com.example.data.model.DownloadedSurahEntity
import com.example.data.model.JuzAyahEntity
import com.example.data.model.LastReadPosition
import com.example.data.model.LocalBookmarkEntity
import com.example.data.model.QariSource
import com.example.data.model.QariSourceType
import com.example.data.model.ReadAyahProgressEntity
import com.example.data.model.SurahBengaliNames
import com.example.data.model.SurahEntity
import com.example.data.model.bookmarkDocId
import com.example.data.model.toBengaliDigits
import com.example.data.remote.AlQuranCloudService
import com.example.data.remote.AladhanCalendarService
import com.example.data.remote.AladhanPrayerService
import com.example.data.remote.DeviceLocationHelper
import com.example.data.remote.HijriMonthCalendar
import com.example.data.remote.PrayerTimesData
import com.example.data.remote.RamadanTimingsData
import com.example.reminder.DailyReminderScheduler
import com.example.reminder.PrayerReminderScheduler
import com.example.reminder.RamadanReminderScheduler
import com.example.ui.theme.ThemeMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class QuranAppViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = QuranDatabase.getInstance(application).quranDao()
    val preferencesRepository = PreferencesRepository(application)
    val importer = QuranDataImporter(application, dao)
    val alQuranCloud = AlQuranCloudService(dao)
    val aladhanService = AladhanPrayerService()
    val aladhanCalendar = AladhanCalendarService()
    val audioPlayer = AudioPlayerManager(application)
    val downloadManager = SurahDownloadManager(application, dao)

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val allSurahs: StateFlow<List<SurahEntity>> = dao.observeAllSurahs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val filteredSurahs: StateFlow<List<SurahEntity>> = combine(allSurahs, _searchQuery) { list, q ->
        val query = q.trim()
        if (query.isEmpty()) list
        else {
            list.filter { surah ->
                surah.number.toString().contains(query) ||
                    toBengaliDigits(surah.number).contains(query) ||
                    SurahBengaliNames.displayName(surah.number, surah.nameBn).contains(query, ignoreCase = true) ||
                    surah.nameBn.contains(query, ignoreCase = true) ||
                    surah.nameAr.contains(query, ignoreCase = true) ||
                    surah.nameEn.contains(query, ignoreCase = true) ||
                    surah.revelationType.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bengaliSearchResults: StateFlow<List<BengaliAyahSearchResult>> = _searchQuery
        .debounce(250L)
        .flatMapLatest { raw ->
            val q = raw.trim()
            if (q.length < 2) {
                flowOf(emptyList())
            } else {
                flow {
                    emit(dao.searchAyahsByBengali(q))
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedSurahNumber = MutableStateFlow<Int?>(null)
    val selectedSurahNumber: StateFlow<Int?> = _selectedSurahNumber.asStateFlow()

    val selectedSurah: StateFlow<SurahEntity?> = combine(allSurahs, _selectedSurahNumber) { list, num ->
        if (num == null) null else list.firstOrNull { it.number == num }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val selectedAyahs: StateFlow<List<AyahEntity>> = _selectedSurahNumber
        .flatMapLatest { num ->
            if (num == null) flowOf(emptyList()) else dao.observeAyahs(num)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val localBookmarks: StateFlow<List<LocalBookmarkEntity>> = dao.observeLocalBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val downloadedSurahs: StateFlow<List<DownloadedSurahEntity>> = dao.observeDownloadedSurahs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val downloadProgress: StateFlow<Map<Int, Float>> = downloadManager.progressMap
    val playbackState: StateFlow<AudioPlaybackState> = audioPlayer.state

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _isLoadingSurahList = MutableStateFlow(false)
    val isLoadingSurahList: StateFlow<Boolean> = _isLoadingSurahList.asStateFlow()

    private val _surahListError = MutableStateFlow<String?>(null)
    val surahListError: StateFlow<String?> = _surahListError.asStateFlow()

    private val _isLoadingAyahs = MutableStateFlow(false)
    val isLoadingAyahs: StateFlow<Boolean> = _isLoadingAyahs.asStateFlow()

    private val _ayahsError = MutableStateFlow<String?>(null)
    val ayahsError: StateFlow<String?> = _ayahsError.asStateFlow()

    private val _pendingScrollAyah = MutableStateFlow<Int?>(null)
    val pendingScrollAyah: StateFlow<Int?> = _pendingScrollAyah.asStateFlow()

    val cachedJuzNumbers: StateFlow<Set<Int>> = dao.observeCachedJuzNumbers()
        .flatMapLatest { list -> flowOf(list.toSet()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    private val _selectedJuzNumber = MutableStateFlow<Int?>(null)
    val selectedJuzNumber: StateFlow<Int?> = _selectedJuzNumber.asStateFlow()

    val selectedJuzAyahs: StateFlow<List<JuzAyahEntity>> = _selectedJuzNumber
        .flatMapLatest { num ->
            if (num == null) flowOf(emptyList()) else dao.observeJuzAyahs(num)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isLoadingJuzAyahs = MutableStateFlow(false)
    val isLoadingJuzAyahs: StateFlow<Boolean> = _isLoadingJuzAyahs.asStateFlow()

    private val _juzAyahsError = MutableStateFlow<String?>(null)
    val juzAyahsError: StateFlow<String?> = _juzAyahsError.asStateFlow()

    private val _pendingScrollJuzTarget = MutableStateFlow<Pair<Int, Int>?>(null)
    val pendingScrollJuzTarget: StateFlow<Pair<Int, Int>?> = _pendingScrollJuzTarget.asStateFlow()

    private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val uiMessages: SharedFlow<String> = _uiMessages.asSharedFlow()

    private val _showAudioSetupDialog = MutableStateFlow(false)
    val showAudioSetupDialog: StateFlow<Boolean> = _showAudioSetupDialog.asStateFlow()

    private val _prayerTimes = MutableStateFlow<PrayerTimesData?>(null)
    val prayerTimes: StateFlow<PrayerTimesData?> = _prayerTimes.asStateFlow()

    private val _isLoadingPrayerTimes = MutableStateFlow(false)
    val isLoadingPrayerTimes: StateFlow<Boolean> = _isLoadingPrayerTimes.asStateFlow()

    private val _prayerTimesError = MutableStateFlow<String?>(null)
    val prayerTimesError: StateFlow<String?> = _prayerTimesError.asStateFlow()

    val uniqueReadAyahCount: StateFlow<Int> = dao.observeUniqueReadAyahCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    private val _hijriCalendar = MutableStateFlow<HijriMonthCalendar?>(null)
    val hijriCalendar: StateFlow<HijriMonthCalendar?> = _hijriCalendar.asStateFlow()

    private val _isLoadingHijri = MutableStateFlow(false)
    val isLoadingHijri: StateFlow<Boolean> = _isLoadingHijri.asStateFlow()

    private val _hijriError = MutableStateFlow<String?>(null)
    val hijriError: StateFlow<String?> = _hijriError.asStateFlow()

    private val _ramadanData = MutableStateFlow<RamadanTimingsData?>(null)
    val ramadanData: StateFlow<RamadanTimingsData?> = _ramadanData.asStateFlow()

    private val _isLoadingRamadan = MutableStateFlow(false)
    val isLoadingRamadan: StateFlow<Boolean> = _isLoadingRamadan.asStateFlow()

    private val _ramadanError = MutableStateFlow<String?>(null)
    val ramadanError: StateFlow<String?> = _ramadanError.asStateFlow()

    private val _duas = MutableStateFlow<List<DuaZikrItem>>(emptyList())
    val duas: StateFlow<List<DuaZikrItem>> = _duas.asStateFlow()

    private val _asmaulHusna = MutableStateFlow<List<AsmaulHusnaItem>>(emptyList())
    val asmaulHusna: StateFlow<List<AsmaulHusnaItem>> = _asmaulHusna.asStateFlow()

    private val _wordByWordMap = MutableStateFlow<Map<String, List<WordByWordToken>>>(emptyMap())
    val wordByWordMap: StateFlow<Map<String, List<WordByWordToken>>> = _wordByWordMap.asStateFlow()

    private val _tajweedMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val tajweedMap: StateFlow<Map<String, String>> = _tajweedMap.asStateFlow()

    private val _isLoadingTajweed = MutableStateFlow(false)
    val isLoadingTajweed: StateFlow<Boolean> = _isLoadingTajweed.asStateFlow()

    init {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val initialPrefs = preferencesRepository.preferencesFlow.first()
            if (initialPrefs.cachedPrayerTimesJson.isNotBlank()) {
                _prayerTimes.value = PrayerTimesData.fromJsonString(initialPrefs.cachedPrayerTimesJson)
            }
            if (initialPrefs.cachedHijriCalendarJson.isNotBlank()) {
                _hijriCalendar.value = HijriMonthCalendar.fromJsonString(initialPrefs.cachedHijriCalendarJson)
            }
            if (initialPrefs.cachedRamadanJson.isNotBlank()) {
                _ramadanData.value = RamadanTimingsData.fromJsonString(initialPrefs.cachedRamadanJson)
            }
            _duas.value = VerifiedExtraContentStore.loadDuas(app)
            _asmaulHusna.value = VerifiedExtraContentStore.loadAsmaulHusna(app)
            _wordByWordMap.value = VerifiedExtraContentStore.loadWordByWord(app)
            _tajweedMap.value = VerifiedExtraContentStore.loadTajweedMap(app)

            val existingCount = dao.observeSurahCount().first()
            if (existingCount == 0) {
                loadSurahListFromAlQuranCloud()
            }
        }
    }

    fun loadSurahListFromAlQuranCloud() {
        viewModelScope.launch {
            _isLoadingSurahList.value = true
            _surahListError.value = null
            alQuranCloud.fetchAndCacheSurahList()
                .onSuccess { list ->
                    preferencesRepository.setDataSourceLabel(AlQuranCloudService.DATA_SOURCE_NAME)
                    _surahListError.value = null
                    _uiMessages.tryEmit("${toBengaliDigits(list.size)}টি সূরা অফলাইনে সংরক্ষিত হয়েছে।")
                }
                .onFailure { err ->
                    _surahListError.value = err.localizedMessage ?: "সূরার তালিকা লোড করা যায়নি। ইন্টারনেট সংযোগ যাচাই করুন।"
                }
            _isLoadingSurahList.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openSurah(surahNumber: Int, scrollToAyah: Int? = null) {
        _selectedJuzNumber.value = null
        _pendingScrollJuzTarget.value = null
        _selectedSurahNumber.value = surahNumber
        _pendingScrollAyah.value = scrollToAyah
        _ayahsError.value = null
        ensureSurahContentLoaded(surahNumber)
        if (preferences.value.tajweedEnabled) {
            ensureTajweedForSurah(surahNumber)
        }
    }

    fun openJuz(juzNumber: Int, scrollToSurah: Int? = null, scrollToAyah: Int? = null) {
        _selectedSurahNumber.value = null
        _pendingScrollAyah.value = null
        _selectedJuzNumber.value = juzNumber
        _pendingScrollJuzTarget.value = if (scrollToSurah != null && scrollToAyah != null) {
            scrollToSurah to scrollToAyah
        } else null
        _juzAyahsError.value = null
        ensureJuzContentLoaded(juzNumber)
    }

    fun retryLoadCurrentJuz() {
        val current = _selectedJuzNumber.value ?: return
        ensureJuzContentLoaded(current, forceRefresh = true)
    }

    private fun ensureJuzContentLoaded(juzNumber: Int, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            val cached = dao.getJuzAyahs(juzNumber)
            val hasText = cached.isNotEmpty() && cached.any { it.textAr.isNotEmpty() } && cached.any { it.textBn.isNotEmpty() }
            if (!forceRefresh && hasText) {
                _isLoadingJuzAyahs.value = false
                _juzAyahsError.value = null
                return@launch
            }
            if (!hasText) {
                _isLoadingJuzAyahs.value = true
            }
            _juzAyahsError.value = null

            alQuranCloud.fetchAndCacheJuzContent(juzNumber)
                .onFailure { err ->
                    if (!hasText) {
                        _juzAyahsError.value = err.localizedMessage ?: "পারার আয়াত লোড করা যায়নি। ইন্টারনেট সংযোগ যাচাই করুন।"
                    }
                }
            _isLoadingJuzAyahs.value = false
        }
    }

    fun consumePendingJuzScroll() {
        _pendingScrollJuzTarget.value = null
    }

    fun closeJuz() {
        _selectedJuzNumber.value = null
        _pendingScrollJuzTarget.value = null
        _juzAyahsError.value = null
    }

    fun saveJuzLastRead(juzNumber: Int, ayah: JuzAyahEntity) {
        viewModelScope.launch {
            preferencesRepository.saveLocalLastRead(
                position = LastReadPosition(
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.ayahNumber,
                    surahNameBn = SurahBengaliNames.displayName(ayah.surahNumber, ayah.surahNameBn),
                    surahNameAr = ayah.surahNameAr
                ),
                juzNumber = juzNumber
            )
            recordAyahReadInternal(ayah.surahNumber, ayah.ayahNumber)
        }
    }

    fun retryLoadCurrentSurah() {
        val current = _selectedSurahNumber.value ?: return
        ensureSurahContentLoaded(current, forceRefresh = true)
    }

    private fun ensureSurahContentLoaded(surahNumber: Int, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            val cached = dao.getAyahs(surahNumber)
            val hasText = cached.isNotEmpty() && cached.any { it.textAr.isNotEmpty() } && cached.any { it.textBn.isNotEmpty() }
            val hasAudio = cached.isNotEmpty() && cached.any { !it.audioUrl.isNullOrBlank() }

            if (!forceRefresh && hasText && hasAudio) {
                _isLoadingAyahs.value = false
                _ayahsError.value = null
                return@launch
            }

            // Only show blocking loading if we have no cached text yet
            if (!hasText) {
                _isLoadingAyahs.value = true
            }
            _ayahsError.value = null

            val result = if (!forceRefresh && hasText && !hasAudio) {
                alQuranCloud.fetchAndCacheSurahAudioOnly(surahNumber)
            } else {
                alQuranCloud.fetchAndCacheSurahContent(surahNumber)
            }

            result.onFailure { err ->
                if (!hasText) {
                    _ayahsError.value = err.localizedMessage ?: "সূরার আয়াত লোড করা যায়নি। ইন্টারনেট সংযোগ যাচাই করুন।"
                }
            }
            _isLoadingAyahs.value = false
        }
    }

    fun consumePendingScroll() {
        _pendingScrollAyah.value = null
    }

    fun closeSurah() {
        _selectedSurahNumber.value = null
        _pendingScrollAyah.value = null
        _ayahsError.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setArabicFontSize(sizeSp: Float) {
        viewModelScope.launch { preferencesRepository.setArabicFontSize(sizeSp) }
    }

    fun setBengaliFontSize(sizeSp: Float) {
        viewModelScope.launch { preferencesRepository.setBengaliFontSize(sizeSp) }
    }

    fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailyReminder(enabled, hour, minute)
            val app = getApplication<Application>()
            if (enabled) {
                DailyReminderScheduler.scheduleDaily(app, hour, minute)
                _uiMessages.tryEmit(
                    "প্রতিদিনের রিমাইন্ডার চালু: ${DailyReminderScheduler.formatTimeBn(hour, minute)}"
                )
            } else {
                DailyReminderScheduler.cancel(app)
                _uiMessages.tryEmit("প্রতিদিনের রিমাইন্ডার বন্ধ করা হয়েছে।")
            }
        }
    }

    fun saveVerifiedUrls(apiUrl: String, audioUrlPattern: String) {
        viewModelScope.launch {
            preferencesRepository.setVerifiedUrls(apiUrl, audioUrlPattern)
            _uiMessages.tryEmit("API ও অডিও লিংক সংরক্ষিত হয়েছে।")
        }
    }

    fun importFromJsonUri(uri: Uri, label: String = "স্থানীয় JSON ফাইল") {
        viewModelScope.launch {
            _isImporting.value = true
            importer.importFromUri(uri, label)
                .onSuccess { summary ->
                    preferencesRepository.setDataSourceLabel(summary.sourceLabel)
                    _uiMessages.tryEmit(
                        "${toBengaliDigits(summary.surahCount)}টি সূরা ও ${toBengaliDigits(summary.ayahCount)}টি আয়াত যুক্ত হয়েছে।"
                    )
                }
                .onFailure { err ->
                    _uiMessages.tryEmit(err.message ?: "ফাইল ইম্পোর্ট ব্যর্থ হয়েছে।")
                }
            _isImporting.value = false
        }
    }

    fun importFromApiUrl(apiUrl: String, audioUrlPattern: String) {
        viewModelScope.launch {
            _isImporting.value = true
            preferencesRepository.setVerifiedUrls(apiUrl, audioUrlPattern)
            importer.importFromApiUrl(apiUrl)
                .onSuccess { summary ->
                    preferencesRepository.setDataSourceLabel(summary.sourceLabel)
                    _uiMessages.tryEmit(
                        "API থেকে ${toBengaliDigits(summary.surahCount)}টি সূরা ও ${toBengaliDigits(summary.ayahCount)}টি আয়াত লোড হয়েছে।"
                    )
                }
                .onFailure { err ->
                    _uiMessages.tryEmit(err.message ?: "API থেকে ডেটা লোড করা যায়নি।")
                }
            _isImporting.value = false
        }
    }

    fun saveLocalLastRead(surah: SurahEntity, ayahNumber: Int) {
        viewModelScope.launch {
            preferencesRepository.saveLocalLastRead(
                LastReadPosition(
                    surahNumber = surah.number,
                    ayahNumber = ayahNumber,
                    surahNameBn = SurahBengaliNames.displayName(surah.number, surah.nameBn),
                    surahNameAr = surah.nameAr
                )
            )
            recordAyahReadInternal(surah.number, ayahNumber)
        }
    }

    fun toggleLocalBookmark(surah: SurahEntity, ayahNumber: Int, isCurrentlyBookmarked: Boolean) {
        viewModelScope.launch {
            val id = bookmarkDocId(surah.number, ayahNumber)
            if (isCurrentlyBookmarked) {
                dao.deleteLocalBookmark(id)
                _uiMessages.tryEmit("বুকমার্ক সরানো হয়েছে।")
            } else {
                dao.upsertLocalBookmark(
                    LocalBookmarkEntity(
                        id = id,
                        surahNumber = surah.number,
                        ayahNumber = ayahNumber,
                        surahNameBn = SurahBengaliNames.displayName(surah.number, surah.nameBn),
                        surahNameAr = surah.nameAr
                    )
                )
                _uiMessages.tryEmit("বুকমার্ক সংরক্ষিত হয়েছে।")
            }
        }
    }

    fun deleteLocalBookmarkById(id: String) {
        viewModelScope.launch {
            dao.deleteLocalBookmark(id)
            _uiMessages.tryEmit("বুকমার্ক সরানো হয়েছে।")
        }
    }

    fun playFromAyah(
        surah: SurahEntity,
        ayahs: List<AyahEntity>,
        startAyahNumber: Int,
        selectedQari: QariSource? = null
    ) {
        viewModelScope.launch {
            val downloaded = dao.getDownloadedSurah(surah.number)
            val pattern = selectedQari?.audioPattern?.takeIf { it.isNotBlank() }
                ?: preferences.value.verifiedAudioUrlPattern

            var effectiveAyahs = ayahs
            var overrideAyahAudioUrls: Map<Int, String>? = null
            var preferPattern = false

            if (selectedQari != null) {
                val type = QariSourceType.fromRaw(selectedQari.sourceType)
                if (type == QariSourceType.EDITION_API) {
                    _uiMessages.tryEmit("${selectedQari.name} অডিও লোড হচ্ছে...")
                    alQuranCloud.fetchAyahAudioUrlsFromEdition(selectedQari.audioPattern, surah.number)
                        .onSuccess { overrideAyahAudioUrls = it }
                        .onFailure { err ->
                            _uiMessages.tryEmit(err.localizedMessage ?: "ক্বারী অডিও লোড করা যায়নি।")
                            return@launch
                        }
                } else {
                    preferPattern = true
                }
            } else if (downloaded == null &&
                effectiveAyahs.none { !it.audioUrl.isNullOrBlank() } &&
                surah.audioUrl.isNullOrBlank() &&
                pattern.isBlank()
            ) {
                _uiMessages.tryEmit("অডিও লিংক লোড হচ্ছে...")
                alQuranCloud.fetchAndCacheSurahAudioOnly(surah.number)
                    .onSuccess { updated -> effectiveAyahs = updated }
                    .onFailure { err ->
                        _uiMessages.tryEmit(err.localizedMessage ?: "অডিও লোড করা যায়নি। ইন্টারনেট সংযোগ যাচাই করুন।")
                        return@launch
                    }
            } else if (pattern.isNotBlank() && downloaded == null && pattern.startsWith("https://api.alquran.cloud/")) {
                _uiMessages.tryEmit("অডিও লোড হচ্ছে...")
                alQuranCloud.fetchAyahAudioUrlsFromEdition(pattern, surah.number)
                    .onSuccess { overrideAyahAudioUrls = it }
                    .onFailure { err ->
                        _uiMessages.tryEmit(err.localizedMessage ?: "অডিও লোড করা যায়নি।")
                        return@launch
                    }
            } else if (pattern.isNotBlank()) {
                preferPattern = downloaded == null
            }

            val started = audioPlayer.playSurahFromAyah(
                surah = surah,
                ayahs = effectiveAyahs,
                startAyahNumber = startAyahNumber,
                audioUrlPattern = pattern,
                downloadedSurah = downloaded,
                overrideAyahAudioUrls = overrideAyahAudioUrls,
                preferPatternOverCachedAudio = preferPattern
            )
            if (!started) {
                _showAudioSetupDialog.value = true
            } else {
                saveLocalLastRead(surah, startAyahNumber)
            }
        }
    }

    fun playHifzRange(
        surah: SurahEntity,
        ayahs: List<AyahEntity>,
        startAyahNumber: Int,
        endAyahNumber: Int,
        repeatCount: Int,
        selectedQari: QariSource? = null
    ) {
        viewModelScope.launch {
            val downloaded = dao.getDownloadedSurah(surah.number)
            val pattern = selectedQari?.audioPattern?.takeIf { it.isNotBlank() }
                ?: preferences.value.verifiedAudioUrlPattern

            var effectiveAyahs = ayahs
            var overrideAyahAudioUrls: Map<Int, String>? = null
            var preferPattern = false

            if (selectedQari != null) {
                val type = QariSourceType.fromRaw(selectedQari.sourceType)
                if (type == QariSourceType.EDITION_API) {
                    _uiMessages.tryEmit("${selectedQari.name} অডিও লোড হচ্ছে...")
                    alQuranCloud.fetchAyahAudioUrlsFromEdition(selectedQari.audioPattern, surah.number)
                        .onSuccess { overrideAyahAudioUrls = it }
                        .onFailure { err ->
                            _uiMessages.tryEmit(err.localizedMessage ?: "ক্বারী অডিও লোড করা যায়নি।")
                            return@launch
                        }
                } else {
                    preferPattern = true
                }
            } else if (downloaded == null &&
                effectiveAyahs.none { !it.audioUrl.isNullOrBlank() } &&
                surah.audioUrl.isNullOrBlank() &&
                pattern.isBlank()
            ) {
                _uiMessages.tryEmit("অডিও লিংক লোড হচ্ছে...")
                alQuranCloud.fetchAndCacheSurahAudioOnly(surah.number)
                    .onSuccess { updated -> effectiveAyahs = updated }
                    .onFailure { err ->
                        _uiMessages.tryEmit(err.localizedMessage ?: "অডিও লোড করা যায়নি।")
                        return@launch
                    }
            } else if (pattern.isNotBlank() && downloaded == null && pattern.startsWith("https://api.alquran.cloud/")) {
                _uiMessages.tryEmit("অডিও লোড হচ্ছে...")
                alQuranCloud.fetchAyahAudioUrlsFromEdition(pattern, surah.number)
                    .onSuccess { overrideAyahAudioUrls = it }
                    .onFailure { err ->
                        _uiMessages.tryEmit(err.localizedMessage ?: "অডিও লোড করা যায়নি।")
                        return@launch
                    }
            } else if (pattern.isNotBlank()) {
                preferPattern = downloaded == null
            }

            val started = audioPlayer.playHifzRange(
                surah = surah,
                ayahs = effectiveAyahs,
                startAyahNumber = startAyahNumber,
                endAyahNumber = endAyahNumber,
                repeatCount = repeatCount,
                audioUrlPattern = pattern,
                downloadedSurah = downloaded,
                overrideAyahAudioUrls = overrideAyahAudioUrls,
                preferPatternOverCachedAudio = preferPattern
            )
            if (!started) {
                _showAudioSetupDialog.value = true
            } else {
                val lo = minOf(startAyahNumber, endAyahNumber)
                val hi = maxOf(startAyahNumber, endAyahNumber)
                val repText = if (repeatCount < 0) "বারবার" else "${toBengaliDigits(repeatCount)} বার"
                _uiMessages.tryEmit("হিফজ চালু: আয়াত ${toBengaliDigits(lo)}–${toBengaliDigits(hi)} ($repText)")
                saveLocalLastRead(surah, lo)
            }
        }
    }

    fun playDownloadedSurah(download: DownloadedSurahEntity) {
        viewModelScope.launch {
            val surah = dao.getSurah(download.surahNumber) ?: SurahEntity(
                number = download.surahNumber,
                nameAr = download.surahNameAr,
                nameBn = download.surahNameBn,
                totalAyahs = download.ayahCount
            )
            val ayahs = dao.getAyahs(download.surahNumber)
            val started = audioPlayer.playSurahFromAyah(
                surah = surah,
                ayahs = ayahs,
                startAyahNumber = 1,
                audioUrlPattern = preferences.value.verifiedAudioUrlPattern,
                downloadedSurah = download
            )
            if (!started) {
                _uiMessages.tryEmit("অফলাইন ফাইলটি পাওয়া যায়নি। পুনরায় ডাউনলোড করুন।")
            }
        }
    }

    fun downloadSurah(surah: SurahEntity, selectedQari: QariSource? = null) {
        viewModelScope.launch {
            var ayahs = dao.getAyahs(surah.number)
            val pattern = selectedQari?.audioPattern?.takeIf { it.isNotBlank() }
                ?: preferences.value.verifiedAudioUrlPattern

            var overrideAyahAudioUrls: Map<Int, String>? = null
            var preferPattern = false

            if (selectedQari != null) {
                val type = QariSourceType.fromRaw(selectedQari.sourceType)
                if (type == QariSourceType.EDITION_API) {
                    _uiMessages.tryEmit("${selectedQari.name} অডিও লিংক আনা হচ্ছে...")
                    alQuranCloud.fetchAyahAudioUrlsFromEdition(selectedQari.audioPattern, surah.number)
                        .onSuccess { overrideAyahAudioUrls = it }
                        .onFailure { err ->
                            _uiMessages.tryEmit(err.localizedMessage ?: "অডিও লিংক লোড করা যায়নি।")
                            return@launch
                        }
                } else {
                    preferPattern = true
                }
            } else if (pattern.isNotBlank() && pattern.startsWith("https://api.alquran.cloud/")) {
                _uiMessages.tryEmit("অডিও লিংক আনা হচ্ছে...")
                alQuranCloud.fetchAyahAudioUrlsFromEdition(pattern, surah.number)
                    .onSuccess { overrideAyahAudioUrls = it }
                    .onFailure { err ->
                        _uiMessages.tryEmit(err.localizedMessage ?: "অডিও লিংক লোড করা যায়নি।")
                        return@launch
                    }
            } else if (pattern.isNotBlank()) {
                preferPattern = true
            } else if (surah.audioUrl.isNullOrBlank() && ayahs.none { !it.audioUrl.isNullOrBlank() }) {
                _uiMessages.tryEmit("অডিও ও আয়াত তথ্য আনা হচ্ছে...")
                alQuranCloud.fetchAndCacheSurahAudioOnly(surah.number)
                    .onSuccess { updated -> ayahs = updated }
                    .onFailure { err ->
                        _uiMessages.tryEmit(err.localizedMessage ?: "অডিও লিংক লোড করা যায়নি।")
                        return@launch
                    }
            }

            if (overrideAyahAudioUrls == null && pattern.isBlank() && surah.audioUrl.isNullOrBlank() && ayahs.none { !it.audioUrl.isNullOrBlank() }) {
                _showAudioSetupDialog.value = true
                return@launch
            }
            _uiMessages.tryEmit("ডাউনলোড শুরু হয়েছে: ${SurahBengaliNames.displayName(surah.number, surah.nameBn)}")
            downloadManager.downloadSurah(
                surah = surah,
                ayahs = ayahs,
                audioUrlPattern = pattern,
                overrideAyahAudioUrls = overrideAyahAudioUrls,
                preferPatternOverCachedAudio = preferPattern
            )
                .onSuccess {
                    _uiMessages.tryEmit("অফলাইনে সংরক্ষিত হয়েছে!")
                }
                .onFailure { err ->
                    _uiMessages.tryEmit(err.message ?: "ডাউনলোড ব্যর্থ হয়েছে।")
                }
        }
    }

    fun deleteDownloadedSurah(download: DownloadedSurahEntity) {
        viewModelScope.launch {
            downloadManager.deleteDownload(download)
            _uiMessages.tryEmit("অফলাইন ফাইল মুছে ফেলা হয়েছে।")
        }
    }

    fun fetchPrayerTimesForCurrentLocation() {
        viewModelScope.launch {
            _isLoadingPrayerTimes.value = true
            _prayerTimesError.value = null
            val app = getApplication<Application>()
            val location = DeviceLocationHelper.getCurrentLocation(app)
            if (location == null) {
                _prayerTimesError.value = "অবস্থান পাওয়া যায়নি। ফোনের GPS/লোকেশন চালু করে আবার চেষ্টা করুন।"
                _isLoadingPrayerTimes.value = false
                return@launch
            }
            aladhanService.fetchTimings(location.latitude, location.longitude)
                .onSuccess { data ->
                    _prayerTimes.value = data
                    preferencesRepository.saveCachedPrayerTimesJson(data.toJsonString())
                    PrayerReminderScheduler.syncAlarms(
                        app,
                        data,
                        preferences.value.enabledPrayerReminders
                    )
                    _uiMessages.tryEmit("নামাজের সময়সূচি আপডেট হয়েছে।")
                }
                .onFailure { err ->
                    _prayerTimesError.value = err.localizedMessage ?: "নামাজের সময় আনা যায়নি। ইন্টারনেট সংযোগ যাচাই করুন।"
                }
            _isLoadingPrayerTimes.value = false
        }
    }

    fun togglePrayerReminder(prayerKey: String, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPrayerReminderEnabled(prayerKey, enabled)
            val app = getApplication<Application>()
            val updatedSet = if (enabled) {
                preferences.value.enabledPrayerReminders + prayerKey
            } else {
                preferences.value.enabledPrayerReminders - prayerKey
            }
            PrayerReminderScheduler.syncAlarms(app, _prayerTimes.value, updatedSet)
            val nameBn = PrayerReminderScheduler.PRAYER_LIST.firstOrNull { it.first == prayerKey }?.second ?: prayerKey
            _uiMessages.tryEmit(
                if (enabled) "$nameBn নামাজের রিমাইন্ডার চালু হয়েছে।"
                else "$nameBn নামাজের রিমাইন্ডার বন্ধ করা হয়েছে।"
            )
        }
    }

    fun incrementTasbih() {
        viewModelScope.launch {
            val prefs = preferences.value
            val target = if (prefs.tasbihTarget == 100) 100 else 33
            val next = prefs.tasbihCount + 1
            if (next >= target) {
                preferencesRepository.saveTasbihState(
                    count = 0,
                    target = target,
                    rounds = prefs.tasbihRounds + 1,
                    label = prefs.tasbihLabel
                )
            } else {
                preferencesRepository.saveTasbihState(
                    count = next,
                    target = target,
                    rounds = prefs.tasbihRounds,
                    label = prefs.tasbihLabel
                )
            }
        }
    }

    fun resetTasbih() {
        viewModelScope.launch {
            val prefs = preferences.value
            preferencesRepository.saveTasbihState(
                count = 0,
                target = prefs.tasbihTarget,
                rounds = 0,
                label = prefs.tasbihLabel
            )
            _uiMessages.tryEmit("তাসবিহ রিসেট করা হয়েছে।")
        }
    }

    fun setTasbihTarget(target: Int) {
        viewModelScope.launch {
            val prefs = preferences.value
            val validTarget = if (target == 100) 100 else 33
            preferencesRepository.saveTasbihState(
                count = prefs.tasbihCount.coerceAtMost(validTarget - 1).coerceAtLeast(0),
                target = validTarget,
                rounds = prefs.tasbihRounds,
                label = prefs.tasbihLabel
            )
        }
    }

    fun setTasbihLabel(label: String) {
        viewModelScope.launch {
            val prefs = preferences.value
            preferencesRepository.saveTasbihState(
                count = prefs.tasbihCount,
                target = prefs.tasbihTarget,
                rounds = prefs.tasbihRounds,
                label = label
            )
        }
    }

    fun setDailyAyahGoal(goal: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailyAyahGoal(goal)
        }
    }

    fun resetKhatamProgress() {
        viewModelScope.launch {
            dao.resetKhatamProgress()
            _uiMessages.tryEmit("খতমের হিসাব রিসেট করা হয়েছে।")
        }
    }

    private suspend fun recordAyahReadInternal(surahNumber: Int, ayahNumber: Int) {
        dao.markAyahRead(
            ReadAyahProgressEntity(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                readAtMillis = System.currentTimeMillis()
            )
        )
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = fmt.format(Date())
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterday = fmt.format(yesterdayCal.time)
        preferencesRepository.incrementTodayReadCount(today, yesterday)
    }

    fun loadHijriMonth(month: Int, year: Int, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            val existing = _hijriCalendar.value
            if (!forceRefresh && existing != null &&
                existing.gregorianMonth == month && existing.gregorianYear == year &&
                existing.days.isNotEmpty()
            ) {
                _hijriError.value = null
                return@launch
            }
            _isLoadingHijri.value = true
            _hijriError.value = null
            aladhanCalendar.fetchGregorianToHijriMonth(month, year)
                .onSuccess { cal ->
                    _hijriCalendar.value = cal
                    preferencesRepository.saveCachedHijriCalendarJson(cal.toJsonString())
                }
                .onFailure { err ->
                    _hijriError.value = err.localizedMessage ?: "হিজরি ক্যালেন্ডার লোড করা যায়নি। ইন্টারনেট সংযোগ যাচাই করুন।"
                }
            _isLoadingHijri.value = false
        }
    }

    fun setHijriDayOffset(offset: Int) {
        viewModelScope.launch {
            preferencesRepository.setHijriDayOffset(offset.coerceIn(-2, 2))
        }
    }

    fun fetchRamadanForCurrentLocation() {
        viewModelScope.launch {
            _isLoadingRamadan.value = true
            _ramadanError.value = null
            val app = getApplication<Application>()
            val location = DeviceLocationHelper.getCurrentLocation(app)
            if (location == null) {
                _ramadanError.value = "অবস্থান পাওয়া যায়নি। ফোনের GPS/লোকেশন চালু করে আবার চেষ্টা করুন।"
                _isLoadingRamadan.value = false
                return@launch
            }
            aladhanCalendar.fetchRamadanTimings(location.latitude, location.longitude)
                .onSuccess { data ->
                    _ramadanData.value = data
                    preferencesRepository.saveCachedRamadanJson(data.toJsonString())
                    val prefs = preferences.value
                    RamadanReminderScheduler.syncAlarms(
                        context = app,
                        data = data,
                        sehriEnabled = prefs.sehriReminderEnabled,
                        iftarEnabled = prefs.iftarReminderEnabled
                    )
                    _uiMessages.tryEmit("সেহরি ও ইফতারের সময় আপডেট হয়েছে।")
                }
                .onFailure { err ->
                    _ramadanError.value = err.localizedMessage ?: "সেহরি ও ইফতারের সময় আনা যায়নি।"
                }
            _isLoadingRamadan.value = false
        }
    }

    fun setRamadanReminders(sehriEnabled: Boolean, iftarEnabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRamadanReminders(sehriEnabled, iftarEnabled)
            val app = getApplication<Application>()
            RamadanReminderScheduler.syncAlarms(
                context = app,
                data = _ramadanData.value,
                sehriEnabled = sehriEnabled,
                iftarEnabled = iftarEnabled
            )
            _uiMessages.tryEmit(
                when {
                    sehriEnabled && iftarEnabled -> "সেহরি ও ইফতারের রিমাইন্ডার চালু হয়েছে।"
                    sehriEnabled -> "সেহরির রিমাইন্ডার চালু হয়েছে।"
                    iftarEnabled -> "ইফতারের রিমাইন্ডার চালু হয়েছে।"
                    else -> "রমজানের রিমাইন্ডার বন্ধ করা হয়েছে।"
                }
            )
        }
    }

    fun importDuasJson(uri: Uri, label: String = "যাচাইকৃত JSON") {
        viewModelScope.launch {
            val app = getApplication<Application>()
            VerifiedExtraContentStore.importDuasFromUri(app, uri)
                .onSuccess { list ->
                    _duas.value = list
                    preferencesRepository.setVerifiedDuaSourceLabel(label)
                    _uiMessages.tryEmit("${toBengaliDigits(list.size)}টি দোয়া ও যিকির যুক্ত হয়েছে।")
                }
                .onFailure { err ->
                    _uiMessages.tryEmit(err.message ?: "দোয়া ফাইল ইম্পোর্ট ব্যর্থ হয়েছে।")
                }
        }
    }

    fun importAsmaulHusnaJson(uri: Uri, label: String = "যাচাইকৃত JSON") {
        viewModelScope.launch {
            val app = getApplication<Application>()
            VerifiedExtraContentStore.importAsmaulHusnaFromUri(app, uri)
                .onSuccess { list ->
                    _asmaulHusna.value = list
                    preferencesRepository.setVerifiedAsmaSourceLabel(label)
                    _uiMessages.tryEmit("${toBengaliDigits(list.size)}টি নাম যুক্ত হয়েছে।")
                }
                .onFailure { err ->
                    _uiMessages.tryEmit(err.message ?: "আসমাউল হুসনা ফাইল ইম্পোর্ট ব্যর্থ হয়েছে।")
                }
        }
    }

    fun importWordByWordJson(uri: Uri, label: String = "যাচাইকৃত JSON") {
        viewModelScope.launch {
            val app = getApplication<Application>()
            VerifiedExtraContentStore.importWordByWordFromUri(app, uri)
                .onSuccess { map ->
                    _wordByWordMap.value = map
                    preferencesRepository.setVerifiedWbwSourceLabel(label)
                    _uiMessages.tryEmit("${toBengaliDigits(map.size)}টি আয়াতের শব্দে শব্দে অর্থ যুক্ত হয়েছে।")
                }
                .onFailure { err ->
                    _uiMessages.tryEmit(err.message ?: "শব্দে শব্দে ফাইল ইম্পোর্ট ব্যর্থ হয়েছে।")
                }
        }
    }

    fun importTajweedJson(uri: Uri, label: String = "যাচাইকৃত JSON") {
        viewModelScope.launch {
            val app = getApplication<Application>()
            VerifiedExtraContentStore.importTajweedFromUri(app, uri)
                .onSuccess { map ->
                    _tajweedMap.value = map
                    preferencesRepository.setVerifiedTajweedSourceLabel(label)
                    preferencesRepository.setTajweedEnabled(true)
                    _uiMessages.tryEmit("${toBengaliDigits(map.size)}টি আয়াতের তাজবিদ ডেটা যুক্ত হয়েছে।")
                }
                .onFailure { err ->
                    _uiMessages.tryEmit(err.message ?: "তাজবিদ ফাইল ইম্পোর্ট ব্যর্থ হয়েছে।")
                }
        }
    }

    fun ensureTajweedForSurah(surahNumber: Int, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            val prefix = "$surahNumber:"
            if (!forceRefresh && _tajweedMap.value.keys.any { it.startsWith(prefix) }) {
                return@launch
            }
            val app = getApplication<Application>()
            if (!forceRefresh) {
                val cached = VerifiedExtraContentStore.loadCachedTajweedForSurah(app, surahNumber)
                if (cached.isNotEmpty()) {
                    _tajweedMap.value = _tajweedMap.value + cached
                    if (preferences.value.verifiedTajweedSourceLabel.isBlank()) {
                        preferencesRepository.setVerifiedTajweedSourceLabel(AlQuranCloudService.TAJWEED_SOURCE_NAME)
                    }
                    return@launch
                }
            }
            _isLoadingTajweed.value = true
            alQuranCloud.fetchSurahTajweed(surahNumber)
                .onSuccess { fetched ->
                    VerifiedExtraContentStore.saveCachedTajweedForSurah(app, surahNumber, fetched)
                    _tajweedMap.value = _tajweedMap.value + fetched
                    preferencesRepository.setVerifiedTajweedSourceLabel(AlQuranCloudService.TAJWEED_SOURCE_NAME)
                }
                .onFailure { err ->
                    _uiMessages.tryEmit(
                        err.localizedMessage ?: "তাজবিদ ডেটা লোড করা যায়নি। ইন্টারনেট সংযোগ যাচাই করুন।"
                    )
                }
            _isLoadingTajweed.value = false
        }
    }

    fun setTajweedEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setTajweedEnabled(enabled)
            if (enabled) {
                val current = _selectedSurahNumber.value
                if (current != null) {
                    ensureTajweedForSurah(current)
                }
            }
        }
    }

    fun dismissAudioSetupDialog() {
        _showAudioSetupDialog.value = false
    }

    fun emitMessage(message: String) {
        _uiMessages.tryEmit(message)
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}
