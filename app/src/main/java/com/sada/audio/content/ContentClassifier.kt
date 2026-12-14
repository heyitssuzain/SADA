package com.sada.audio.content

import com.sada.audio.domain.model.Track
import java.text.Normalizer
import java.util.Locale

/**
 * Metadata-based Islamic audio filter.
 *
 * The outcome is deliberately three-way:
 *  - [Decision.ALLOW]: a strong title/category-level Islamic signal with no unrelated-content
 *    conflict. These results are immediately playable.
 *  - [Decision.REVIEW]: plausible but weak, description-only, channel-only or conflicting
 *    metadata. Never enters the playback queue.
 *  - [Decision.BLOCK]: clearly unrelated mainstream music or another prohibited/unrelated
 *    topic. Never enters the playback queue.
 *
 * This is a best-effort metadata filter, not a religious ruling or a rights clearance. It never
 * invents provider identity and it never substitutes one video for another.
 */
object ContentClassifier {

    enum class Decision {
        ALLOW,
        REVIEW,
        BLOCK
    }

    /** Kept for the existing UI vocabulary; [Result.decision] is the authoritative outcome. */
    enum class Confidence {
        HIGH_CONFIDENCE_CANDIDATE,
        NEEDS_REVIEW,
        REJECTED
    }

    data class Result(
        val category: ContentCategory,
        val score: Int,
        val confidence: Confidence = Confidence.NEEDS_REVIEW,
        val signals: List<String> = emptyList(),
        val decision: Decision = Decision.REVIEW
    )

    data class Assessment(
        val category: ContentCategory?,
        val score: Int,
        val confidence: Confidence,
        val decision: Decision,
        val signals: List<String>,
        val positiveScore: Int = 0,
        val negativeScore: Int = 0
    )

    private data class Rule(
        val category: ContentCategory,
        val strong: List<String>,
        val weak: List<String>
    )

    private val rules = listOf(
        Rule(
            ContentCategory.QURAN,
            strong = listOf(
                "quran", "qur'an", "quraan", "koran", "quran recitation",
                "quran recitation", "quran tilawat", "tilawat", "tilawah", "tajweed",
                "surah", "surat", "sura", "juz", "ayatul kursi", "ayat al kursi",
                "al-fatihah", "al fatihah", "ar-rahman", "ar rahman", "al-mulk",
                "yaseen", "yasin", "al-kahf", "al ikhlas", "al-falaq", "an-nas",
                "qirat", "qari", "القرآن", "قرآن", "سورة", "تلاوة", "تلاوت", "تجوید", "قاری"
            ),
            weak = listOf(
                "recitation", "recited", "reciter", "arabic text", "translation",
                "tilawat e quran", "quran kareem"
            )
        ),
        Rule(
            ContentCategory.NAAT,
            strong = listOf(
                "naat", "na'at", "naat sharif", "naat-e-sharif", "naat e sharif",
                "natiya", "natiya kalam", "kalam", "kalam e mustafa",
                "نعت", "نعت شریف", "نعتِ شریف", "نعت مصطفی"
            ),
            weak = listOf(
                "mustafa", "rasool", "rasul", "nabi", "madina", "taiba",
                "sallallahu", "sarkar", "aqa", "aaqa", "muhammad", "mahboob"
            )
        ),
        Rule(
            ContentCategory.NASHEED,
            strong = listOf(
                "nasheed", "nashid", "nasheeds", "anasheed", "anashid",
                "islamic song", "islamic nasheed", "vocal only", "no music nasheed",
                "أنشودة", "أناشيد", "نشید", "اسلامی نشید"
            ),
            weak = listOf("a cappella", "acapella", "voice only", "islamic music", "vocal")
        ),
        Rule(
            ContentCategory.MANQABAT,
            strong = listOf(
                "manqabat", "munqabat", "manqabat sharif", "qasida", "qaseeda",
                "marsiya", "marsia", "منقبت", "قصیدہ", "مرثیہ"
            ),
            weak = listOf("hussain", "hassan", "ahle bait", "ahlul bayt", "ghous", "ali")
        ),
        Rule(
            ContentCategory.HAMD,
            strong = listOf(
                "hamd", "hamd-o-sana", "hamd o sana", "hamd sharif", "munajat",
                "munajaat", "allah hoo", "allah hu", "allah ho",
                "حمد", "حمد و ثنا", "مناجات"
            ),
            weak = listOf("alhamdulillah", "praise of allah", "shukr", "subhanallah")
        ),
        Rule(
            ContentCategory.DUROOD,
            strong = listOf(
                "durood", "darood", "durud", "drood", "durood shareef",
                "darood shareef", "durood e ibrahim", "darood e ibrahimi",
                "salawat", "salawaat", "salaam", "salam",
                "درود", "درود شریف", "صلوات", "سلام"
            ),
            weak = listOf("sallallahu alaihi", "peace be upon him", "darood pak")
        ),
        Rule(
            ContentCategory.LECTURE,
            strong = listOf(
                "islamic lecture", "islamic talk", "islamic podcast", "muslim podcast",
                "bayan", "bayaan", "taqreer", "taqrir", "tagreer", "taqreer",
                "khutbah", "khutba", "seerah", "fiqh", "tafsir", "tafseer",
                "dars", "waaz", "nasihat", "nasihah", "islamic reminder",
                "islamic education", "islamic history", "islamic lesson",
                "محاضرة", "بيان", "تقریر", "خطبة", "تفسير", "وعظ", "نصیحت", "درس"
            ),
            weak = listOf(
                "lecture", "podcast", "reminder", "scholar", "sheikh", "mufti",
                "lesson", "talk", "speech", "education", "history"
            )
        ),
        Rule(
            ContentCategory.DUA,
            strong = listOf(
                "dua", "du'a", "duaa", "supplication", "qunoot", "qunut",
                "adhkar", "azkar", "zikr", "dhikr", "zikar", "witr dua",
                "دعاء", "أدعية", "دعائیں", "ذکر", "اذکار", "دعا"
            ),
            weak = listOf("ask allah", "invocation", "remembrance", "dua e")
        )
    )

