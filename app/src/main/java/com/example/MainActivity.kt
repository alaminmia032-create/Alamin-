package com.example

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutFromGoogle
import com.example.data.local.DuaZikrItem
import com.example.data.model.AdminConfig
import com.example.data.model.AppBrandingConfig
import com.example.data.model.AppNotice
import com.example.data.model.AppReleaseInfoConfig
import com.example.data.model.BuiltinCardTarget
import com.example.data.model.CloudDuaItem
import com.example.data.model.DisplayBookmark
import com.example.data.model.HomeCardItem
import com.example.data.model.HomeCardType
import com.example.data.model.LastReadPosition
import com.example.data.model.QariSource
import com.example.data.model.QuizQuestionItem
import com.example.data.model.SurahEntity
import com.example.data.remote.AdminContentRepository
import com.example.data.remote.AdminRepository
import com.example.data.remote.FirebaseRuntime
import com.example.data.remote.FirebaseServices
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.ReleaseAndFeedbackRepository
import com.example.debug.DebugCrashHandler
import com.example.ui.components.ApiAudioSetupDialog
import com.example.ui.components.AudioNotConfiguredDialog
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.components.SchemaGuideDialog
import com.example.ui.components.TafsirSourceRequiredDialog
import com.example.ui.components.TajweedSettingsDialog
import com.example.ui.screens.AboutPrivacyScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AsmaulHusnaScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.CustomTextPageScreen
import com.example.ui.screens.DebugCrashLogScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.DuaZikrScreen
import com.example.ui.screens.FeedbackScreen
import com.example.ui.screens.HijriCalendarScreen
import com.example.ui.screens.JuzReaderScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.RamadanScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.ReadingProgressScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SurahListScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.screens.WordByWordScreen
import com.example.ui.theme.AlaminQuranTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.CloudSyncViewModel
import com.example.viewmodel.CloudUiState
import com.example.viewmodel.QuranAppViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val iconRes: Int?,
    val testTag: String
) {
    SURAHS(
        R.string.nav_surahs,
        Icons.AutoMirrored.Rounded.MenuBook,
        Icons.AutoMirrored.Rounded.MenuBook,
        R.drawable.ic_panel_sura,
        "tab_surahs"
    ),
    TOOLS(
        R.string.nav_tools,
        Icons.Rounded.GridView,
        Icons.Outlined.GridView,
        null,
        "tab_tools"
    ),
    BOOKMARKS(
        R.string.nav_bookmarks,
        Icons.Rounded.Bookmark,
        Icons.Outlined.BookmarkBorder,
        R.drawable.ic_panel_bookmark,
        "tab_bookmarks"
    ),
    DOWNLOADS(
        R.string.nav_downloads,
        Icons.Rounded.DownloadForOffline,
        Icons.Outlined.DownloadForOffline,
        R.drawable.ic_panel_audio,
        "tab_downloads"
    ),
    SETTINGS(
        R.string.nav_settings,
        Icons.Rounded.Settings,
        Icons.Outlined.Settings,
        R.drawable.ic_panel_settings,
        "tab_settings"
    )
}

private enum class ToolScreen {
    PRAYER_TIMES,
    QIBLA,
    TASBIH,
    PROGRESS,
    HIJRI_CALENDAR,
    RAMADAN,
    DUA_ZIKR,
    ASMAUL_HUSNA,
    WORD_BY_WORD,
    QUIZ
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var debugCrashLog by remember {
                mutableStateOf(
                    if (BuildConfig.DEBUG) DebugCrashHandler.readCrashLog(this@MainActivity) else null
                )
            }
            val activeCrashLog = debugCrashLog
            if (BuildConfig.DEBUG && activeCrashLog != null) {
                AlaminQuranTheme {
                    DebugCrashLogScreen(
                        crashLog = activeCrashLog,
                        onClearAndContinue = {
                            DebugCrashHandler.clearCrashLog(this@MainActivity)
                            debugCrashLog = null
                        },
                        onContinueKeepingLog = {
                            debugCrashLog = null
                        }
                    )
                }
                return@setContent
            }

            val firebaseServices = remember { FirebaseRuntime.initializeSafely(this@MainActivity) }
            val appViewModel: QuranAppViewModel = viewModel()
            val prefs by appViewModel.preferences.collectAsStateWithLifecycle()
            val adminViewModel: AdminViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val services = FirebaseRuntime.initializeSafely(app)
                        AdminViewModel(
                            repository = AdminRepository(services.db, services.auth),
                            contentRepository = AdminContentRepository(services.db, services.auth),
                            releaseFeedbackRepository = ReleaseAndFeedbackRepository(services.db, services.auth)
                        )
                    }
                }
            )
            val brandingState by adminViewModel.brandingState.collectAsStateWithLifecycle()
            val effectiveBranding: AppBrandingConfig = remember(brandingState, prefs.cachedBrandingJson) {
                val cloud = (brandingState as? CloudUiState.Success)?.data
                when {
                    cloud != null -> cloud
                    prefs.cachedBrandingJson.isNotBlank() ->
                        AppBrandingConfig.fromJsonString(prefs.cachedBrandingJson) ?: AppBrandingConfig()
                    else -> AppBrandingConfig()
                }
            }
            LaunchedEffect(brandingState) {
                val cloud = (brandingState as? CloudUiState.Success)?.data ?: return@LaunchedEffect
                appViewModel.preferencesRepository.saveCachedBrandingJson(cloud.toJsonString())
            }

            AlaminQuranTheme(
                themeMode = prefs.themeMode,
                branding = effectiveBranding
            ) {
                AlaminQuranApp(
                    appViewModel = appViewModel,
                    adminViewModel = adminViewModel,
                    effectiveBranding = effectiveBranding,
                    firebaseServices = firebaseServices
                )
            }
        }
    }
}

