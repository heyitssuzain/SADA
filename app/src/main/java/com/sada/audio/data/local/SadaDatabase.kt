package com.sada.audio.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
 * `verified_recordings` is the authoritative recording registry. It is written only by the
 * bundled seed and by a signed, reviewed manifest — never by search results.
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
    version = 1,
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

        fun getInstance(context: Context): SadaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SadaDatabase::class.java,
                    "sada_music.db"
                ).build().also { instance = it }
            }
    }
}
