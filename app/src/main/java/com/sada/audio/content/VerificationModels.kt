package com.sada.audio.content

/**
 * The eight categories SADA allows. A category is metadata, never proof of permissibility:
 * playback still requires an approved entry in the verified recording registry.
 */
enum class ContentCategory(
    val key: String,
    val label: String,
    val arabicLabel: String,
    val urduLabel: String,
    val searchIntent: String
) {
    NAAT("NAAT", "Naat", "نعت", "نعت", "naat"),
    NASHEED("NASHEED", "Nasheed", "أنشودة", "نشید", "nasheed"),
    MANQABAT("MANQABAT", "Manqabat", "منقبت", "منقبت", "manqabat"),
    HAMD("HAMD", "Hamd", "حمد", "حمد", "hamd"),
    QURAN("QURAN", "Quran", "القرآن الكريم", "قرآن کریم", "quran recitation"),
    DUROOD("DUROOD", "Durood & Salam", "الصلاة والسلام", "درود و سلام", "durood sharif"),
    LECTURE("LECTURE", "Islamic Lectures", "محاضرات إسلامية", "اسلامی بیانات", "islamic lecture"),
    DUA("DUA", "Duas", "أدعية", "دعائیں", "islamic dua");

    companion object {
        fun fromKey(key: String?): ContentCategory? =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) }
    }
}

enum class VerificationStatus {
    PENDING,
    APPROVED,
    REJECTED,
    SUSPENDED;

    val isPlayable: Boolean get() = this == APPROVED

    companion object {
        fun fromKey(key: String?): VerificationStatus? =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) }
    }
}

enum class ProviderIdentity(val key: String) {
    YOUTUBE("YOUTUBE");

    companion object {
        fun fromKey(key: String?): ProviderIdentity? =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) }
    }
}

/**
 * Offline permission is granted per recording during review, never inferred from a
 * category or a provider. A stream-only recording can still be played online.
 */
enum class OfflinePermission {
    GRANTED,
    NOT_PERMITTED;

    companion object {
        fun fromKey(key: String?): OfflinePermission =
            if (key?.trim().equals("GRANTED", ignoreCase = true)) GRANTED else NOT_PERMITTED
    }
}

/** A human-reviewed recording identity. Titles alone never grant approval. */
data class VerifiedRecording(
    val recordingId: String,
    val provider: ProviderIdentity,
    val title: String,
    val titleArabic: String?,
    val creator: String,
    val category: ContentCategory,
    val language: String,
    val durationSeconds: Long,
    val channel: String?,
    val status: VerificationStatus,
    val offlinePermission: OfflinePermission,
    val reviewNote: String,
    val reviewedAtEpochMs: Long,
    val policyVersion: Int,
    val catalogVersion: Int
)
