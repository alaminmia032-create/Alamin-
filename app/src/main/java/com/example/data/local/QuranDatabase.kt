package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AyahEntity
import com.example.data.model.DownloadedSurahEntity
import com.example.data.model.JuzAyahEntity
import com.example.data.model.LocalBookmarkEntity
import com.example.data.model.ReadAyahProgressEntity
import com.example.data.model.SurahEntity

@Database(
    entities = [
        SurahEntity::class,
        AyahEntity::class,
        LocalBookmarkEntity::class,
        DownloadedSurahEntity::class,
        JuzAyahEntity::class,
        ReadAyahProgressEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `juz_ayahs` (
                        `juzNumber` INTEGER NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        `surahNumber` INTEGER NOT NULL,
                        `surahNameAr` TEXT NOT NULL,
                        `surahNameBn` TEXT NOT NULL,
                        `surahNameEn` TEXT NOT NULL,
                        `ayahNumber` INTEGER NOT NULL,
                        `textAr` TEXT NOT NULL,
                        `textBn` TEXT NOT NULL,
                        `audioUrl` TEXT,
                        PRIMARY KEY(`juzNumber`, `orderIndex`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_juz_ayahs_juzNumber` ON `juz_ayahs` (`juzNumber`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `read_ayah_progress` (
                        `surahNumber` INTEGER NOT NULL,
                        `ayahNumber` INTEGER NOT NULL,
                        `readAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`surahNumber`, `ayahNumber`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: QuranDatabase? = null

        fun getInstance(context: Context): QuranDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuranDatabase::class.java,
                    "alamin_quran_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
