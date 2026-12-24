package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.LastReadPosition
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "alamin_quran_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val arabicFontSizeSp: Float = 26f,
    val bengaliFontSizeSp: Float = 16f,
    val verifiedApiUrl: String = "",
    val verifiedAudioUrlPattern: String = "",
    val dataSourceLabel: String = "",
    val localLastRead: LastReadPosition? = null,
    val lastReadJuzNumber: Int? = null,
    val lastReadJuzSurah: Int? = null,
    val lastReadJuzAyah: Int? = null,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 6,
    val reminderMinute: Int = 0,
    val cachedPrayerTimesJson: String = "",
    val enabledPrayerReminders: Set<String> = emptySet(),
    val tasbihCount: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihRounds: Int = 0,
    val tasbihLabel: String = "সুবহানাল্লাহ",
    val dailyAyahGoal: Int = 20,
    val todayReadDate: String = "",
    val todayReadCount: Int = 0,
    val streakDays: Int = 0,
    val lastGoalMetDate: String = "",
    val tajweedEnabled: Boolean = false,
    val hijriDayOffset: Int = 0,
    val cachedHijriCalendarJson: String = "",
    val cachedRamadanJson: String = "",
    val sehriReminderEnabled: Boolean = false,
    val iftarReminderEnabled: Boolean = false,
    val verifiedDuaSourceLabel: String = "",
    val verifiedAsmaulHusnaSourceLabel: String = "",
    val verifiedWordByWordSourceLabel: String = "",
    val verifiedTajweedSourceLabel: String = "",
    val cachedBrandingJson: String = "",
    val cachedHomeCardsJson: String = "",
    val cachedCloudDuasJson: String = "",
    val cachedQuizzesJson: String = "",
    val cachedNoticesJson: String = "",
    val cachedQarisJson: String = "",
    val cachedReleaseInfoJson: String = "",
    val lastFeedbackSentMillis: Long = 0L
)

