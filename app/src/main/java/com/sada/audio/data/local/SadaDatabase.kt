package com.sada.audio.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sada.audio.content.RegistryDao
import com.sada.audio.content.VerifiedRecordingEntity
import com.sada.audio.data.local.dao.DownloadDao
import com.sada.audio.data.local.dao.FavoriteDao
import com.sada.audio.data.local.dao.HistoryDao
import com.sada.audio.data.local.dao.PlaylistDao
import com.sada.audio.data.local.dao.TrackDao
import com.sada.audio.data.local.entities.DownloadEntity
import com.sada.audio.data.local.entities.FavoriteEntity
import com.sada.audio.data.local.entities.HistoryEntity
import com.sada.audio.data.local.entities.PlaylistEntity
import com.sada.audio.data.local.entities.PlaylistTrackCrossRef
import com.sada.audio.data.local.entities.TrackEntity

/**
 * Local-first store. Library data never leaves the device and there is no server copy.
 *
 * `verified_recordings` is the authoritative override registry. It is written only by the
 * bundled seed and by a signed, reviewed manifest — never by search results. Dynamic
 * discovery is filtered separately by content metadata.
 */
@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        FavoriteEntity::class,
        HistoryEntity::class,
        DownloadEntity::class,
        VerifiedRecordingEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class SadaDatabase : RoomDatabase() {

    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun historyDao(): HistoryDao
    abstract fun downloadDao(): DownloadDao
    abstract fun registryDao(): RegistryDao

    companion object {
        @Volatile
        private var instance: SadaDatabase? = null

        /**
         * Discovery metadata is persisted so a dynamically ALLOWed track can be re-authorised
         * after process death without treating its absence as approval. Existing rows keep
         * their library/download state and gain empty metadata.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tracks ADD COLUMN channel TEXT")
                db.execSQL("ALTER TABLE tracks ADD COLUMN description TEXT")
                db.execSQL("ALTER TABLE tracks ADD COLUMN language TEXT")
                db.execSQL("ALTER TABLE tracks ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN categoryMetadata TEXT")
                db.execSQL("ALTER TABLE tracks ADD COLUMN categoryKey TEXT")
                db.execSQL("ALTER TABLE tracks ADD COLUMN publishedText TEXT")
                db.execSQL("ALTER TABLE tracks ADD COLUMN viewCount INTEGER")
            }
        }

        /** Stable channel identity for follows, preference filtering and channel profiles. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tracks ADD COLUMN channelId TEXT")
            }
        }

        fun getInstance(context: Context): SadaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SadaDatabase::class.java,
                    "sada_music.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