    /**
     * Strong unrelated-content signals. These are checked in the title first. A title-level
     * hard signal is enough to block even when a description happens to mention Islam.
     */
    private val hardNegativeTerms = listOf(
        "bollywood", "tollywood", "lollywood", "pollywood", "film song", "movie song",
        "item song", "romantic song", "love song", "breakup song", "pop song", "pop music",
        "anime", "anime ost", "ost", "j-pop", "k-pop", "mainstream", "billboard",
        "top 40", "dj remix", "edm", "techno", "hip hop", "rap song", "rock song",
        "metal", "karaoke", "instrumental", "ringtone", "status video",
        "movie trailer", "trailer", "teaser", "gameplay", "gaming", "vlog", "unboxing", "comedy",
        "standup", "stand-up", "prank", "football", "cricket", "sports highlights",
        "match highlights", "news bulletin", "breaking news", "dua lipa",
        "t-series", "sony music", "zee music", "yrf", "dharma productions"
    )

    /** Edit/derivative markers. They conflict with a devotional title and require review. */
    private val softNegativeTerms = listOf(
        "remix", "slowed", "reverb", "bass boosted", "nightcore", "8d audio",
        "mashup", "bootleg", "cover", "cover song", "sped up", "hardstyle",
        "instrumental version", "ringtone version", "edit"
    )

    /**
     * Generic words are deliberately *not* negative on their own. A naat description may say
     * "song", "music", "audio" or "mp3" without becoming mainstream music.
     */
    private val genericAudioWords = listOf("music", "song", "audio", "mp3", "video", "official")

    private val knownIslamicPublishers = listOf(
        "mufti menk", "alafasy", "al afasy", "mishary", "abdul basit", "abdulbasit",
        "maher al muaiqly", "maher al meaqli", "farhan ali qadri", "owais raza qadri",
        "junaid jamshed", "hi-tech islamic", "hitech islamic", "voice of farhan",
        "quran central", "muslim central", "bayyinah", "yaqeen institute",
        "islamic relief", "sunnah", "tilawat", "al quran", "quran"
    )

    fun assess(track: Track, categoryHint: ContentCategory? = null): Assessment = assess(
        title = track.title,
        creator = track.artist,
        description = track.description.orEmpty(),
        channel = track.channel.orEmpty(),
        categoryHint = categoryHint,
        providerId = track.id,
        tags = track.tags,
        categoryMetadata = track.categoryMetadata.orEmpty()
    )

