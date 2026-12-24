package com.example.data.model

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val nameAr: String,
    val nameBn: String,
    val nameEn: String = "",
    val revelationType: String = "",
    val totalAyahs: Int = 0,
    val audioUrl: String? = null
)

@Entity(
    tableName = "ayahs",
    primaryKeys = ["surahNumber", "ayahNumber"],
    indices = [Index(value = ["surahNumber"])]
)
data class AyahEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val textAr: String,
    val textBn: String,
    val audioUrl: String? = null
)

@Entity(
    tableName = "local_bookmarks",
    indices = [Index(value = ["updatedAtMillis"])]
)
data class LocalBookmarkEntity(
    @PrimaryKey val id: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameBn: String,
    val surahNameAr: String,
    val note: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloaded_surahs")
data class DownloadedSurahEntity(
    @PrimaryKey val surahNumber: Int,
    val surahNameBn: String,
    val surahNameAr: String,
    val localFilePath: String,
    val isAyahBased: Boolean = false,
    val ayahCount: Int = 0,
    val sizeBytes: Long = 0L,
    val downloadedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "juz_ayahs",
    primaryKeys = ["juzNumber", "orderIndex"],
    indices = [Index(value = ["juzNumber"])]
)
data class JuzAyahEntity(
    val juzNumber: Int,
    val orderIndex: Int,
    val surahNumber: Int,
    val surahNameAr: String,
    val surahNameBn: String,
    val surahNameEn: String,
    val ayahNumber: Int,
    val textAr: String,
    val textBn: String,
    val audioUrl: String? = null
)

@Entity(
    tableName = "read_ayah_progress",
    primaryKeys = ["surahNumber", "ayahNumber"]
)
data class ReadAyahProgressEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val readAtMillis: Long = System.currentTimeMillis()
)

@Keep
@IgnoreExtraProperties
data class BookmarkItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val surahNumber: Int = 1,
    val ayahNumber: Int = 1,
    val surahNameBn: String = "",
    val surahNameAr: String = "",
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReadingStateDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val surahNumber: Int = 1,
    val ayahNumber: Int = 1,
    val surahNameBn: String = "",
    val surahNameAr: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class LastReadPosition(
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameBn: String,
    val surahNameAr: String,
    val updatedAtMillis: Long = 0L
)

data class DisplayBookmark(
    val id: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameBn: String,
    val surahNameAr: String,
    val note: String?,
    val updatedAtMillis: Long,
    val isSynced: Boolean
)

fun bookmarkDocId(surahNumber: Int, ayahNumber: Int): String = "s${surahNumber}_a${ayahNumber}"

fun toBengaliDigits(value: Int): String = toBengaliDigits(value.toString())

fun toBengaliDigits(input: String): String {
    val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    val sb = StringBuilder(input.length)
    for (ch in input) {
        if (ch in '0'..'9') sb.append(bnDigits[ch - '0']) else sb.append(ch)
    }
    return sb.toString()
}

object AudioUrlFormatter {
    fun formatAyahUrl(pattern: String, surahNumber: Int, ayahNumber: Int): String {
        val trimmed = pattern.trim()
        if (trimmed.isEmpty()) return ""
        return trimmed
            .replace("{surah3}", surahNumber.toString().padStart(3, '0'))
            .replace("{ayah3}", ayahNumber.toString().padStart(3, '0'))
            .replace("{surah}", surahNumber.toString())
            .replace("{ayah}", ayahNumber.toString())
    }

    fun formatSurahUrl(pattern: String, surahNumber: Int): String {
        val trimmed = pattern.trim()
        if (trimmed.isEmpty()) return ""
        return trimmed
            .replace("{surah3}", surahNumber.toString().padStart(3, '0'))
            .replace("{surah}", surahNumber.toString())
    }

    fun isAyahPattern(pattern: String): Boolean =
        pattern.contains("{ayah")
}
