package com.sada.audio.content

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Serializable
data class RegistryAssetDto(
    val schemaVersion: Int = 1,
    val catalogVersion: Int = 1,
    val policyVersion: Int = 1,
    val issuedAt: String = "",
    val entries: List<RegistryEntryDto> = emptyList()
)

@Serializable
data class RegistryEntryDto(
    val recordingId: String = "",
    val provider: String = "YOUTUBE",
    val title: String = "",
    val titleArabic: String? = null,
    val creator: String = "",
    val category: String = "",
    val language: String = "en",
    val durationSeconds: Long = 0,
    val channel: String? = null,
    val status: String = "PENDING",
    val offlinePermission: String = "NOT_PERMITTED",
    val reviewNote: String = "",
    val reviewedAt: String = "",
    val policyVersion: Int = 0,
    @SerialName("distribution") val ignoredDistribution: String? = null
)

data class MappedRegistry(
    val entries: List<VerifiedRecording>,
    val rejectedCount: Int
)

/**
 * Validates the bundled or signed registry before anything is written to Room.
 *
 * These rules are intentionally conservative: a malformed entry is dropped rather than
 * guessed at, and an "APPROVED" entry without a written review note and review date is
 * demoted to PENDING. That makes a careless manifest edit fail closed.
 */
object RegistryMapper {

    private val idPattern = Regex("^[A-Za-z0-9_-]{6,20}$")

    fun map(asset: RegistryAssetDto): MappedRegistry {
        val catalogVersion = asset.catalogVersion.coerceAtLeast(1)
        val assetPolicy = asset.policyVersion.coerceAtLeast(1)
        val seen = mutableSetOf<String>()
        var rejected = 0
        val mapped = mutableListOf<VerifiedRecording>()

        for (dto in asset.entries) {
            val entry = mapEntry(dto, catalogVersion, assetPolicy)
            if (entry == null || !seen.add(entry.recordingId)) {
                rejected++
                continue
            }
            mapped += entry
        }
        return MappedRegistry(mapped, rejected)
    }

    private fun mapEntry(
        dto: RegistryEntryDto,
        catalogVersion: Int,
        assetPolicy: Int
    ): VerifiedRecording? {
        val id = dto.recordingId.trim()
        if (!idPattern.matches(id)) return null

        val provider = ProviderIdentity.fromKey(dto.provider) ?: return null
        val category = ContentCategory.fromKey(dto.category) ?: return null
        val title = dto.title.trim().take(180)
        val creator = dto.creator.trim().take(120)
        if (title.isEmpty() || creator.isEmpty()) return null

        val parsedStatus = VerificationStatus.fromKey(dto.status) ?: return null
        val reviewedAt = parseDate(dto.reviewedAt)
        val reviewNote = dto.reviewNote.trim().take(500)

        // Approval must be an explicit, documented human decision.
        val status = if (
            parsedStatus == VerificationStatus.APPROVED &&
            (reviewNote.length < 8 || reviewedAt <= 0L)
        ) {
            VerificationStatus.PENDING
        } else {
            parsedStatus
        }

        return VerifiedRecording(
            recordingId = id,
            provider = provider,
            title = title,
            titleArabic = dto.titleArabic?.trim()?.take(180)?.takeIf { it.isNotEmpty() },
            creator = creator,
            category = category,
            language = dto.language.trim().lowercase().take(12).ifBlank { "en" },
            durationSeconds = dto.durationSeconds.coerceIn(0L, 86_400L),
            channel = dto.channel?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
            status = status,
            offlinePermission = OfflinePermission.fromKey(dto.offlinePermission),
            reviewNote = reviewNote,
            reviewedAtEpochMs = reviewedAt,
            policyVersion = if (dto.policyVersion > 0) dto.policyVersion else assetPolicy,
            catalogVersion = catalogVersion
        )
    }

    fun parseDate(raw: String?): Long {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return 0L
        return runCatching { Instant.parse(value).toEpochMilli() }
            .getOrElse {
                runCatching {
                    LocalDate.parse(value).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                }.getOrDefault(0L)
            }
    }
}
