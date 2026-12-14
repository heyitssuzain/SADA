package com.sada.audio.content

import com.sada.audio.data.remote.innertube.SearchRanking
import com.sada.audio.domain.model.Track

/** A discovery query and the language whose provider surface it should use. */
enum class DiscoveryLanguage(val code: String) {
    ARABIC("ar"),
    URDU("ur"),
    HINDI("hi"),
    ENGLISH("en"),
    ROMAN_URDU("ur")
}

data class DiscoveryQuery(
    val text: String,
    val language: DiscoveryLanguage
)

/**
 * The twelve discovery lanes requested by the product brief. A lane is a *search intent*,
 * not a registry status and not a playable category. Every lane maps onto one of the eight
 * reviewed content categories, so the gateway and catalog do not need new approval rules.
 *
 * Nasheed is split by language, while bayan, lectures, podcasts and tafsir all map to the
 * existing LECTURE category (tafsir may also carry QURAN metadata in the registry).
 */
enum class DiscoveryLane(
    val key: String,
    val label: String,
    val category: ContentCategory,
    val language: DiscoveryLanguage,
    val queries: List<DiscoveryQuery>
) {
    NAAT(
        "NAAT", "Naat", ContentCategory.NAAT, DiscoveryLanguage.URDU,
        listOf(
            DiscoveryQuery("best naat sharif", DiscoveryLanguage.URDU),
            DiscoveryQuery("naat e mustafa", DiscoveryLanguage.URDU),
            DiscoveryQuery("naat sharif roman urdu", DiscoveryLanguage.ROMAN_URDU),
            DiscoveryQuery("نعت شریف", DiscoveryLanguage.URDU)
        )
    ),
    NASHEED_ARABIC(
        "NASHEED_ARABIC", "Arabic Nasheed", ContentCategory.NASHEED, DiscoveryLanguage.ARABIC,
        listOf(
            DiscoveryQuery("arabic nasheed", DiscoveryLanguage.ARABIC),
            DiscoveryQuery("أناشيد إسلامية", DiscoveryLanguage.ARABIC),
            DiscoveryQuery("nasheed without music arabic", DiscoveryLanguage.ENGLISH)
        )
    ),
    NASHEED_URDU(
        "NASHEED_URDU", "Urdu Nasheed", ContentCategory.NASHEED, DiscoveryLanguage.URDU,
        listOf(
            DiscoveryQuery("urdu nasheed", DiscoveryLanguage.URDU),
            DiscoveryQuery("islamic nasheed urdu", DiscoveryLanguage.URDU),
            DiscoveryQuery("urdu nasheed no music", DiscoveryLanguage.ROMAN_URDU)
        )
    ),
    MANQABAT(
        "MANQABAT", "Manqabat", ContentCategory.MANQABAT, DiscoveryLanguage.URDU,
        listOf(
            DiscoveryQuery("manqabat", DiscoveryLanguage.URDU),
            DiscoveryQuery("manqabat e sahaba", DiscoveryLanguage.URDU),
            DiscoveryQuery("منقبت", DiscoveryLanguage.URDU)
        )
    ),
    HAMD(
        "HAMD", "Hamd", ContentCategory.HAMD, DiscoveryLanguage.URDU,
        listOf(
            DiscoveryQuery("hamd o sana", DiscoveryLanguage.URDU),
            DiscoveryQuery("hamd allah", DiscoveryLanguage.ROMAN_URDU),
            DiscoveryQuery("حمد", DiscoveryLanguage.URDU),
            DiscoveryQuery("arabic hamd", DiscoveryLanguage.ARABIC)
        )
    ),
    QURAN(
        "QURAN", "Quran Recitation", ContentCategory.QURAN, DiscoveryLanguage.ARABIC,
        listOf(
            DiscoveryQuery("quran recitation", DiscoveryLanguage.ARABIC),
            DiscoveryQuery("surah ar rahman recitation", DiscoveryLanguage.ARABIC),
            DiscoveryQuery("quran tilawat", DiscoveryLanguage.URDU),
            DiscoveryQuery("القرآن الكريم تلاوة", DiscoveryLanguage.ARABIC)
        )
    ),
    DUROOD(
        "DUROOD", "Durood & Salam", ContentCategory.DUROOD, DiscoveryLanguage.URDU,
        listOf(
            DiscoveryQuery("durood sharif", DiscoveryLanguage.URDU),
            DiscoveryQuery("darood e ibrahim", DiscoveryLanguage.ROMAN_URDU),
            DiscoveryQuery("salawat", DiscoveryLanguage.ARABIC),
            DiscoveryQuery("درود شریف", DiscoveryLanguage.URDU)
        )
    ),
    BAYAN(
        "BAYAN", "Islamic Bayan", ContentCategory.LECTURE, DiscoveryLanguage.URDU,
        listOf(
            DiscoveryQuery("islamic bayan", DiscoveryLanguage.URDU),
            DiscoveryQuery("bayan in urdu", DiscoveryLanguage.URDU),
            DiscoveryQuery("islamic bayan hindi", DiscoveryLanguage.HINDI)
        )
    ),
    LECTURE(
        "LECTURE", "Islamic Lectures", ContentCategory.LECTURE, DiscoveryLanguage.ENGLISH,
        listOf(
            DiscoveryQuery("islamic lecture", DiscoveryLanguage.ENGLISH),
            DiscoveryQuery("islamic reminder lecture", DiscoveryLanguage.ENGLISH),
            DiscoveryQuery("islamic lecture hindi", DiscoveryLanguage.HINDI)
        )
    ),
    PODCAST(
        "PODCAST", "Islamic Podcasts", ContentCategory.LECTURE, DiscoveryLanguage.ENGLISH,
        listOf(
            DiscoveryQuery("islamic podcast", DiscoveryLanguage.ENGLISH),
            DiscoveryQuery("muslim podcast", DiscoveryLanguage.ENGLISH),
            DiscoveryQuery("islamic podcast urdu", DiscoveryLanguage.URDU)
        )
    ),
    DUA(
        "DUA", "Duas", ContentCategory.DUA, DiscoveryLanguage.ARABIC,
        listOf(
            DiscoveryQuery("dua qunoot", DiscoveryLanguage.ARABIC),
            DiscoveryQuery("islamic dua", DiscoveryLanguage.ENGLISH),
            DiscoveryQuery("dua in urdu", DiscoveryLanguage.URDU),
            DiscoveryQuery("دعاء", DiscoveryLanguage.ARABIC)
        )
    ),
    TAFSIR(
        "TAFSIR", "Tafsir & Quran Lessons", ContentCategory.QURAN, DiscoveryLanguage.ENGLISH,
        listOf(
            DiscoveryQuery("quran tafsir lesson", DiscoveryLanguage.ENGLISH),
            DiscoveryQuery("tafsir urdu", DiscoveryLanguage.URDU),
            DiscoveryQuery("tafsir arabic", DiscoveryLanguage.ARABIC),
            DiscoveryQuery("quran lesson hindi", DiscoveryLanguage.HINDI)
        )
    );

    companion object {
        fun fromKey(key: String?): DiscoveryLane? =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) }

        /** Lanes that feed one reviewed category, used by category-specific search. */
        fun forCategory(category: ContentCategory): List<DiscoveryLane> =
            entries.filter { it.category == category }
    }
}

