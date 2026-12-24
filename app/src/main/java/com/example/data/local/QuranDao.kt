package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.AyahEntity
import com.example.data.model.DownloadedSurahEntity
import com.example.data.model.JuzAyahEntity
import com.example.data.model.LocalBookmarkEntity
import com.example.data.model.ReadAyahProgressEntity
import com.example.data.model.SurahEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {
    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun observeAllSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT COUNT(*) FROM surahs")
    fun observeSurahCount(): Flow<Int>

    @Query("SELECT * FROM surahs WHERE number = :surahNumber LIMIT 1")
    suspend fun getSurah(surahNumber: Int): SurahEntity?

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    fun observeAyahs(surahNumber: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getAyahs(surahNumber: Int): List<AyahEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Query("DELETE FROM ayahs")
    suspend fun clearAyahs()

    @Query("DELETE FROM surahs")
    suspend fun clearSurahs()

    @Query("SELECT * FROM local_bookmarks ORDER BY updatedAtMillis DESC")
    fun observeLocalBookmarks(): Flow<List<LocalBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocalBookmark(bookmark: LocalBookmarkEntity)

    @Query("DELETE FROM local_bookmarks WHERE id = :id")
    suspend fun deleteLocalBookmark(id: String)

    @Query("SELECT * FROM downloaded_surahs ORDER BY surahNumber ASC")
    fun observeDownloadedSurahs(): Flow<List<DownloadedSurahEntity>>

    @Query("SELECT * FROM downloaded_surahs WHERE surahNumber = :surahNumber LIMIT 1")
    suspend fun getDownloadedSurah(surahNumber: Int): DownloadedSurahEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadedSurah(download: DownloadedSurahEntity)

    @Query("DELETE FROM downloaded_surahs WHERE surahNumber = :surahNumber")
    suspend fun deleteDownloadedSurah(surahNumber: Int)

    @Query("SELECT * FROM juz_ayahs WHERE juzNumber = :juzNumber ORDER BY orderIndex ASC")
    fun observeJuzAyahs(juzNumber: Int): Flow<List<JuzAyahEntity>>

    @Query("SELECT * FROM juz_ayahs WHERE juzNumber = :juzNumber ORDER BY orderIndex ASC")
    suspend fun getJuzAyahs(juzNumber: Int): List<JuzAyahEntity>

    @Query("SELECT DISTINCT juzNumber FROM juz_ayahs ORDER BY juzNumber ASC")
    fun observeCachedJuzNumbers(): Flow<List<Int>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJuzAyahs(ayahs: List<JuzAyahEntity>)

    @Query(
        """
        SELECT a.surahNumber, a.ayahNumber, a.textBn,
               COALESCE(s.nameBn, '') AS surahNameBn,
               COALESCE(s.nameAr, '') AS surahNameAr
        FROM ayahs a
        LEFT JOIN surahs s ON s.number = a.surahNumber
        WHERE a.textBn LIKE '%' || :query || '%'
        ORDER BY a.surahNumber ASC, a.ayahNumber ASC
        LIMIT 60
        """
    )
    suspend fun searchAyahsByBengali(query: String): List<BengaliAyahSearchResult>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markAyahRead(progress: ReadAyahProgressEntity)

    @Query("SELECT COUNT(*) FROM read_ayah_progress")
    fun observeUniqueReadAyahCount(): Flow<Int>

    @Query("DELETE FROM read_ayah_progress")
    suspend fun resetKhatamProgress()
}

data class BengaliAyahSearchResult(
    val surahNumber: Int,
    val ayahNumber: Int,
    val textBn: String,
    val surahNameBn: String,
    val surahNameAr: String
)