    fun assess(
        title: String,
        creator: String,
        description: String = "",
        channel: String = "",
        categoryHint: ContentCategory? = null,
        providerId: String? = null,
        tags: List<String> = emptyList(),
        categoryMetadata: String = ""
    ): Assessment {
        val titleText = normalize(title)
        val creatorText = normalize(creator)
        val channelText = normalize(channel)
        val descriptionText = normalize(description)
        val tagsText = normalize(tags.joinToString(" "))
        val categoryText = normalize(categoryMetadata)
        val supportText = normalize("$description $categoryMetadata ${tags.joinToString(" ")}")
        val fullText = normalize("$title $creator $description $channel $categoryMetadata ${tags.joinToString(" ")}")

        if (fullText.isBlank()) {
            return Assessment(null, 0, Confidence.REJECTED, Decision.REVIEW, emptyList())
        }

        val signals = mutableListOf<String>()
        var best: Rule? = null
        var bestPositive = 0

        for (rule in rules) {
            val titleStrong = rule.strong.count { containsTerm(titleText, it) }
            val titleWeak = rule.weak.count { containsTerm(titleText, it) }
            val supportStrong = rule.strong.count { containsTerm(supportText, it) }
            val channelStrong = rule.strong.count { containsTerm(channelText, it) }
            val base = titleStrong * 50 + titleWeak * 12 +
                supportStrong * 10 + channelStrong * 6
            val score = base + if (base > 0 && categoryHint == rule.category) 4 else 0
            if (score > bestPositive) {
                bestPositive = score
                best = rule
            }
        }

        val rule = best
            ?: return Assessment(
                category = null,
                score = 0,
                confidence = Confidence.REJECTED,
                decision = if (hasHardNegative(titleText) || hasHardNegative(supportText)) {
                    Decision.BLOCK
                } else {
                    Decision.REVIEW
                },
                signals = listOf("no-islamic-category-signal")
            )

        val category = rule.category
        val titleStrongHits = rule.strong.filter { containsTerm(titleText, it) }
        val titleWeakHits = rule.weak.filter { containsTerm(titleText, it) }
        val supportStrongHits = rule.strong.filter { containsTerm(supportText, it) }
        val channelHits = (rule.strong + rule.weak).filter { containsTerm(channelText, it) }
        val knownPublisher = knownIslamicPublishers.any {
            containsTerm(creatorText, it) || containsTerm(channelText, it)
        }

        val titlePositive = titleStrongHits.isNotEmpty()
        val titleWeakPositive = titleWeakHits.isNotEmpty()
        val supportPositive = supportStrongHits.isNotEmpty() || knownPublisher || channelHits.isNotEmpty()
        val hintMatches = categoryHint == category

        val hardTitleHits = hardNegativeTerms.filter { containsTerm(titleText, it) }
        val softTitleHits = softNegativeTerms.filter { containsTerm(titleText, it) }
        val hardSupportHits = hardNegativeTerms.filter {
            containsTerm(descriptionText, it) || containsTerm(tagsText, it) || containsTerm(categoryText, it)
        }
        val softSupportHits = softNegativeTerms.filter {
            containsTerm(descriptionText, it) || containsTerm(tagsText, it) || containsTerm(categoryText, it)
        }
        val channelNegative = hardNegativeTerms.any {
            containsTerm(creatorText, it) || containsTerm(channelText, it)
        }
        val genericAudioOnly = genericAudioWords.any { containsTerm(fullText, it) }

        val positiveScore = titleStrongHits.size * 50 + titleWeakHits.size * 12 +
            supportStrongHits.size * 10 + channelHits.size * 6 + if (hintMatches) 4 else 0
        val negativeScore = hardTitleHits.size * 70 + softTitleHits.size * 20 +
            hardSupportHits.size * 30 + softSupportHits.size * 8 + if (channelNegative) 20 else 0
        val score = (positiveScore - negativeScore).coerceIn(0, 100)

        signals += titleStrongHits.take(2)
        if (titleWeakHits.isNotEmpty()) signals += "title-weak:" + titleWeakHits.take(2).joinToString(",")
        if (supportStrongHits.isNotEmpty()) signals += "supporting-metadata"
        if (knownPublisher) signals += "known-publisher"
        if (hintMatches) signals += "category-hint"
        if (hardTitleHits.isNotEmpty()) signals += "unrelated-title:" + hardTitleHits.take(2).joinToString(",")
        if (softTitleHits.isNotEmpty()) signals += "edit-marker:" + softTitleHits.take(2).joinToString(",")
        if (hardSupportHits.isNotEmpty()) signals += "unrelated-description"
        if (genericAudioOnly) signals += "generic-audio-metadata"
        providerId?.takeIf { it.isNotBlank() }?.let { signals += "provider-id:$it" }

        val decision = when {
            // A clear title-level Islamic category is the strongest positive evidence.
            titlePositive -> {
                when {
                    hardTitleHits.isNotEmpty() -> Decision.BLOCK
                    softTitleHits.isNotEmpty() || hardSupportHits.isNotEmpty() -> Decision.REVIEW
                    channelNegative -> Decision.REVIEW
                    else -> Decision.ALLOW
                }
            }

            // Weak title signals are never enough to ALLOW, even when the channel or description
            // looks Islamic. That rule prevents a whole channel from being auto-approved.
            titleWeakPositive -> {
                when {
                    hardTitleHits.isNotEmpty() || hardSupportHits.isNotEmpty() -> Decision.BLOCK
                    else -> Decision.REVIEW
                }
            }

            // No category phrase in the title. A description/tag/channel mention is not enough
            // to pass; this is exactly the "mainstream song mentions Quran" case.
            else -> {
                when {
                    hardTitleHits.isNotEmpty() || hardSupportHits.isNotEmpty() -> Decision.BLOCK
                    softTitleHits.isNotEmpty() || softSupportHits.isNotEmpty() -> Decision.BLOCK
                    supportPositive || hintMatches || channelNegative -> Decision.REVIEW
                    else -> Decision.REVIEW
                }
            }
        }

        val confidence = when (decision) {
            Decision.ALLOW -> Confidence.HIGH_CONFIDENCE_CANDIDATE
            Decision.REVIEW -> Confidence.NEEDS_REVIEW
            Decision.BLOCK -> Confidence.REJECTED
        }

        return Assessment(
            category = category,
            score = score,
            confidence = confidence,
            decision = decision,
            signals = signals.distinct().take(8),
            positiveScore = positiveScore,
            negativeScore = negativeScore
        )
    }