@Composable
private fun AlaminQuranApp(
    appViewModel: QuranAppViewModel,
    adminViewModel: AdminViewModel,
    effectiveBranding: AppBrandingConfig,
    firebaseServices: FirebaseServices
) {
    val auth = firebaseServices.auth
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth?.currentUser) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        try {
            CredentialManager.create(context)
        } catch (_: Throwable) {
            null
        }
    }

    DisposableEffect(auth) {
        if (auth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth.addAuthStateListener(listener)
            onDispose { auth.removeAuthStateListener(listener) }
        }
    }

    LaunchedEffect(auth, credentialManager) {
        if (auth != null && credentialManager != null && currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope
            )
        }
    }

    Crossfade(targetState = showSplash, label = "splash_crossfade") { isSplash ->
        if (isSplash) {
            SplashScreen(
                appName = effectiveBranding.appName,
                logoUrl = effectiveBranding.logoUrl,
                onFinished = { showSplash = false }
            )
        } else {
            val user = currentUser
            if (user != null && firebaseServices.db != null) {
                key(user.uid) {
                    val cloudViewModel: CloudSyncViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val services = FirebaseRuntime.initializeSafely(app)
                                CloudSyncViewModel(
                                    FirestoreRepository(services.db, services.auth),
                                    user.uid
                                )
                            }
                        }
                    )
                    val cloudBookmarksState by cloudViewModel.bookmarksState.collectAsStateWithLifecycle()
                    val cloudLastReadState by cloudViewModel.lastReadState.collectAsStateWithLifecycle()

                    MainAppContent(
                        appViewModel = appViewModel,
                        adminViewModel = adminViewModel,
                        effectiveBranding = effectiveBranding,
                        currentUser = user,
                        credentialManager = credentialManager,
                        firebaseAvailable = firebaseServices.isAvailable,
                        cloudBookmarksState = cloudBookmarksState,
                        cloudLastReadState = cloudLastReadState,
                        onCloudToggleBookmark = { surah, ayahNum, existingId, feedback ->
                            cloudViewModel.toggleBookmark(surah, ayahNum, existingId, feedback)
                        },
                        onCloudDeleteBookmark = { docId, feedback ->
                            cloudViewModel.deleteBookmark(docId, feedback)
                        },
                        onCloudSaveLastRead = { surah, ayahNum ->
                            cloudViewModel.saveLastRead(surah, ayahNum)
                        }
                    )
                }
            } else {
                MainAppContent(
                    appViewModel = appViewModel,
                    adminViewModel = adminViewModel,
                    effectiveBranding = effectiveBranding,
                    currentUser = user,
                    credentialManager = credentialManager,
                    firebaseAvailable = firebaseServices.isAvailable,
                    cloudBookmarksState = null,
                    cloudLastReadState = null,
                    onCloudToggleBookmark = { _, _, _, _ -> },
                    onCloudDeleteBookmark = { _, _ -> },
                    onCloudSaveLastRead = { _, _ -> }
                )
            }
        }
    }
}