class PreferencesRepository(private val context: Context) {
    private val dataStore = context.applicationContext.appDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ARABIC_FONT_SP = floatPreferencesKey("arabic_font_sp")
        val BENGALI_FONT_SP = floatPreferencesKey("bengali_font_sp")
        val VERIFIED_API_URL = stringPreferencesKey("verified_api_url")
        val VERIFIED_AUDIO_URL_PATTERN = stringPreferencesKey("verified_audio_url_pattern")
        val DATA_SOURCE_LABEL = stringPreferencesKey("data_source_label")
        val LAST_READ_SURAH = intPreferencesKey("last_read_surah")
        val LAST_READ_AYAH = intPreferencesKey("last_read_ayah")
        val LAST_READ_SURAH_BN = stringPreferencesKey("last_read_surah_bn")
        val LAST_READ_SURAH_AR = stringPreferencesKey("last_read_surah_ar")
        val LAST_READ_TIME = longPreferencesKey("last_read_time")
        val LAST_READ_JUZ = intPreferencesKey("last_read_juz")
        val LAST_READ_JUZ_SURAH = intPreferencesKey("last_read_juz_surah")
        val LAST_READ_JUZ_AYAH = intPreferencesKey("last_read_juz_ayah")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val CACHED_PRAYER_TIMES_JSON = stringPreferencesKey("cached_prayer_times_json")
        val ENABLED_PRAYER_REMINDERS = stringSetPreferencesKey("enabled_prayer_reminders")
        val TASBIH_COUNT = intPreferencesKey("tasbih_count")
        val TASBIH_TARGET = intPreferencesKey("tasbih_target")
        val TASBIH_ROUNDS = intPreferencesKey("tasbih_rounds")
        val TASBIH_LABEL = stringPreferencesKey("tasbih_label")
        val DAILY_AYAH_GOAL = intPreferencesKey("daily_ayah_goal")
        val TODAY_READ_DATE = stringPreferencesKey("today_read_date")
        val TODAY_READ_COUNT = intPreferencesKey("today_read_count")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LAST_GOAL_MET_DATE = stringPreferencesKey("last_goal_met_date")
        val TAJWEED_ENABLED = booleanPreferencesKey("tajweed_enabled")
        val HIJRI_DAY_OFFSET = intPreferencesKey("hijri_day_offset")
        val CACHED_HIJRI_CALENDAR_JSON = stringPreferencesKey("cached_hijri_calendar_json")
        val CACHED_RAMADAN_JSON = stringPreferencesKey("cached_ramadan_json")
        val SEHRI_REMINDER_ENABLED = booleanPreferencesKey("sehri_reminder_enabled")
        val IFTAR_REMINDER_ENABLED = booleanPreferencesKey("iftar_reminder_enabled")
        val VERIFIED_DUA_SOURCE = stringPreferencesKey("verified_dua_source")
        val VERIFIED_ASMA_SOURCE = stringPreferencesKey("verified_asma_source")
        val VERIFIED_WBW_SOURCE = stringPreferencesKey("verified_wbw_source")
        val VERIFIED_TAJWEED_SOURCE = stringPreferencesKey("verified_tajweed_source")
        val CACHED_BRANDING_JSON = stringPreferencesKey("cached_branding_json")
        val CACHED_HOME_CARDS_JSON = stringPreferencesKey("cached_home_cards_json")
        val CACHED_CLOUD_DUAS_JSON = stringPreferencesKey("cached_cloud_duas_json")
        val CACHED_QUIZZES_JSON = stringPreferencesKey("cached_quizzes_json")
        val CACHED_NOTICES_JSON = stringPreferencesKey("cached_notices_json")
        val CACHED_QARIS_JSON = stringPreferencesKey("cached_qaris_json")
        val CACHED_RELEASE_INFO_JSON = stringPreferencesKey("cached_release_info_json")
        val LAST_FEEDBACK_SENT_MILLIS = longPreferencesKey("last_feedback_sent_millis")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        val themeRaw = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeRaw } ?: ThemeMode.SYSTEM

        val lastSurah = prefs[Keys.LAST_READ_SURAH]
        val lastAyah = prefs[Keys.LAST_READ_AYAH]
        val lastRead = if (lastSurah != null && lastAyah != null) {
            LastReadPosition(
                surahNumber = lastSurah,
                ayahNumber = lastAyah,
                surahNameBn = prefs[Keys.LAST_READ_SURAH_BN].orEmpty(),
                surahNameAr = prefs[Keys.LAST_READ_SURAH_AR].orEmpty(),
                updatedAtMillis = prefs[Keys.LAST_READ_TIME] ?: 0L
            )
        } else null

        val lastJuz = prefs[Keys.LAST_READ_JUZ]?.takeIf { it in 1..30 }

        UserPreferences(
            themeMode = themeMode,
            arabicFontSizeSp = (prefs[Keys.ARABIC_FONT_SP] ?: 26f).coerceIn(18f, 44f),
            bengaliFontSizeSp = (prefs[Keys.BENGALI_FONT_SP] ?: 16f).coerceIn(12f, 28f),
            verifiedApiUrl = prefs[Keys.VERIFIED_API_URL].orEmpty(),
            verifiedAudioUrlPattern = prefs[Keys.VERIFIED_AUDIO_URL_PATTERN].orEmpty(),
            dataSourceLabel = prefs[Keys.DATA_SOURCE_LABEL].orEmpty(),
            localLastRead = lastRead,
            lastReadJuzNumber = lastJuz,
            lastReadJuzSurah = prefs[Keys.LAST_READ_JUZ_SURAH],
            lastReadJuzAyah = prefs[Keys.LAST_READ_JUZ_AYAH],
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = (prefs[Keys.REMINDER_HOUR] ?: 6).coerceIn(0, 23),
            reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            cachedPrayerTimesJson = prefs[Keys.CACHED_PRAYER_TIMES_JSON].orEmpty(),
            enabledPrayerReminders = prefs[Keys.ENABLED_PRAYER_REMINDERS] ?: emptySet(),
            tasbihCount = (prefs[Keys.TASBIH_COUNT] ?: 0).coerceAtLeast(0),
            tasbihTarget = if ((prefs[Keys.TASBIH_TARGET] ?: 33) == 100) 100 else 33,
            tasbihRounds = (prefs[Keys.TASBIH_ROUNDS] ?: 0).coerceAtLeast(0),
            tasbihLabel = prefs[Keys.TASBIH_LABEL] ?: "সুবহানাল্লাহ",
            dailyAyahGoal = (prefs[Keys.DAILY_AYAH_GOAL] ?: 20).coerceIn(5, 300),
            todayReadDate = prefs[Keys.TODAY_READ_DATE].orEmpty(),
            todayReadCount = (prefs[Keys.TODAY_READ_COUNT] ?: 0).coerceAtLeast(0),
            streakDays = (prefs[Keys.STREAK_DAYS] ?: 0).coerceAtLeast(0),
            lastGoalMetDate = prefs[Keys.LAST_GOAL_MET_DATE].orEmpty(),
            tajweedEnabled = prefs[Keys.TAJWEED_ENABLED] ?: false,
            hijriDayOffset = (prefs[Keys.HIJRI_DAY_OFFSET] ?: 0).coerceIn(-2, 2),
            cachedHijriCalendarJson = prefs[Keys.CACHED_HIJRI_CALENDAR_JSON].orEmpty(),
            cachedRamadanJson = prefs[Keys.CACHED_RAMADAN_JSON].orEmpty(),
            sehriReminderEnabled = prefs[Keys.SEHRI_REMINDER_ENABLED] ?: false,
            iftarReminderEnabled = prefs[Keys.IFTAR_REMINDER_ENABLED] ?: false,
            verifiedDuaSourceLabel = prefs[Keys.VERIFIED_DUA_SOURCE].orEmpty(),
            verifiedAsmaulHusnaSourceLabel = prefs[Keys.VERIFIED_ASMA_SOURCE].orEmpty(),
            verifiedWordByWordSourceLabel = prefs[Keys.VERIFIED_WBW_SOURCE].orEmpty(),
            verifiedTajweedSourceLabel = prefs[Keys.VERIFIED_TAJWEED_SOURCE].orEmpty(),
            cachedBrandingJson = prefs[Keys.CACHED_BRANDING_JSON].orEmpty(),
            cachedHomeCardsJson = prefs[Keys.CACHED_HOME_CARDS_JSON].orEmpty(),
            cachedCloudDuasJson = prefs[Keys.CACHED_CLOUD_DUAS_JSON].orEmpty(),
            cachedQuizzesJson = prefs[Keys.CACHED_QUIZZES_JSON].orEmpty(),
            cachedNoticesJson = prefs[Keys.CACHED_NOTICES_JSON].orEmpty(),
            cachedQarisJson = prefs[Keys.CACHED_QARIS_JSON].orEmpty(),
            cachedReleaseInfoJson = prefs[Keys.CACHED_RELEASE_INFO_JSON].orEmpty(),
            lastFeedbackSentMillis = prefs[Keys.LAST_FEEDBACK_SENT_MILLIS] ?: 0L
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setArabicFontSize(sizeSp: Float) {
        dataStore.edit { it[Keys.ARABIC_FONT_SP] = sizeSp.coerceIn(18f, 44f) }
    }

    suspend fun setBengaliFontSize(sizeSp: Float) {
        dataStore.edit { it[Keys.BENGALI_FONT_SP] = sizeSp.coerceIn(12f, 28f) }
    }

    suspend fun setVerifiedUrls(apiUrl: String, audioUrlPattern: String) {
        dataStore.edit {
            it[Keys.VERIFIED_API_URL] = apiUrl.trim()
            it[Keys.VERIFIED_AUDIO_URL_PATTERN] = audioUrlPattern.trim()
        }
    }

    suspend fun setDataSourceLabel(label: String) {
        dataStore.edit { it[Keys.DATA_SOURCE_LABEL] = label.trim() }
    }

    suspend fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        dataStore.edit {
            it[Keys.REMINDER_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun saveCachedPrayerTimesJson(json: String) {
        dataStore.edit { it[Keys.CACHED_PRAYER_TIMES_JSON] = json }
    }

    suspend fun setPrayerReminderEnabled(prayerKey: String, enabled: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.ENABLED_PRAYER_REMINDERS] ?: emptySet()
            prefs[Keys.ENABLED_PRAYER_REMINDERS] = if (enabled) current + prayerKey else current - prayerKey
        }
    }

    suspend fun saveTasbihState(count: Int, target: Int, rounds: Int, label: String) {
        dataStore.edit {
            it[Keys.TASBIH_COUNT] = count.coerceAtLeast(0)
            it[Keys.TASBIH_TARGET] = if (target == 100) 100 else 33
            it[Keys.TASBIH_ROUNDS] = rounds.coerceAtLeast(0)
            it[Keys.TASBIH_LABEL] = label.ifBlank { "সুবহানাল্লাহ" }
        }
    }

    suspend fun setDailyAyahGoal(goal: Int) {
        dataStore.edit { it[Keys.DAILY_AYAH_GOAL] = goal.coerceIn(5, 300) }
    }

    suspend fun incrementTodayReadCount(todayDate: String, yesterdayDate: String) {
        dataStore.edit { prefs ->
            val prevDate = prefs[Keys.TODAY_READ_DATE].orEmpty()
            val newCount = if (prevDate == todayDate) (prefs[Keys.TODAY_READ_COUNT] ?: 0) + 1 else 1
            prefs[Keys.TODAY_READ_DATE] = todayDate
            prefs[Keys.TODAY_READ_COUNT] = newCount

            val goal = (prefs[Keys.DAILY_AYAH_GOAL] ?: 20).coerceIn(5, 300)
            val lastMet = prefs[Keys.LAST_GOAL_MET_DATE].orEmpty()
            if (newCount >= goal && lastMet != todayDate) {
                val prevStreak = prefs[Keys.STREAK_DAYS] ?: 0
                prefs[Keys.STREAK_DAYS] = if (lastMet == yesterdayDate) prevStreak + 1 else 1
                prefs[Keys.LAST_GOAL_MET_DATE] = todayDate
            }
        }
    }

    suspend fun saveLocalLastRead(position: LastReadPosition, juzNumber: Int? = null) {
        dataStore.edit {
            it[Keys.LAST_READ_SURAH] = position.surahNumber
            it[Keys.LAST_READ_AYAH] = position.ayahNumber
            it[Keys.LAST_READ_SURAH_BN] = position.surahNameBn
            it[Keys.LAST_READ_SURAH_AR] = position.surahNameAr
            it[Keys.LAST_READ_TIME] = System.currentTimeMillis()
            if (juzNumber != null && juzNumber in 1..30) {
                it[Keys.LAST_READ_JUZ] = juzNumber
                it[Keys.LAST_READ_JUZ_SURAH] = position.surahNumber
                it[Keys.LAST_READ_JUZ_AYAH] = position.ayahNumber
            } else {
                it.remove(Keys.LAST_READ_JUZ)
                it.remove(Keys.LAST_READ_JUZ_SURAH)
                it.remove(Keys.LAST_READ_JUZ_AYAH)
            }
        }
    }

    suspend fun setTajweedEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TAJWEED_ENABLED] = enabled }
    }

    suspend fun setHijriDayOffset(offset: Int) {
        dataStore.edit { it[Keys.HIJRI_DAY_OFFSET] = offset.coerceIn(-2, 2) }
    }

    suspend fun saveCachedHijriCalendarJson(json: String) {
        dataStore.edit { it[Keys.CACHED_HIJRI_CALENDAR_JSON] = json }
    }

    suspend fun saveCachedRamadanJson(json: String) {
        dataStore.edit { it[Keys.CACHED_RAMADAN_JSON] = json }
    }

    suspend fun setRamadanReminders(sehriEnabled: Boolean, iftarEnabled: Boolean) {
        dataStore.edit {
            it[Keys.SEHRI_REMINDER_ENABLED] = sehriEnabled
            it[Keys.IFTAR_REMINDER_ENABLED] = iftarEnabled
        }
    }

    suspend fun setVerifiedDuaSourceLabel(label: String) {
        dataStore.edit { it[Keys.VERIFIED_DUA_SOURCE] = label.trim() }
    }

    suspend fun setVerifiedAsmaSourceLabel(label: String) {
        dataStore.edit { it[Keys.VERIFIED_ASMA_SOURCE] = label.trim() }
    }

    suspend fun setVerifiedWbwSourceLabel(label: String) {
        dataStore.edit { it[Keys.VERIFIED_WBW_SOURCE] = label.trim() }
    }

    suspend fun setVerifiedTajweedSourceLabel(label: String) {
        dataStore.edit { it[Keys.VERIFIED_TAJWEED_SOURCE] = label.trim() }
    }

    suspend fun saveCachedBrandingJson(json: String) {
        dataStore.edit { it[Keys.CACHED_BRANDING_JSON] = json }
    }

    suspend fun saveCachedHomeCardsJson(json: String) {
        dataStore.edit { it[Keys.CACHED_HOME_CARDS_JSON] = json }
    }

    suspend fun saveCachedCloudDuasJson(json: String) {
        dataStore.edit { it[Keys.CACHED_CLOUD_DUAS_JSON] = json }
    }

    suspend fun saveCachedQuizzesJson(json: String) {
        dataStore.edit { it[Keys.CACHED_QUIZZES_JSON] = json }
    }

    suspend fun saveCachedNoticesJson(json: String) {
        dataStore.edit { it[Keys.CACHED_NOTICES_JSON] = json }
    }

    suspend fun saveCachedQarisJson(json: String) {
        dataStore.edit { it[Keys.CACHED_QARIS_JSON] = json }
    }

    suspend fun saveCachedReleaseInfoJson(json: String) {
        dataStore.edit { it[Keys.CACHED_RELEASE_INFO_JSON] = json }
    }

    suspend fun saveLastFeedbackSentMillis(timestampMillis: Long) {
        dataStore.edit { it[Keys.LAST_FEEDBACK_SENT_MILLIS] = timestampMillis }
    }
}