    /**
     * Candidate-only compatibility view. It hides BLOCK results and results with no category,
     * but returns both ALLOW and REVIEW so callers can display the decision explicitly.
     */
    fun classify(
        title: String,
        creator: String,
        description: String = "",
        channel: String = "",
        categoryHint: ContentCategory? = null,
        providerId: String? = null,
        tags: List<String> = emptyList(),
        categoryMetadata: String = ""
    ): Result? {
        val assessment = assess(
            title = title,
            creator = creator,
            description = description,
            channel = channel,
            categoryHint = categoryHint,
            providerId = providerId,
            tags = tags,
            categoryMetadata = categoryMetadata
        )
        val category = assessment.category ?: return null
        if (assessment.decision == Decision.BLOCK) return null
        return Result(
            category = category,
            score = assessment.score,
            confidence = assessment.confidence,
            signals = assessment.signals,
            decision = assessment.decision
        )
    }

    private fun hasHardNegative(text: String): Boolean =
        hardNegativeTerms.any { containsTerm(text, it) }

    private fun containsTerm(haystack: String, rawTerm: String): Boolean {
        if (haystack.isBlank()) return false
        val term = normalize(rawTerm)
        if (term.isEmpty()) return false
        if (term.any { it in '\u0600'..'\u06FF' }) return haystack.contains(term)
        val pattern = Regex(
            "(?<![a-z0-9])" + Regex.escape(term) + "(?![a-z0-9])",
            RegexOption.IGNORE_CASE
        )
        return pattern.containsMatchIn(haystack)
    }

    internal fun normalize(value: String): String {
        val nfkc = Normalizer.normalize(value, Normalizer.Form.NFKC)
        return nfkc
            .lowercase(Locale.ROOT)
            .replace('\u2019', '\'')
            .replace('\u2018', '\'')
            .replace('\u02bc', '\'')
            .replace(Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]"), "")
            .replace("\u0640", "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ى', 'ي')
            .replace('ك', 'ک')
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}