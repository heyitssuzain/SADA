package com.sada.audio.content

import com.sada.audio.data.remote.innertube.InnerTubeApiClient
import com.sada.audio.domain.model.Track

/**
 * Search and browse built on the existing discovery client, wrapped by the content gateway.
 *
 * Suggestions still come straight from the existing suggestion endpoint (they are only text).
 * Every result that carries audio is evaluated by [IslamicContentGateway] before it can appear
 * as playable.
 */
class SadaSearchRepository(
    private val innerTube: InnerTubeApiClient,
    private val gateway: IslamicContentGateway,
    private val registry: RegistryRepository
) {

    data class Result(
        val query: String,
        val category: ContentCategory?,
        val local: List<Track>,
        val approved: List<Track>,
        val candidates: List<IslamicContentGateway.Candidate>,
        val blockedCount: Int,
        val offlineOnly: Boolean = false,
        val error: String? = null
    ) {
        val isEmpty: Boolean
            get() = local.isEmpty() && approved.isEmpty() && candidates.isEmpty()
    }

    suspend fun suggestions(query: String): List<String> =
        if (query.isBlank()) emptyList() else innerTube.getSuggestions(query.trim())

    /** Instant local matching against the verified registry. Works with no network. */
    fun local(query: String, category: ContentCategory?): List<Track> {
        val needle = query.trim().lowercase()
        return registry.approved(category)
            .filter { record ->
                needle.isEmpty() ||
                    record.title.lowercase().contains(needle) ||
                    record.creator.lowercase().contains(needle) ||
                    record.category.label.lowercase().contains(needle) ||
                    record.titleArabic?.contains(query.trim()) == true
            }
            .map(registry::toTrack)
    }

    suspend fun search(query: String, category: ContentCategory? = null): Result {
        val clean = query.trim()
        val local = local(clean, category)
        if (clean.isEmpty() && category == null) {
            return Result(clean, null, local = emptyList(), approved = emptyList(), candidates = emptyList(), blockedCount = 0)
        }

        val intent = when {
            category == null -> clean
            clean.isEmpty() -> category.searchIntent
            else -> "$clean ${category.searchIntent}"
        }

        return innerTube.search(intent).fold(
            onSuccess = { discovered ->
                val evaluation = gateway.evaluate(discovered)
                val merged = (local + evaluation.approved)
                    .distinctBy { it.id }
                    .filter { category == null || gateway.categoryOf(it.id) == category }
                Result(
                    query = clean,
                    category = category,
                    local = local,
                    approved = merged,
                    candidates = evaluation.candidates.filter {
                        category == null || it.classification.category == category
                    },
                    blockedCount = evaluation.blocked.size
                )
            },
            onFailure = { error ->
                Result(
                    query = clean,
                    category = category,
                    local = local,
                    approved = emptyList(),
                    candidates = emptyList(),
                    blockedCount = 0,
                    offlineOnly = local.isNotEmpty(),
                    error = if (local.isEmpty()) {
                        "Could not reach the provider. Check your connection and try again."
                    } else {
                        null
                    }
                )
            }
        )
    }

    suspend fun featured(category: ContentCategory, limit: Int = 6): List<Track> =
        registry.tracksFor(category).take(limit)
}