/** Provider page shape used by the discovery engine and its JVM tests. */
interface DiscoverySource {
    suspend fun page(
        query: String,
        continuation: String? = null,
        languageCode: String = "en"
    ): Result<InnerTubeSearchPage>
}

/** The tiny value object the repository needs, kept free of Android/OkHttp types. */
data class InnerTubeSearchPage(
    val tracks: List<Track>,
    val continuation: String? = null
)

/**
 * Merges pages from several queries into one ranked list.
 *
 * Deduplication is by exact provider video ID. A result that appears in more than one query
 * keeps its best (earliest) rank; nothing is invented and no title matching can create an ID.
 */
object DiscoveryMerge {

    fun merge(pages: List<List<Track>>): List<Track> {
        if (pages.isEmpty()) return emptyList()
        val best = LinkedHashMap<String, RankedTrack>()
        pages.forEachIndexed { queryIndex, tracks ->
            tracks.forEachIndexed { position, raw ->
                val track = DiscoveryNormalizer.normalize(raw)
                if (track.id.isBlank()) return@forEachIndexed
                val score = (pages.size - queryIndex) * 1_000 + (1_000 - position.coerceAtMost(999))
                val existing = best[track.id]
                if (existing == null || score > existing.score) {
                    best[track.id] = RankedTrack(track, score)
                }
            }
        }
        return best.values
            .sortedByDescending { it.score }
            .map { it.track }
    }

    private data class RankedTrack(val track: Track, val score: Int)
}

