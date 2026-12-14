package com.sada.audio.content

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "verified_recordings")
data class VerifiedRecordingEntity(
    @PrimaryKey val recordingId: String,
    val provider: String,
    val title: String,
    val titleArabic: String?,
    val creator: String,
    val category: String,
    val language: String,
    val durationSeconds: Long,
    val channel: String?,
    val status: String,
    val offlinePermission: String,
    val reviewNote: String,
    val reviewedAtEpochMs: Long,
    val policyVersion: Int,
    val catalogVersion: Int
) {
    fun toDomain(): VerifiedRecording? {
        val provider = ProviderIdentity.fromKey(provider) ?: return null
        val category = ContentCategory.fromKey(category) ?: return null
        val status = VerificationStatus.fromKey(status) ?: return null
        return VerifiedRecording(
            recordingId = recordingId,
            provider = provider,
            title = title,
            titleArabic = titleArabic,
            creator = creator,
            category = category,
            language = language,
            durationSeconds = durationSeconds,
            channel = channel,
            status = status,
            offlinePermission = OfflinePermission.fromKey(offlinePermission),
            reviewNote = reviewNote,
            reviewedAtEpochMs = reviewedAtEpochMs,
            policyVersion = policyVersion,
            catalogVersion = catalogVersion
        )
    }

    companion object {
        fun fromDomain(record: VerifiedRecording): VerifiedRecordingEntity = VerifiedRecordingEntity(
            recordingId = record.recordingId,
            provider = record.provider.key,
            title = record.title,
            titleArabic = record.titleArabic,
            creator = record.creator,
            category = record.category.key,
            language = record.language,
            durationSeconds = record.durationSeconds,
            channel = record.channel,
            status = record.status.name,
            offlinePermission = record.offlinePermission.name,
            reviewNote = record.reviewNote,
            reviewedAtEpochMs = record.reviewedAtEpochMs,
            policyVersion = record.policyVersion,
            catalogVersion = record.catalogVersion
        )
    }
}

@Dao
interface RegistryDao {

    @Query("SELECT * FROM verified_recordings ORDER BY category ASC, title ASC")
    fun observeAll(): Flow<List<VerifiedRecordingEntity>>

    @Query("SELECT * FROM verified_recordings WHERE recordingId = :id LIMIT 1")
    suspend fun find(id: String): VerifiedRecordingEntity?

    @Query("SELECT * FROM verified_recordings WHERE recordingId IN (:ids)")
    suspend fun findMany(ids: List<String>): List<VerifiedRecordingEntity>

    @Query("SELECT COUNT(*) FROM verified_recordings")
    suspend fun count(): Int

    @Query("SELECT MAX(catalogVersion) FROM verified_recordings")
    suspend fun maxCatalogVersion(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<VerifiedRecordingEntity>)
}
