package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject

object AdminConfig {
    const val ADMIN_UID = "iu8vRvbhohQzCyTe5026cfLy3no2"

    fun isAdminUid(uid: String?): Boolean = uid == ADMIN_UID
}

@Keep
@IgnoreExtraProperties
data class AppNotice(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("message", message)
        put("active", active)
    }

    companion object {
        fun listToJson(list: List<AppNotice>): String = JSONArray().apply {
            list.forEach { put(it.toJsonObject()) }
        }.toString()

        fun listFromJson(raw: String): List<AppNotice> = try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        AppNotice(
                            id = o.optString("id", "cached_$i"),
                            title = o.optString("title", ""),
                            message = o.optString("message", ""),
                            active = o.optBoolean("active", true)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

@Keep
@IgnoreExtraProperties
data class QariSource(
    @DocumentId val id: String = "",
    val name: String = "",
    val audioPattern: String = "",
    val sourceType: String = QariSourceType.EDITION_API.name,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("audioPattern", audioPattern)
        put("sourceType", sourceType)
        put("active", active)
    }

    companion object {
        fun listToJson(list: List<QariSource>): String = JSONArray().apply {
            list.forEach { put(it.toJsonObject()) }
        }.toString()

        fun listFromJson(raw: String): List<QariSource> = try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        QariSource(
                            id = o.optString("id", "cached_$i"),
                            name = o.optString("name", ""),
                            audioPattern = o.optString("audioPattern", ""),
                            sourceType = o.optString("sourceType", QariSourceType.EDITION_API.name),
                            active = o.optBoolean("active", true)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

enum class QariSourceType(val labelBn: String) {
    EDITION_API("Al Quran Cloud Edition API"),
    URL_PATTERN("সরাসরি MP3 URL প্যাটার্ন");

    companion object {
        fun fromRaw(raw: String): QariSourceType =
            entries.firstOrNull { it.name == raw } ?: EDITION_API
    }
}

enum class ThemePreset(
    val labelBn: String,
    val primaryHex: String,
    val accentHex: String
) {
    EMERALD_GOLD("পান্না ও সোনালি", "#0A5C36", "#C89B2B"),
    TEAL_GOLD("টিল ও সোনালি", "#00695C", "#D4AF37"),
    ROYAL_BLUE_GOLD("নীল ও সোনালি", "#1A3A6C", "#D9A441"),
    OLIVE_BRONZE("জলপাই ও ব্রোঞ্জ", "#3F5A2B", "#C08B3C"),
    BURGUNDY_GOLD("মেরুন ও সোনালি", "#6B1D2C", "#D4AF37"),
    CUSTOM("কাস্টম রং", "#0A5C36", "#C89B2B");

    companion object {
        fun fromRaw(raw: String): ThemePreset =
            entries.firstOrNull { it.name == raw } ?: EMERALD_GOLD
    }
}

@Keep
@IgnoreExtraProperties
data class AppBrandingConfig(
    val appName: String = "Alamin এর কোরআন শরীফ",
    val logoUrl: String = "",
    val themePreset: String = ThemePreset.EMERALD_GOLD.name,
    val primaryColorHex: String = ThemePreset.EMERALD_GOLD.primaryHex,
    val accentColorHex: String = ThemePreset.EMERALD_GOLD.accentHex,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toJsonString(): String = JSONObject().apply {
        put("appName", appName)
        put("logoUrl", logoUrl)
        put("themePreset", themePreset)
        put("primaryColorHex", primaryColorHex)
        put("accentColorHex", accentColorHex)
    }.toString()

    companion object {
        fun isValidHexColor(raw: String): Boolean =
            raw.trim().matches(Regex("^#[0-9A-Fa-f]{6}$"))

        fun fromJsonString(raw: String): AppBrandingConfig? = try {
            val o = JSONObject(raw)
            AppBrandingConfig(
                appName = o.optString("appName", "Alamin এর কোরআন শরীফ").ifBlank { "Alamin এর কোরআন শরীফ" },
                logoUrl = o.optString("logoUrl", ""),
                themePreset = o.optString("themePreset", ThemePreset.EMERALD_GOLD.name),
                primaryColorHex = o.optString("primaryColorHex", ThemePreset.EMERALD_GOLD.primaryHex)
                    .takeIf { isValidHexColor(it) } ?: ThemePreset.EMERALD_GOLD.primaryHex,
                accentColorHex = o.optString("accentColorHex", ThemePreset.EMERALD_GOLD.accentHex)
                    .takeIf { isValidHexColor(it) } ?: ThemePreset.EMERALD_GOLD.accentHex
            )
        } catch (_: Exception) {
            null
        }
    }
}

enum class HomeCardType(val labelBn: String) {
    BUILTIN("অ্যাপের ভেতরের ফিচার"),
    TEXT_PAGE("লেখার পাতা"),
    WEB_LINK("ওয়েব লিংক");

    companion object {
        fun fromRaw(raw: String): HomeCardType =
            entries.firstOrNull { it.name == raw } ?: BUILTIN
    }
}

enum class BuiltinCardTarget(val labelBn: String) {
    PRAYER_TIMES("নামাজের সময়"),
    QIBLA("কিবলার দিক"),
    TASBIH("তাসবিহ"),
    PROGRESS("পড়ার অগ্রগতি"),
    HIJRI_CALENDAR("হিজরি ক্যালেন্ডার"),
    RAMADAN("রমজান"),
    DUA_ZIKR("দোয়া ও যিকির"),
    QUIZ("ইসলামিক কুইজ"),
    ASMAUL_HUSNA("আসমাউল হুসনা"),
    WORD_BY_WORD("শব্দে শব্দে অর্থ"),
    TAJWEED("তাজবিদ রঙিন পাঠ"),
    TAFSIR("তাফসীর"),
    SURAH_TAB("সূরা ট্যাব"),
    PARA_TAB("পারা ট্যাব"),
    BOOKMARKS("বুকমার্ক"),
    DOWNLOADS("অফলাইন অডিও"),
    SETTINGS("সেটিংস");

    companion object {
        fun fromRaw(raw: String): BuiltinCardTarget? =
            entries.firstOrNull { it.name == raw }
    }
}

val HOME_ICON_KEYS = listOf(
    "prayer_time" to "নামাজ",
    "qibla" to "কিবলা",
    "tasbih" to "তাসবিহ",
    "progress" to "অগ্রগতি",
    "tafsir" to "তাফসীর",
    "sura" to "সূরা",
    "para" to "পারা",
    "hifz" to "হিফজ",
    "reminder" to "রিমাইন্ডার",
    "bookmark" to "বুকমার্ক",
    "audio" to "অডিও",
    "search" to "সার্চ",
    "settings" to "সেটিংস",
    "last_read" to "শেষ পড়া",
    "admin" to "অ্যাডমিন",
    "hijri" to "হিজরি",
    "ramadan" to "রমজান",
    "dua" to "দোয়া",
    "quiz" to "কুইজ",
    "names" to "৯৯ নাম",
    "tajweed" to "তাজবিদ",
    "article" to "লেখা",
    "link" to "লিংক"
)

@Keep
@IgnoreExtraProperties
data class HomeCardItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val iconKey: String = "article",
    val iconUrl: String = "",
    val sortOrder: Int = 0,
    val enabled: Boolean = true,
    val cardType: String = HomeCardType.BUILTIN.name,
    val actionTarget: String = "",
    val pageContent: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("subtitle", subtitle)
        put("iconKey", iconKey)
        put("iconUrl", iconUrl)
        put("sortOrder", sortOrder)
        put("enabled", enabled)
        put("cardType", cardType)
        put("actionTarget", actionTarget)
        put("pageContent", pageContent)
    }

    companion object {
        fun listToJson(list: List<HomeCardItem>): String = JSONArray().apply {
            list.forEach { put(it.toJsonObject()) }
        }.toString()

        fun listFromJson(raw: String): List<HomeCardItem> = try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        HomeCardItem(
                            id = o.optString("id", "card_$i"),
                            title = o.optString("title", ""),
                            subtitle = o.optString("subtitle", ""),
                            iconKey = o.optString("iconKey", "article"),
                            iconUrl = o.optString("iconUrl", ""),
                            sortOrder = o.optInt("sortOrder", i),
                            enabled = o.optBoolean("enabled", true),
                            cardType = o.optString("cardType", HomeCardType.BUILTIN.name),
                            actionTarget = o.optString("actionTarget", ""),
                            pageContent = o.optString("pageContent", "")
                        )
                    )
                }
            }.sortedBy { it.sortOrder }
        } catch (_: Exception) {
            emptyList()
        }

        val DEFAULT_HOME_CARDS: List<HomeCardItem> = listOf(
            HomeCardItem("def_surah", "সূরা", "১১৪টি সূরা", "sura", "", 0, true, HomeCardType.BUILTIN.name, BuiltinCardTarget.SURAH_TAB.name),
            HomeCardItem("def_para", "পারা", "৩০টি পারা", "para", "", 1, true, HomeCardType.BUILTIN.name, BuiltinCardTarget.PARA_TAB.name),
            HomeCardItem("def_prayer", "নামাজের সময়", "হানাফি", "prayer_time", "", 2, true, HomeCardType.BUILTIN.name, BuiltinCardTarget.PRAYER_TIMES.name),
            HomeCardItem("def_qibla", "কিবলা", "কম্পাস", "qibla", "", 3, true, HomeCardType.BUILTIN.name, BuiltinCardTarget.QIBLA.name),
            HomeCardItem("def_tasbih", "তাসবিহ", "গণনা", "tasbih", "", 4, true, HomeCardType.BUILTIN.name, BuiltinCardTarget.TASBIH.name),
            HomeCardItem("def_ramadan", "রমজান", "সেহরি-ইফতার", "ramadan", "", 5, true, HomeCardType.BUILTIN.name, BuiltinCardTarget.RAMADAN.name),
            HomeCardItem("def_hijri", "হিজরি", "ক্যালেন্ডার", "hijri", "", 6, true, HomeCardType.BUILTIN.name, BuiltinCardTarget.HIJRI_CALENDAR.name),
            HomeCardItem("def_tajweed", "তাজবিদ", "রঙিন পাঠ", "tajweed", "", 7, true, HomeCardType.BUILTIN.name, BuiltinCardTarget.TAJWEED.name),
            HomeCardItem("def_quiz", "কুইজ", "ইসলামিক", "quiz", "", 8, true, HomeCardType.BUILTIN.name, BuiltinCardTarget.QUIZ.name),
            HomeCardItem("def_progress", "অগ্রগতি", "ও খতম", "progress", "", 9, true, HomeCardType.BUILTIN.name, BuiltinCardTarget.PROGRESS.name),
            HomeCardItem("def_bookmark", "বুকমার্ক", "সংরক্ষিত", "bookmark", "", 10, true, HomeCardType.BUILTIN.name, BuiltinCardTarget.BOOKMARKS.name),
            HomeCardItem("def_audio", "অফলাইন অডিও", "ডাউনলোড", "audio", "", 11, true, HomeCardType.BUILTIN.name, BuiltinCardTarget.DOWNLOADS.name),
            HomeCardItem("def_settings", "সেটিংস", "রিমাইন্ডার", "settings", "", 12, true, HomeCardType.BUILTIN.name, BuiltinCardTarget.SETTINGS.name)
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CloudDuaItem(
    @DocumentId val id: String = "",
    val category: String = "সাধারণ",
    val title: String = "",
    val arabic: String = "",
    val transliteration: String = "",
    val translationBn: String = "",
    val reference: String = "",
    val active: Boolean = true,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("category", category)
        put("title", title)
        put("arabic", arabic)
        put("transliteration", transliteration)
        put("translationBn", translationBn)
        put("reference", reference)
        put("active", active)
        put("sortOrder", sortOrder)
    }

    companion object {
        fun listToJson(list: List<CloudDuaItem>): String = JSONArray().apply {
            list.forEach { put(it.toJsonObject()) }
        }.toString()

        fun listFromJson(raw: String): List<CloudDuaItem> = try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        CloudDuaItem(
                            id = o.optString("id", "dua_$i"),
                            category = o.optString("category", "সাধারণ"),
                            title = o.optString("title", ""),
                            arabic = o.optString("arabic", ""),
                            transliteration = o.optString("transliteration", ""),
                            translationBn = o.optString("translationBn", ""),
                            reference = o.optString("reference", ""),
                            active = o.optBoolean("active", true),
                            sortOrder = o.optInt("sortOrder", i)
                        )
                    )
                }
            }.sortedBy { it.sortOrder }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