object DiscoveryNormalizer {

    fun normalize(track: Track): Track = track.copy(
        title = track.title
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(220)
            .ifBlank { "Untitled recording" },
        artist = track.artist
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(160)
            .ifBlank { "Unknown channel" },
        channel = track.channel
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.take(160)
            ?.takeIf { it.isNotEmpty() },
        description = track.description
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.take(500)
            ?.takeIf { it.isNotEmpty() },
        language = track.language?.trim()?.lowercase()?.take(12)?.takeIf { it.isNotEmpty() }
    )
}

/** Opaque per-query continuation tokens for a multi-query page. */
data class DiscoveryCursor(val tokens: Map<String, String>) {
    val hasMore: Boolean get() = tokens.isNotEmpty()
}

data class DiscoveryPage(
    val tracks: List<Track>,
    val cursor: DiscoveryCursor?,
    val queries: List<DiscoveryQuery>,
    val failedQueries: List<String> = emptyList()
) {
    val isEmpty: Boolean get() = tracks.isEmpty()
}

/**
 * Runs a bounded set of queries and merges the pages. Queries are sequential on purpose:
 * a burst of parallel requests is conspicuous to the provider and can trigger rate limits.
 */
class DiscoveryEngine(
    private val source: DiscoverySource,
    private val maxQueriesPerPage: Int = 3
) {

    suspend fun discover(
        queries: List<DiscoveryQuery>,
        cursor: DiscoveryCursor? = null
    ): DiscoveryPage {
        val selected = queries
            .filter { it.text.isNotBlank() }
            .distinctBy { it.text.lowercase() }
            .take(maxQueriesPerPage.coerceIn(1, 6))
        if (selected.isEmpty()) {
            return DiscoveryPage(emptyList(), null, emptyList())
        }

        val pages = mutableListOf<List<Track>>()
        val nextTokens = mutableMapOf<String, String>()
        val failed = mutableListOf<String>()

        for (query in selected) {
            val result = source.page(
                query = query.text,
                continuation = cursor?.tokens?.get(query.text),
                languageCode = query.language.code
            )
            result.fold(
                onSuccess = { page ->
                    pages += SearchRanking.rank(query.text, page.tracks)
                    page.continuation?.takeIf { it.isNotBlank() }?.let {
                        nextTokens[query.text] = it
                    }
                },
                onFailure = { failed += query.text }
            )
        }

        return DiscoveryPage(
            tracks = DiscoveryMerge.merge(pages),
            cursor = nextTokens.takeIf { it.isNotEmpty() }?.let(::DiscoveryCursor),
            queries = selected,
            failedQueries = failed
        )
    }
}

/** Local catalog sections that make discovery feel populated without inventing recordings. */
object CatalogDiscovery {

    fun recentlyAdded(
        records: List<VerifiedRecording>,
        limit: Int = 12
    ): List<VerifiedRecording> = records
        .filter { it.status == VerificationStatus.APPROVED }
        .sortedWith(compareByDescending<VerifiedRecording> { it.reviewedAtEpochMs }.thenBy { it.title })
        .take(limit)

    fun byLanguage(
        records: List<VerifiedRecording>,
        language: String,
        limit: Int = 12
    ): List<VerifiedRecording> = records
        .filter {
            it.status == VerificationStatus.APPROVED &&
                it.language.equals(language, ignoreCase = true)
        }
        .sortedByDescending { it.reviewedAtEpochMs }
        .take(limit)

    fun popularCreators(
        records: List<VerifiedRecording>,
        limit: Int = 10
    ): List<Pair<String, Int>> = records
        .filter { it.status == VerificationStatus.APPROVED }
        .groupingBy { it.creator }
        .eachCount()
        .toList()
        .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
        .take(limit)

    /**
     * Local history first (a truthful "because you listened"), then the newest reviews.
     * Never uses a global popularity claim that the app cannot substantiate.
     */
    fun trending(
        records: List<VerifiedRecording>,
        recentlyPlayedIds: List<String>,
        limit: Int = 12
    ): List<VerifiedRecording> {
        val approved = records.filter { it.status == VerificationStatus.APPROVED }
        val byId = approved.associateBy { it.recordingId }
        val fromHistory = recentlyPlayedIds.mapNotNull { byId[it] }
        val rest = approved.sortedByDescending { it.reviewedAtEpochMs }
        return (fromHistory + rest)
            .distinctBy { it.recordingId }
            .take(limit)
    }
}