@Composable
private fun MainAppContent(
    appViewModel: QuranAppViewModel,
    adminViewModel: AdminViewModel,
    effectiveBranding: AppBrandingConfig,
    currentUser: FirebaseUser?,
    credentialManager: CredentialManager?,
    firebaseAvailable: Boolean,
    cloudBookmarksState: CloudUiState<List<com.example.data.model.BookmarkItem>>?,
    cloudLastReadState: CloudUiState<com.example.data.model.ReadingStateDoc?>?,
    onCloudToggleBookmark: (SurahEntity, Int, String?, (String) -> Unit) -> Unit,
    onCloudDeleteBookmark: (String, (String) -> Unit) -> Unit,
    onCloudSaveLastRead: (SurahEntity, Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(AppTab.SURAHS) }
    var activeTool by remember { mutableStateOf<ToolScreen?>(null) }
    var activeCustomPageCard by remember { mutableStateOf<HomeCardItem?>(null) }
    var showTafsirDialog by remember { mutableStateOf(false) }
    var showTajweedDialog by remember { mutableStateOf(false) }
    var showApiDialog by remember { mutableStateOf(false) }
    var showSchemaDialog by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }
    var showFeedbackScreen by remember { mutableStateOf(false) }
    var showAboutPrivacyScreen by remember { mutableStateOf(false) }
    var dismissedUpdateVersionCode by remember { mutableStateOf<Int?>(null) }
    var isSigningIn by remember { mutableStateOf(false) }

    val isAdmin = remember(currentUser?.uid) { AdminConfig.isAdminUid(currentUser?.uid) }
    LaunchedEffect(isAdmin) {
        adminViewModel.setAdminStatus(isAdmin)
    }

    val brandingState by adminViewModel.brandingState.collectAsStateWithLifecycle()
    val homeCardsState by adminViewModel.homeCardsState.collectAsStateWithLifecycle()
    val noticesState by adminViewModel.noticesState.collectAsStateWithLifecycle()
    val cloudDuasState by adminViewModel.cloudDuasState.collectAsStateWithLifecycle()
    val quizzesState by adminViewModel.quizzesState.collectAsStateWithLifecycle()
    val qariSourcesState by adminViewModel.qariSourcesState.collectAsStateWithLifecycle()
    val releaseInfoState by adminViewModel.releaseInfoState.collectAsStateWithLifecycle()
    val feedbackMessagesState by adminViewModel.feedbackMessagesState.collectAsStateWithLifecycle()

    val preferences by appViewModel.preferences.collectAsStateWithLifecycle()

    LaunchedEffect(homeCardsState) {
        val cloud = (homeCardsState as? CloudUiState.Success)?.data ?: return@LaunchedEffect
        appViewModel.preferencesRepository.saveCachedHomeCardsJson(HomeCardItem.listToJson(cloud))
    }
    LaunchedEffect(noticesState) {
        val cloud = (noticesState as? CloudUiState.Success)?.data ?: return@LaunchedEffect
        appViewModel.preferencesRepository.saveCachedNoticesJson(AppNotice.listToJson(cloud))
    }
    LaunchedEffect(cloudDuasState) {
        val cloud = (cloudDuasState as? CloudUiState.Success)?.data ?: return@LaunchedEffect
        appViewModel.preferencesRepository.saveCachedCloudDuasJson(CloudDuaItem.listToJson(cloud))
    }
    LaunchedEffect(quizzesState) {
        val cloud = (quizzesState as? CloudUiState.Success)?.data ?: return@LaunchedEffect
        appViewModel.preferencesRepository.saveCachedQuizzesJson(QuizQuestionItem.listToJson(cloud))
    }
    LaunchedEffect(qariSourcesState) {
        val cloud = (qariSourcesState as? CloudUiState.Success)?.data ?: return@LaunchedEffect
        appViewModel.preferencesRepository.saveCachedQarisJson(QariSource.listToJson(cloud))
    }
    LaunchedEffect(releaseInfoState) {
        val cloud = (releaseInfoState as? CloudUiState.Success)?.data ?: return@LaunchedEffect
        appViewModel.preferencesRepository.saveCachedReleaseInfoJson(cloud.toJsonString())
    }

    val effectiveReleaseInfo: AppReleaseInfoConfig = remember(releaseInfoState, preferences.cachedReleaseInfoJson) {
        val cloud = (releaseInfoState as? CloudUiState.Success)?.data
        when {
            cloud != null -> cloud
            preferences.cachedReleaseInfoJson.isNotBlank() ->
                AppReleaseInfoConfig.fromJsonString(preferences.cachedReleaseInfoJson) ?: AppReleaseInfoConfig()
            else -> AppReleaseInfoConfig()
        }
    }
    val hasUpdateAvailable = remember(effectiveReleaseInfo) {
        effectiveReleaseInfo.updateEnabled &&
            effectiveReleaseInfo.latestVersionCode > BuildConfig.VERSION_CODE &&
            effectiveReleaseInfo.downloadUrl.trim().startsWith("https://")
    }
    val activeHomeUpdateNotice: AppReleaseInfoConfig? =
        if (hasUpdateAvailable && dismissedUpdateVersionCode != effectiveReleaseInfo.latestVersionCode) {
            effectiveReleaseInfo
        } else null

    val shareApp: () -> Unit = {
        val appTitle = effectiveBranding.appName.ifBlank { context.getString(R.string.app_full_name) }
        val customMsg = effectiveReleaseInfo.shareMessage.trim()
        val url = effectiveReleaseInfo.shareUrl.trim()
        val shareText = buildString {
            append(appTitle)
            if (customMsg.isNotBlank()) {
                append("\n")
                append(customMsg)
            }
            if (url.startsWith("https://")) {
                append("\n\n")
                append(url)
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "অ্যাপ শেয়ার করুন"))
    }

    val openUpdateDownload: () -> Unit = {
        val url = effectiveReleaseInfo.downloadUrl.trim()
        if (url.startsWith("https://")) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: ActivityNotFoundException) {
                appViewModel.emitMessage("লিংক খোলার মতো ব্রাউজার পাওয়া যায়নি।")
            }
        } else {
            appViewModel.emitMessage("সঠিক https:// ডাউনলোড লিংক যুক্ত করা হয়নি।")
        }
    }

    val openContactEmail: (String) -> Unit = { email ->
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:$email")
                putExtra(Intent.EXTRA_SUBJECT, "${effectiveBranding.appName} - যোগাযোগ/ডেটা অনুরোধ")
            }
            context.startActivity(Intent.createChooser(intent, "ইমেইল পাঠান"))
        } catch (_: ActivityNotFoundException) {
            appViewModel.emitMessage("কোনো ইমেইল অ্যাপ পাওয়া যায়নি: $email")
        }
    }

    val effectiveHomeCards: List<HomeCardItem> = remember(homeCardsState, preferences.cachedHomeCardsJson) {
        val cloud = (homeCardsState as? CloudUiState.Success)?.data
        val cached = if (preferences.cachedHomeCardsJson.isNotBlank()) {
            HomeCardItem.listFromJson(preferences.cachedHomeCardsJson)
        } else emptyList()
        val baseCards = when {
            !cloud.isNullOrEmpty() -> cloud.sortedBy { it.sortOrder }
            cached.isNotEmpty() -> cached
            else -> HomeCardItem.DEFAULT_HOME_CARDS
        }
        val presentTargets = baseCards
            .filter { HomeCardType.fromRaw(it.cardType) == HomeCardType.BUILTIN }
            .map { it.actionTarget }
            .toSet()
        val startOrder = (baseCards.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val missingDefaults = HomeCardItem.DEFAULT_HOME_CARDS
            .filter { it.actionTarget !in presentTargets }
            .mapIndexed { idx, card -> card.copy(sortOrder = startOrder + idx) }
        baseCards + missingDefaults
    }
    val activeNotices: List<AppNotice> = remember(noticesState, preferences.cachedNoticesJson) {
        val cloud = (noticesState as? CloudUiState.Success)?.data
        val source = cloud ?: if (preferences.cachedNoticesJson.isNotBlank()) {
            AppNotice.listFromJson(preferences.cachedNoticesJson)
        } else emptyList()
        source.filter { it.active }
    }
    val activeQaris: List<QariSource> = remember(qariSourcesState, preferences.cachedQarisJson) {
        val cloud = (qariSourcesState as? CloudUiState.Success)?.data
        val source = cloud ?: if (preferences.cachedQarisJson.isNotBlank()) {
            QariSource.listFromJson(preferences.cachedQarisJson)
        } else emptyList()
        source.filter { it.active }
    }
    val effectiveCloudDuas: List<CloudDuaItem> = remember(cloudDuasState, preferences.cachedCloudDuasJson) {
        val cloud = (cloudDuasState as? CloudUiState.Success)?.data
        val source = cloud ?: if (preferences.cachedCloudDuasJson.isNotBlank()) {
            CloudDuaItem.listFromJson(preferences.cachedCloudDuasJson)
        } else emptyList()
        source.filter { it.active }.sortedBy { it.sortOrder }
    }
    val effectiveQuizzes: List<QuizQuestionItem> = remember(quizzesState, preferences.cachedQuizzesJson) {
        val cloud = (quizzesState as? CloudUiState.Success)?.data
        val source = cloud ?: if (preferences.cachedQuizzesJson.isNotBlank()) {
            QuizQuestionItem.listFromJson(preferences.cachedQuizzesJson)
        } else emptyList()
        source.filter { it.active }.sortedBy { it.sortOrder }
    }

    LaunchedEffect(isAdmin) {
        if (!isAdmin) {
            showAdminPanel = false
            showApiDialog = false
            showSchemaDialog = false
        }
    }
    val selectedQari = remember(activeQaris, preferences.verifiedAudioUrlPattern) {
        activeQaris.firstOrNull { it.audioPattern == preferences.verifiedAudioUrlPattern }
    }
    val allSurahs by appViewModel.allSurahs.collectAsStateWithLifecycle()
    val filteredSurahs by appViewModel.filteredSurahs.collectAsStateWithLifecycle()
    val bengaliSearchResults by appViewModel.bengaliSearchResults.collectAsStateWithLifecycle()
    val searchQuery by appViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedSurah by appViewModel.selectedSurah.collectAsStateWithLifecycle()
    val selectedAyahs by appViewModel.selectedAyahs.collectAsStateWithLifecycle()
    val localBookmarks by appViewModel.localBookmarks.collectAsStateWithLifecycle()
    val downloadedSurahs by appViewModel.downloadedSurahs.collectAsStateWithLifecycle()
    val downloadProgress by appViewModel.downloadProgress.collectAsStateWithLifecycle()
    val playbackState by appViewModel.playbackState.collectAsStateWithLifecycle()
    val isImporting by appViewModel.isImporting.collectAsStateWithLifecycle()
    val isLoadingSurahList by appViewModel.isLoadingSurahList.collectAsStateWithLifecycle()
    val surahListError by appViewModel.surahListError.collectAsStateWithLifecycle()
    val isLoadingAyahs by appViewModel.isLoadingAyahs.collectAsStateWithLifecycle()
    val ayahsError by appViewModel.ayahsError.collectAsStateWithLifecycle()
    val pendingScrollAyah by appViewModel.pendingScrollAyah.collectAsStateWithLifecycle()
    val cachedJuzNumbers by appViewModel.cachedJuzNumbers.collectAsStateWithLifecycle()
    val selectedJuzNumber by appViewModel.selectedJuzNumber.collectAsStateWithLifecycle()
    val selectedJuzAyahs by appViewModel.selectedJuzAyahs.collectAsStateWithLifecycle()
    val isLoadingJuzAyahs by appViewModel.isLoadingJuzAyahs.collectAsStateWithLifecycle()
    val juzAyahsError by appViewModel.juzAyahsError.collectAsStateWithLifecycle()
    val pendingScrollJuzTarget by appViewModel.pendingScrollJuzTarget.collectAsStateWithLifecycle()
    val showAudioSetupDialog by appViewModel.showAudioSetupDialog.collectAsStateWithLifecycle()
    val prayerTimes by appViewModel.prayerTimes.collectAsStateWithLifecycle()
    val isLoadingPrayerTimes by appViewModel.isLoadingPrayerTimes.collectAsStateWithLifecycle()
    val prayerTimesError by appViewModel.prayerTimesError.collectAsStateWithLifecycle()
    val uniqueReadAyahCount by appViewModel.uniqueReadAyahCount.collectAsStateWithLifecycle()
    val hijriCalendar by appViewModel.hijriCalendar.collectAsStateWithLifecycle()
    val isLoadingHijri by appViewModel.isLoadingHijri.collectAsStateWithLifecycle()
    val hijriError by appViewModel.hijriError.collectAsStateWithLifecycle()
    val ramadanData by appViewModel.ramadanData.collectAsStateWithLifecycle()
    val isLoadingRamadan by appViewModel.isLoadingRamadan.collectAsStateWithLifecycle()
    val ramadanError by appViewModel.ramadanError.collectAsStateWithLifecycle()
    val duas by appViewModel.duas.collectAsStateWithLifecycle()
    val asmaulHusna by appViewModel.asmaulHusna.collectAsStateWithLifecycle()
    val wordByWordMap by appViewModel.wordByWordMap.collectAsStateWithLifecycle()
    val tajweedMap by appViewModel.tajweedMap.collectAsStateWithLifecycle()
    val isLoadingTajweed by appViewModel.isLoadingTajweed.collectAsStateWithLifecycle()

    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todayReadCount = if (preferences.todayReadDate == todayKey) preferences.todayReadCount else 0

    LaunchedEffect(Unit) {
        appViewModel.uiMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    var pendingReminderRequest by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val reminderPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingReminderRequest
        pendingReminderRequest = null
        if (granted && pending != null) {
            appViewModel.setDailyReminder(true, pending.first, pending.second)
        } else if (!granted) {
            appViewModel.emitMessage("রিমাইন্ডার পেতে নোটিফিকেশন অনুমতি প্রয়োজন।")
        }
    }

    fun handleDailyReminderChange(enabled: Boolean, hour: Int, minute: Int) {
        if (!enabled) {
            appViewModel.setDailyReminder(false, hour, minute)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingReminderRequest = hour to minute
                reminderPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        appViewModel.setDailyReminder(true, hour, minute)
    }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val jsonPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val label = uri.lastPathSegment?.substringAfterLast('/') ?: "স্থানীয় JSON ফাইল"
            appViewModel.importFromJsonUri(uri, label)
        }
    }

    val openJsonPicker: () -> Unit = {
        jsonPickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }

    val duaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val label = uri.lastPathSegment?.substringAfterLast('/') ?: "যাচাইকৃত দোয়া JSON"
            appViewModel.importDuasJson(uri, label)
        }
    }

    val asmaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val label = uri.lastPathSegment?.substringAfterLast('/') ?: "যাচাইকৃত আসমাউল হুসনা JSON"
            appViewModel.importAsmaulHusnaJson(uri, label)
        }
    }

    val wbwPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val label = uri.lastPathSegment?.substringAfterLast('/') ?: "যাচাইকৃত শব্দে শব্দে JSON"
            appViewModel.importWordByWordJson(uri, label)
        }
    }

    val tajweedPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val label = uri.lastPathSegment?.substringAfterLast('/') ?: "যাচাইকৃত তাজবিদ JSON"
            appViewModel.importTajweedJson(uri, label)
        }
    }

    val triggerGoogleSignIn: () -> Unit = {
        val cm = credentialManager
        if (!firebaseAvailable || cm == null) {
            scope.launch {
                snackbarHostState.showSnackbar("Firebase সংযুক্ত নেই। অফলাইন মোডে পড়া চালিয়ে যেতে পারেন।")
            }
        } else {
            isSigningIn = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = cm,
                scope = scope,
                onAuthSuccess = {
                    isSigningIn = false
                    scope.launch { snackbarHostState.showSnackbar("Google লগইন সফল হয়েছে।") }
                },
                onAuthError = { msg ->
                    isSigningIn = false
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
                onAuthCancelled = {
                    isSigningIn = false
                }
            )
        }
    }

    val triggerSignOut: () -> Unit = {
        signOutFromGoogle(
            credentialManager = credentialManager,
            scope = scope,
            context = context,
            onSignOutComplete = {
                scope.launch { snackbarHostState.showSnackbar("লগআউট সফল হয়েছে। গেস্ট মোডে পড়া যাবে।") }
            }
        )
    }

    val downloadedMap = remember(downloadedSurahs) {
        downloadedSurahs.associateBy { it.surahNumber }
    }

    val displayBookmarks: List<DisplayBookmark> = remember(currentUser, cloudBookmarksState, localBookmarks) {
        if (currentUser != null && cloudBookmarksState is CloudUiState.Success) {
            cloudBookmarksState.data.map {
                DisplayBookmark(
                    id = it.id,
                    surahNumber = it.surahNumber,
                    ayahNumber = it.ayahNumber,
                    surahNameBn = it.surahNameBn,
                    surahNameAr = it.surahNameAr,
                    note = it.note,
                    updatedAtMillis = it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L,
                    isSynced = true
                )
            }
        } else {
            localBookmarks.map {
                DisplayBookmark(
                    id = it.id,
                    surahNumber = it.surahNumber,
                    ayahNumber = it.ayahNumber,
                    surahNameBn = it.surahNameBn,
                    surahNameAr = it.surahNameAr,
                    note = it.note,
                    updatedAtMillis = it.updatedAtMillis,
                    isSynced = false
                )
            }
        }
    }

    val bookmarkedIdSet = remember(displayBookmarks) {
        displayBookmarks.map { it.id }.toSet()
    }

    val effectiveLastRead: LastReadPosition? = remember(currentUser, cloudLastReadState, preferences.localLastRead) {
        val cloudDoc = (cloudLastReadState as? CloudUiState.Success)?.data
        if (currentUser != null && cloudDoc != null) {
            val cloudTime = cloudDoc.updatedAt?.toDate()?.time ?: 0L
            val local = preferences.localLastRead
            if (local != null && local.updatedAtMillis > cloudTime) local
            else LastReadPosition(
                surahNumber = cloudDoc.surahNumber,
                ayahNumber = cloudDoc.ayahNumber,
                surahNameBn = cloudDoc.surahNameBn,
                surahNameAr = cloudDoc.surahNameAr,
                updatedAtMillis = cloudTime
            )
        } else {
            preferences.localLastRead
        }
    }

    val matchingLastReadJuz: Int? = remember(
        effectiveLastRead,
        preferences.lastReadJuzNumber,
        preferences.lastReadJuzSurah,
        preferences.lastReadJuzAyah
    ) {
        val juzNum = preferences.lastReadJuzNumber
        if (
            juzNum != null &&
            effectiveLastRead != null &&
            preferences.lastReadJuzSurah == effectiveLastRead.surahNumber &&
            preferences.lastReadJuzAyah == effectiveLastRead.ayahNumber
        ) juzNum else null
    }

    val mergedDuas: List<DuaZikrItem> = remember(effectiveCloudDuas, duas) {
        val cloudItems = effectiveCloudDuas.map {
            DuaZikrItem(
                id = "cloud_${it.id}",
                category = it.category,
                title = it.title,
                arabic = it.arabic,
                transliteration = it.transliteration,
                translationBn = it.translationBn,
                reference = it.reference
            )
        }
        cloudItems + duas
    }
    val mergedDuaSourceLabel = remember(effectiveCloudDuas, preferences.verifiedDuaSourceLabel) {
        when {
            effectiveCloudDuas.isNotEmpty() && preferences.verifiedDuaSourceLabel.isNotBlank() ->
                "ক্লাউড + ${preferences.verifiedDuaSourceLabel}"
            effectiveCloudDuas.isNotEmpty() -> "অ্যাডমিন ক্লাউড"
            else -> preferences.verifiedDuaSourceLabel
        }
    }

    val visibleEffectiveHomeCards: List<HomeCardItem> = remember(
        effectiveHomeCards,
        mergedDuas,
        asmaulHusna,
        wordByWordMap
    ) {
        effectiveHomeCards.filter { card ->
            if (HomeCardType.fromRaw(card.cardType) != HomeCardType.BUILTIN) {
                true
            } else {
                when (BuiltinCardTarget.fromRaw(card.actionTarget)) {
                    BuiltinCardTarget.TAFSIR -> false
                    BuiltinCardTarget.DUA_ZIKR -> mergedDuas.isNotEmpty()
                    BuiltinCardTarget.ASMAUL_HUSNA -> asmaulHusna.isNotEmpty()
                    BuiltinCardTarget.WORD_BY_WORD -> wordByWordMap.isNotEmpty()
                    else -> true
                }
            }
        }
    }

    val handleHomeCardClick: (HomeCardItem) -> Unit = { card ->
        when (HomeCardType.fromRaw(card.cardType)) {
            HomeCardType.TEXT_PAGE -> activeCustomPageCard = card
            HomeCardType.WEB_LINK -> {
                val url = card.actionTarget.trim()
                if (url.startsWith("https://")) {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    } catch (_: ActivityNotFoundException) {
                        appViewModel.emitMessage("লিংক খোলার মতো ব্রাউজার পাওয়া যায়নি।")
                    }
                } else {
                    appViewModel.emitMessage("শুধুমাত্র নিরাপদ https:// লিংক খোলা যাবে।")
                }
            }
            HomeCardType.BUILTIN -> {
                when (BuiltinCardTarget.fromRaw(card.actionTarget)) {
                    BuiltinCardTarget.PRAYER_TIMES -> activeTool = ToolScreen.PRAYER_TIMES
                    BuiltinCardTarget.QIBLA -> activeTool = ToolScreen.QIBLA
                    BuiltinCardTarget.TASBIH -> activeTool = ToolScreen.TASBIH
                    BuiltinCardTarget.PROGRESS -> activeTool = ToolScreen.PROGRESS
                    BuiltinCardTarget.HIJRI_CALENDAR -> activeTool = ToolScreen.HIJRI_CALENDAR
                    BuiltinCardTarget.RAMADAN -> activeTool = ToolScreen.RAMADAN
                    BuiltinCardTarget.DUA_ZIKR -> activeTool = ToolScreen.DUA_ZIKR
                    BuiltinCardTarget.QUIZ -> activeTool = ToolScreen.QUIZ
                    BuiltinCardTarget.ASMAUL_HUSNA -> activeTool = ToolScreen.ASMAUL_HUSNA
                    BuiltinCardTarget.WORD_BY_WORD -> activeTool = ToolScreen.WORD_BY_WORD
                    BuiltinCardTarget.TAJWEED -> showTajweedDialog = true
                    BuiltinCardTarget.TAFSIR -> showTafsirDialog = true
                    BuiltinCardTarget.BOOKMARKS -> currentTab = AppTab.BOOKMARKS
                    BuiltinCardTarget.DOWNLOADS -> currentTab = AppTab.DOWNLOADS
                    BuiltinCardTarget.SETTINGS -> currentTab = AppTab.SETTINGS
                    BuiltinCardTarget.SURAH_TAB,
                    BuiltinCardTarget.PARA_TAB,
                    null -> Unit
                }
            }
        }
    }

    val activeSurah = selectedSurah
    val activeJuz = selectedJuzNumber
    val customPageCard = activeCustomPageCard
    if (showAdminPanel && isAdmin) {
        AdminPanelScreen(
            brandingState = brandingState,
            fallbackBranding = effectiveBranding,
            homeCardsState = homeCardsState,
            noticesState = noticesState,
            cloudDuasState = cloudDuasState,
            quizzesState = quizzesState,
            qariSourcesState = qariSourcesState,
            releaseInfoState = releaseInfoState,
            fallbackReleaseInfo = effectiveReleaseInfo,
            feedbackMessagesState = feedbackMessagesState,
            onBack = { showAdminPanel = false },
            onSaveBranding = { config ->
                adminViewModel.saveBranding(config) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onSaveHomeCard = { item ->
                adminViewModel.saveHomeCard(item) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onDeleteHomeCard = { id ->
                adminViewModel.deleteHomeCard(id) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onSwapHomeCardOrder = { first, second ->
                adminViewModel.swapHomeCardOrder(first, second) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onSeedDefaultHomeCards = { defaults ->
                adminViewModel.seedDefaultHomeCards(defaults) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onSaveNotice = { id, title, message, active ->
                adminViewModel.saveNotice(id, title, message, active) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onDeleteNotice = { id ->
                adminViewModel.deleteNotice(id) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onSaveDua = { item ->
                adminViewModel.saveCloudDua(item) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onDeleteDua = { id ->
                adminViewModel.deleteCloudDua(id) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onSaveQuiz = { item ->
                adminViewModel.saveQuiz(item) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onDeleteQuiz = { id ->
                adminViewModel.deleteQuiz(id) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onSaveQari = { id, name, pattern, type, active ->
                adminViewModel.saveQariSource(id, name, pattern, type, active) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onDeleteQari = { id ->
                adminViewModel.deleteQariSource(id) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onSaveReleaseInfo = { config ->
                adminViewModel.saveReleaseInfo(config) { msg ->
                    appViewModel.emitMessage(msg)
                }
            },
            onDeleteFeedback = { id ->
                adminViewModel.deleteFeedback(id) { msg ->
                    appViewModel.emitMessage(msg)
                }
            }
        )
    } else if (showFeedbackScreen) {
        FeedbackScreen(
            isSignedIn = currentUser != null,
            lastSentMillis = preferences.lastFeedbackSentMillis,
            onSignInClick = triggerGoogleSignIn,
            onSubmitFeedback = { category, subject, message, onComplete ->
                adminViewModel.submitFeedback(
                    category = category,
                    subject = subject,
                    message = message,
                    appVersionCode = BuildConfig.VERSION_CODE,
                    appVersionName = BuildConfig.VERSION_NAME,
                    onSuccess = {
                        scope.launch {
                            appViewModel.preferencesRepository.saveLastFeedbackSentMillis(System.currentTimeMillis())
                        }
                        onComplete(true)
                    },
                    onFeedback = { msg ->
                        appViewModel.emitMessage(msg)
                        if (!msg.contains("সফলভাবে")) onComplete(false)
                    }
                )
            },
            onBack = { showFeedbackScreen = false }
        )
    } else if (showAboutPrivacyScreen) {
        AboutPrivacyScreen(
            branding = effectiveBranding,
            releaseInfo = effectiveReleaseInfo,
            hasUpdateAvailable = hasUpdateAvailable,
            onShareApp = shareApp,
            onOpenFeedback = {
                showAboutPrivacyScreen = false
                showFeedbackScreen = true
            },
            onOpenUpdateDownload = openUpdateDownload,
            onOpenContactEmail = openContactEmail,
            onBack = { showAboutPrivacyScreen = false }
        )
    } else if (customPageCard != null) {
        CustomTextPageScreen(
            card = customPageCard,
            onBack = { activeCustomPageCard = null }
        )
    } else if (activeJuz != null) {
        JuzReaderScreen(
            juzNumber = activeJuz,
            ayahs = selectedJuzAyahs,
            isLoading = isLoadingJuzAyahs,
            errorMessage = juzAyahsError,
            arabicFontSizeSp = preferences.arabicFontSizeSp,
            bengaliFontSizeSp = preferences.bengaliFontSizeSp,
            bookmarkedIds = bookmarkedIdSet,
            lastReadSurahNumber = effectiveLastRead?.surahNumber,
            lastReadAyahNumber = effectiveLastRead?.ayahNumber,
            playbackState = playbackState,
            pendingScrollTarget = pendingScrollJuzTarget,
            onScrollConsumed = { appViewModel.consumePendingJuzScroll() },
            onRetryLoad = { appViewModel.retryLoadCurrentJuz() },
            onBack = { appViewModel.closeJuz() },
            onArabicFontChange = { appViewModel.setArabicFontSize(it) },
            onBengaliFontChange = { appViewModel.setBengaliFontSize(it) },
            onTogglePlayPause = { appViewModel.audioPlayer.togglePlayPause() },
            onNextAyah = { appViewModel.audioPlayer.nextAyah() },
            onPreviousAyah = { appViewModel.audioPlayer.previousAyah() },
            onCloseAudio = { appViewModel.audioPlayer.stopAndClear() },
            onToggleBookmark = { ayah, isBookmarked ->
                val surahMeta = allSurahs.firstOrNull { it.number == ayah.surahNumber } ?: SurahEntity(
                    number = ayah.surahNumber,
                    nameAr = ayah.surahNameAr,
                    nameBn = ayah.surahNameBn,
                    nameEn = ayah.surahNameEn
                )
                if (currentUser != null) {
                    val docId = if (isBookmarked) "s${ayah.surahNumber}_a${ayah.ayahNumber}" else null
                    onCloudToggleBookmark(surahMeta, ayah.ayahNumber, docId) { msg ->
                        appViewModel.emitMessage(msg)
                    }
                } else {
                    appViewModel.toggleLocalBookmark(surahMeta, ayah.ayahNumber, isBookmarked)
                }
            },
            onMarkLastRead = { ayah ->
                val surahMeta = allSurahs.firstOrNull { it.number == ayah.surahNumber } ?: SurahEntity(
                    number = ayah.surahNumber,
                    nameAr = ayah.surahNameAr,
                    nameBn = ayah.surahNameBn,
                    nameEn = ayah.surahNameEn
                )
                appViewModel.saveJuzLastRead(activeJuz, ayah)
                if (currentUser != null) onCloudSaveLastRead(surahMeta, ayah.ayahNumber)
                appViewModel.emitMessage("শেষ পড়া আয়াত সংরক্ষিত হয়েছে।")
            },
            onAutoSaveLastRead = { ayah ->
                appViewModel.saveJuzLastRead(activeJuz, ayah)
            }
        )
    } else if (activeSurah != null) {
        ReaderScreen(
            surah = activeSurah,
            ayahs = selectedAyahs,
            isLoadingAyahs = isLoadingAyahs,
            ayahsError = ayahsError,
            onRetryLoad = { appViewModel.retryLoadCurrentSurah() },
            arabicFontSizeSp = preferences.arabicFontSizeSp,
            bengaliFontSizeSp = preferences.bengaliFontSizeSp,
            bookmarkedIds = bookmarkedIdSet,
            lastReadAyah = effectiveLastRead?.takeIf { it.surahNumber == activeSurah.number }?.ayahNumber,
            playbackState = playbackState,
            isDownloaded = downloadedMap.containsKey(activeSurah.number),
            downloadProgress = downloadProgress[activeSurah.number],
            pendingScrollAyah = pendingScrollAyah,
            onScrollConsumed = { appViewModel.consumePendingScroll() },
            onBack = { appViewModel.closeSurah() },
            onArabicFontChange = { appViewModel.setArabicFontSize(it) },
            onBengaliFontChange = { appViewModel.setBengaliFontSize(it) },
            onPlayAyah = { ayahNum ->
                ensureNotificationPermission()
                appViewModel.playFromAyah(activeSurah, selectedAyahs, ayahNum, selectedQari)
                if (currentUser != null) onCloudSaveLastRead(activeSurah, ayahNum)
            },
            onPlayHifzRange = { startAyah, endAyah, repeatCount ->
                ensureNotificationPermission()
                appViewModel.playHifzRange(
                    surah = activeSurah,
                    ayahs = selectedAyahs,
                    startAyahNumber = startAyah,
                    endAyahNumber = endAyah,
                    repeatCount = repeatCount,
                    selectedQari = selectedQari
                )
                if (currentUser != null) onCloudSaveLastRead(activeSurah, minOf(startAyah, endAyah))
            },
            onTogglePlayPause = { appViewModel.audioPlayer.togglePlayPause() },
            onNextAyah = { appViewModel.audioPlayer.nextAyah() },
            onPreviousAyah = { appViewModel.audioPlayer.previousAyah() },
            onCloseAudio = { appViewModel.audioPlayer.stopAndClear() },
            onToggleBookmark = { ayahNum, isBookmarked ->
                if (currentUser != null) {
                    val docId = if (isBookmarked) "s${activeSurah.number}_a$ayahNum" else null
                    onCloudToggleBookmark(activeSurah, ayahNum, docId) { msg ->
                        appViewModel.emitMessage(msg)
                    }
                } else {
                    appViewModel.toggleLocalBookmark(activeSurah, ayahNum, isBookmarked)
                }
            },
            onMarkLastRead = { ayahNum ->
                appViewModel.saveLocalLastRead(activeSurah, ayahNum)
                if (currentUser != null) onCloudSaveLastRead(activeSurah, ayahNum)
                appViewModel.emitMessage("শেষ পড়া আয়াত সংরক্ষিত হয়েছে।")
            },
            onDownloadSurah = {
                ensureNotificationPermission()
                appViewModel.downloadSurah(activeSurah, selectedQari)
            },
            onOpenTafsir = null,
            tajweedEnabled = preferences.tajweedEnabled,
            tajweedMap = tajweedMap,
            onOpenTajweedSettings = { showTajweedDialog = true },
            wordByWordMap = wordByWordMap,
            onErrorMessage = { msg -> appViewModel.emitMessage(msg) }
        )
    } else if (activeTool != null) {
        when (activeTool) {
            ToolScreen.PRAYER_TIMES -> PrayerTimesScreen(
                prayerTimes = prayerTimes,
                isLoading = isLoadingPrayerTimes,
                errorMessage = prayerTimesError,
                enabledReminders = preferences.enabledPrayerReminders,
                onBack = { activeTool = null },
                onFetchForCurrentLocation = { appViewModel.fetchPrayerTimesForCurrentLocation() },
                onTogglePrayerReminder = { key, enabled -> appViewModel.togglePrayerReminder(key, enabled) },
                onPermissionMessage = { msg -> appViewModel.emitMessage(msg) }
            )
            ToolScreen.QIBLA -> QiblaScreen(
                onBack = { activeTool = null },
                onPermissionMessage = { msg -> appViewModel.emitMessage(msg) }
            )
            ToolScreen.TASBIH -> TasbihScreen(
                count = preferences.tasbihCount,
                target = preferences.tasbihTarget,
                rounds = preferences.tasbihRounds,
                label = preferences.tasbihLabel,
                onBack = { activeTool = null },
                onIncrement = { appViewModel.incrementTasbih() },
                onReset = { appViewModel.resetTasbih() },
                onTargetChange = { appViewModel.setTasbihTarget(it) },
                onLabelChange = { appViewModel.setTasbihLabel(it) }
            )
            ToolScreen.PROGRESS -> ReadingProgressScreen(
                dailyGoal = preferences.dailyAyahGoal,
                todayReadCount = todayReadCount,
                streakDays = preferences.streakDays,
                uniqueReadAyahCount = uniqueReadAyahCount,
                onBack = { activeTool = null },
                onDailyGoalChange = { appViewModel.setDailyAyahGoal(it) },
                onResetKhatam = { appViewModel.resetKhatamProgress() }
            )
            ToolScreen.HIJRI_CALENDAR -> HijriCalendarScreen(
                calendarData = hijriCalendar,
                isLoading = isLoadingHijri,
                errorMessage = hijriError,
                hijriDayOffset = preferences.hijriDayOffset,
                onBack = { activeTool = null },
                onLoadMonth = { month, year -> appViewModel.loadHijriMonth(month, year) },
                onOffsetChange = { appViewModel.setHijriDayOffset(it) }
            )
            ToolScreen.RAMADAN -> RamadanScreen(
                ramadanData = ramadanData,
                hijriDayOffset = preferences.hijriDayOffset,
                isLoading = isLoadingRamadan,
                errorMessage = ramadanError,
                sehriReminderEnabled = preferences.sehriReminderEnabled,
                iftarReminderEnabled = preferences.iftarReminderEnabled,
                onBack = { activeTool = null },
                onFetchForCurrentLocation = { appViewModel.fetchRamadanForCurrentLocation() },
                onToggleReminders = { sehri, iftar -> appViewModel.setRamadanReminders(sehri, iftar) },
                onPermissionMessage = { msg -> appViewModel.emitMessage(msg) }
            )
            ToolScreen.DUA_ZIKR -> DuaZikrScreen(
                items = mergedDuas,
                sourceLabel = mergedDuaSourceLabel,
                isAdmin = isAdmin,
                onBack = { activeTool = null },
                onImportJsonClick = {
                    duaPickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            )
            ToolScreen.ASMAUL_HUSNA -> AsmaulHusnaScreen(
                items = asmaulHusna,
                sourceLabel = preferences.verifiedAsmaulHusnaSourceLabel,
                isAdmin = isAdmin,
                onBack = { activeTool = null },
                onImportJsonClick = {
                    asmaPickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            )
            ToolScreen.WORD_BY_WORD -> WordByWordScreen(
                wordMap = wordByWordMap,
                sourceLabel = preferences.verifiedWordByWordSourceLabel,
                isAdmin = isAdmin,
                onBack = { activeTool = null },
                onImportJsonClick = {
                    wbwPickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            )
            ToolScreen.QUIZ -> QuizScreen(
                questions = effectiveQuizzes,
                onBack = { activeTool = null }
            )
            null -> Unit
        }
    } else {
        if (currentTab != AppTab.SURAHS) {
            BackHandler { currentTab = AppTab.SURAHS }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        Column {
                            if (playbackState.currentSurahNumber != null) {
                                MiniAudioPlayerBar(
                                    playbackState = playbackState,
                                    onTogglePlayPause = { appViewModel.audioPlayer.togglePlayPause() },
                                    onPrevious = { appViewModel.audioPlayer.previousAyah() },
                                    onNext = { appViewModel.audioPlayer.nextAyah() },
                                    onClose = { appViewModel.audioPlayer.stopAndClear() }
                                )
                            }
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            val res = tab.iconRes
                                            if (res != null) {
                                                Image(
                                                    painter = painterResource(id = res),
                                                    contentDescription = stringResource(tab.labelRes),
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .alpha(if (selected) 1f else 0.72f)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            }
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        val res = tab.iconRes
                                        if (res != null) {
                                            Image(
                                                painter = painterResource(id = res),
                                                contentDescription = stringResource(tab.labelRes),
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .alpha(if (selected) 1f else 0.72f)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        }
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag("${tab.testTag}_rail")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            AppTab.SURAHS -> SurahListScreen(
                                surahs = filteredSurahs,
                                bengaliSearchResults = bengaliSearchResults,
                                totalSurahsCount = allSurahs.size,
                                searchQuery = searchQuery,
                                onSearchChange = { appViewModel.updateSearchQuery(it) },
                                lastRead = effectiveLastRead,
                                lastReadJuzNumber = matchingLastReadJuz,
                                cachedJuzNumbers = cachedJuzNumbers,
                                activeNotices = activeNotices,
                                isSignedIn = currentUser != null,
                                isAdmin = isAdmin,
                                downloadedMap = downloadedMap,
                                downloadProgressMap = downloadProgress,
                                isImporting = isImporting,
                                isLoadingSurahList = isLoadingSurahList,
                                surahListError = surahListError,
                                onRetryLoadSurahs = { appViewModel.loadSurahListFromAlQuranCloud() },
                                onOpenSurah = { num, ayah -> appViewModel.openSurah(num, ayah) },
                                onOpenJuz = { juzNum, surahNum, ayahNum ->
                                    appViewModel.openJuz(juzNum, surahNum, ayahNum)
                                },
                                onDownloadSurah = {
                                    ensureNotificationPermission()
                                    appViewModel.downloadSurah(it, selectedQari)
                                },
                                onImportJsonClick = openJsonPicker,
                                onConfigureApiClick = { showApiDialog = true },
                                onShowSchemaClick = { showSchemaDialog = true },
                                branding = effectiveBranding,
                                homeCards = visibleEffectiveHomeCards,
                                onHomeCardClick = handleHomeCardClick,
                                updateNotice = activeHomeUpdateNotice,
                                onOpenUpdateDownload = openUpdateDownload,
                                onDismissUpdateNotice = {
                                    dismissedUpdateVersionCode = effectiveReleaseInfo.latestVersionCode
                                }
                            )

                            AppTab.TOOLS -> ToolsHubScreen(
                                dailyGoal = preferences.dailyAyahGoal,
                                todayReadCount = todayReadCount,
                                uniqueReadCount = uniqueReadAyahCount,
                                tasbihCount = preferences.tasbihCount,
                                tasbihTarget = preferences.tasbihTarget,
                                tajweedEnabled = preferences.tajweedEnabled,
                                onOpenPrayerTimes = { activeTool = ToolScreen.PRAYER_TIMES },
                                onOpenQibla = { activeTool = ToolScreen.QIBLA },
                                onOpenTasbih = { activeTool = ToolScreen.TASBIH },
                                onOpenProgress = { activeTool = ToolScreen.PROGRESS },
                                onOpenTafsirInfo = { showTafsirDialog = true },
                                onOpenHijriCalendar = { activeTool = ToolScreen.HIJRI_CALENDAR },
                                onOpenRamadan = { activeTool = ToolScreen.RAMADAN },
                                onOpenDuaZikr = { activeTool = ToolScreen.DUA_ZIKR },
                                onOpenAsmaulHusna = { activeTool = ToolScreen.ASMAUL_HUSNA },
                                onOpenWordByWord = { activeTool = ToolScreen.WORD_BY_WORD },
                                onOpenTajweed = { showTajweedDialog = true },
                                onOpenQuiz = { activeTool = ToolScreen.QUIZ },
                                hasTafsir = false,
                                hasDuas = mergedDuas.isNotEmpty(),
                                hasAsmaulHusna = asmaulHusna.isNotEmpty(),
                                hasWordByWord = wordByWordMap.isNotEmpty()
                            )

                            AppTab.BOOKMARKS -> BookmarksScreen(
                                bookmarks = displayBookmarks,
                                isSignedIn = currentUser != null,
                                isLoadingCloud = currentUser != null && cloudBookmarksState is CloudUiState.Loading,
                                cloudError = (cloudBookmarksState as? CloudUiState.Error)?.message,
                                onOpenBookmark = { surahNum, ayahNum ->
                                    appViewModel.openSurah(surahNum, ayahNum)
                                },
                                onDeleteBookmark = { item ->
                                    if (item.isSynced && currentUser != null) {
                                        onCloudDeleteBookmark(item.id) { msg -> appViewModel.emitMessage(msg) }
                                    } else {
                                        appViewModel.deleteLocalBookmarkById(item.id)
                                    }
                                },
                                onSignInClick = triggerGoogleSignIn
                            )

                            AppTab.DOWNLOADS -> DownloadsScreen(
                                downloadedSurahs = downloadedSurahs,
                                progressMap = downloadProgress,
                                onPlayOffline = {
                                    ensureNotificationPermission()
                                    appViewModel.playDownloadedSurah(it)
                                },
                                onDeleteDownload = { appViewModel.deleteDownloadedSurah(it) }
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                preferences = preferences,
                                currentUser = currentUser,
                                isAdmin = isAdmin,
                                activeQaris = activeQaris,
                                isSigningIn = isSigningIn,
                                totalSurahsCount = allSurahs.size,
                                onSignInClick = triggerGoogleSignIn,
                                onSignOutClick = triggerSignOut,
                                onOpenAdminPanel = { if (isAdmin) showAdminPanel = true },
                                onSelectQari = { qari ->
                                    appViewModel.saveVerifiedUrls(
                                        apiUrl = preferences.verifiedApiUrl,
                                        audioUrlPattern = qari?.audioPattern.orEmpty()
                                    )
                                },
                                onThemeModeChange = { appViewModel.setThemeMode(it) },
                                onArabicFontChange = { appViewModel.setArabicFontSize(it) },
                                onBengaliFontChange = { appViewModel.setBengaliFontSize(it) },
                                onDailyReminderChange = { enabled, hour, minute ->
                                    handleDailyReminderChange(enabled, hour, minute)
                                },
                                onImportJsonClick = openJsonPicker,
                                onConfigureApiClick = { showApiDialog = true },
                                onShowSchemaClick = { showSchemaDialog = true },
                                hasUpdateAvailable = hasUpdateAvailable,
                                onShareApp = shareApp,
                                onOpenFeedback = { showFeedbackScreen = true },
                                onOpenAboutPrivacy = { showAboutPrivacyScreen = true },
                                onOpenUpdateDownload = openUpdateDownload
                            )
                        }
                    }
                }
            }
        }
    }

    if (isAdmin && showApiDialog) {
        ApiAudioSetupDialog(
            initialApiUrl = preferences.verifiedApiUrl,
            initialAudioPattern = preferences.verifiedAudioUrlPattern,
            onDismiss = { showApiDialog = false },
            onSaveUrlsOnly = { api, audio -> appViewModel.saveVerifiedUrls(api, audio) },
            onFetchFromApi = { api, audio -> appViewModel.importFromApiUrl(api, audio) }
        )
    }

    if (isAdmin && showSchemaDialog) {
        SchemaGuideDialog(onDismiss = { showSchemaDialog = false })
    }

    if (showAudioSetupDialog) {
        AudioNotConfiguredDialog(
            isAdmin = isAdmin,
            onDismiss = { appViewModel.dismissAudioSetupDialog() },
            onOpenSetup = { if (isAdmin) showApiDialog = true }
        )
    }

    if (showTafsirDialog) {
        TafsirSourceRequiredDialog(
            onDismiss = { showTafsirDialog = false }
        )
    }

    if (showTajweedDialog) {
        TajweedSettingsDialog(
            tajweedEnabled = preferences.tajweedEnabled,
            hasVerifiedData = tajweedMap.isNotEmpty(),
            isLoading = isLoadingTajweed,
            showImportButton = isAdmin,
            sourceLabel = preferences.verifiedTajweedSourceLabel,
            onToggleTajweed = { appViewModel.setTajweedEnabled(it) },
            onImportJsonClick = {
                tajweedPickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onDismiss = { showTajweedDialog = false }
        )
    }
}