@Keep
@IgnoreExtraProperties
data class QuizQuestionItem(
    @DocumentId val id: String = "",
    val category: String = "সাধারণ",
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = "",
    val reference: String = "",
    val active: Boolean = true,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("category", category)
        put("question", question)
        put("options", JSONArray().apply { options.forEach { put(it) } })
        put("correctIndex", correctIndex)
        put("explanation", explanation)
        put("reference", reference)
        put("active", active)
        put("sortOrder", sortOrder)
    }

    companion object {
        fun listToJson(list: List<QuizQuestionItem>): String = JSONArray().apply {
            list.forEach { put(it.toJsonObject()) }
        }.toString()

        fun listFromJson(raw: String): List<QuizQuestionItem> = try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val optsArr = o.optJSONArray("options") ?: JSONArray()
                    val opts = buildList {
                        for (j in 0 until optsArr.length()) add(optsArr.optString(j, ""))
                    }.filter { it.isNotBlank() }
                    if (opts.size < 2) continue
                    add(
                        QuizQuestionItem(
                            id = o.optString("id", "quiz_$i"),
                            category = o.optString("category", "সাধারণ"),
                            question = o.optString("question", ""),
                            options = opts,
                            correctIndex = o.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
                            explanation = o.optString("explanation", ""),
                            reference = o.optString("reference", ""),
                            active = o.optBoolean("active", true),
                            sortOrder = o.optInt("sortOrder", i)
                        )
                    )
                }
            }.sortedBy { it.sortOrder }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AppReleaseInfoConfig(
    val shareUrl: String = "",
    val shareMessage: String = "",
    val updateEnabled: Boolean = false,
    val latestVersionCode: Int = 1,
    val latestVersionName: String = "1.0",
    val updateMessage: String = "",
    val downloadUrl: String = "",
    val contactEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toJsonString(): String = JSONObject().apply {
        put("shareUrl", shareUrl)
        put("shareMessage", shareMessage)
        put("updateEnabled", updateEnabled)
        put("latestVersionCode", latestVersionCode)
        put("latestVersionName", latestVersionName)
        put("updateMessage", updateMessage)
        put("downloadUrl", downloadUrl)
        put("contactEmail", contactEmail)
    }.toString()

    companion object {
        fun isValidOptionalEmail(raw: String): Boolean {
            val clean = raw.trim()
            return clean.isEmpty() || (clean.length <= 120 && clean.matches(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")))
        }

        fun fromJsonString(raw: String): AppReleaseInfoConfig? = try {
            val o = JSONObject(raw)
            AppReleaseInfoConfig(
                shareUrl = o.optString("shareUrl", ""),
                shareMessage = o.optString("shareMessage", ""),
                updateEnabled = o.optBoolean("updateEnabled", false),
                latestVersionCode = o.optInt("latestVersionCode", 1).coerceAtLeast(1),
                latestVersionName = o.optString("latestVersionName", "1.0"),
                updateMessage = o.optString("updateMessage", ""),
                downloadUrl = o.optString("downloadUrl", ""),
                contactEmail = o.optString("contactEmail", "")
            )
        } catch (_: Exception) {
            null
        }
    }
}

enum class FeedbackCategory(val labelBn: String) {
    BUG("ভুল বা সমস্যা"),
    SUGGESTION("পরামর্শ"),
    OTHER("অন্যান্য");

    companion object {
        fun fromRaw(raw: String): FeedbackCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class FeedbackMessageItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = FeedbackCategory.SUGGESTION.name,
    val subject: String = "",
    val message: String = "",
    val appVersionCode: Int = 1,
    val appVersionName: String = "1.0",
    @ServerTimestamp val createdAt: Timestamp? = null
)

