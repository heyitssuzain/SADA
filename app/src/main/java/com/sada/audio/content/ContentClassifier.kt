package com.sada.audio.content

/**
 * Advisory classification of a *discovered* result.
 *
 * It exists only to decide whether an unregistered result is worth showing to a human as a
 * possible candidate. It can never approve anything: [IslamicContentGateway] keeps every
 * result that is not in the verified registry out of the playback pipeline, no matter how
 * many Islamic keywords its title contains.
 *
 * Confidence is about the strength of the evidence, not permission:
 *  - HIGH_CONFIDENCE_CANDIDATE: several independent signals agree (title + creator/channel or
 *    description + category hint), but the recording still needs a human registry review.
 *  - NEEDS_REVIEW: plausible devotional audio with weaker evidence.
 *  - REJECTED: irrelevant, entertainment-edit or too weak to show as a candidate.
 */
object ContentClassifier {

    enum class Confidence {
        HIGH_CONFIDENCE_CANDIDATE,
        NEEDS_REVIEW,
        REJECTED
    }

    data class Result(
        val category: ContentCategory,
        val score: Int,
        val confidence: Confidence = Confidence.NEEDS_REVIEW,
        val signals: List<String>
    )

    /** Full assessment, including a rejection that [classify] hides from candidate lists. */
    data class Assessment(
        val category: ContentCategory?,
        val score: Int,
        val confidence: Confidence,
        val signals: List<String>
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
                "quran", "qur'an", "quran recitation", "surah", "surat", "sura ",
                "tilawat", "tajweed", "juz ", "ayatul kursi", "ayat al kursi",
                "al-fatihah", "al fatihah", "ar-rahman", "al-mulk", "yaseen", "yasin",
                "al-kahf", "al ikhlas", "al-falaq", "an-nas", "القرآن", "سورة"
            ),
            weak = listOf("recitation", "recited", "arabic text", "translation")
        ),
        Rule(
            ContentCategory.NAAT,
            strong = listOf(
                "naat", "na'at", "naat sharif", "kalam", "natiya", "نعت"
            ),
            weak = listOf(
                "mustafa", "rasool", "rasul", "nabi", "madina", "taiba",
                "sallallahu", "sarkar", "aqa", "aaqa"
            )
        ),
        Rule(
            ContentCategory.NASHEED,
            strong = listOf(
                "nasheed", "nashid", "anasheed", "nasheeds", "أنشودة", "نشید",
                "islamic song", "vocal only", "no music nasheed"
            ),
            weak = listOf("a cappella", "acapella", "voice only", "islamic music")
        ),
        Rule(
            ContentCategory.MANQABAT,
            strong = listOf(
                "manqabat", "munqabat", "منقبت", "qasida", "qaseeda"
            ),
            weak = listOf("hussain", "hassan", "ahle bait", "ahlul bayt", "ghous", "ali")
        ),
        Rule(
            ContentCategory.HAMD,
            strong = listOf(
                "hamd", "hamd-o-sana", "hamd o sana", "munajat", "munajaat",
                "حمد", "مناجات", "allah hoo", "allah hu", "allah ho"
            ),
            weak = listOf("alhamdulillah", "praise of allah", "shukr")
        ),
        Rule(
            ContentCategory.DUROOD,
            strong = listOf(
                "durood", "darood", "durud", "salawat", "salaam",
                "درود", "صلوات", "durood shareef", "darood shareef",
                "durood e ibrahim", "darood e ibrahimi"
            ),
            weak = listOf("sallallahu alaihi", "peace be upon him")
        ),
        Rule(
            ContentCategory.LECTURE,
            strong = listOf(
                "lecture", "bayan", "bayaan", "khutbah", "khutba", "reminder",
                "islamic lecture", "podcast", "seerah", "fiqh", "tafsir",
                "محاضرة", "بيان", "خطبة"
            ),
            weak = listOf("sheikh", "mufti", "scholar", "dars", "lesson", "talk")
        ),
        Rule(
            ContentCategory.DUA,
            strong = listOf(
                "dua", "du'a", "duaa", "supplication", "qunoot", "qunut",
                "adhkar", "azkar", "دعاء", "أدعية", "witr dua"
            ),
            weak = listOf("ask allah", "invocation", "zikr", "dhikr")
        )
    )

    /** Words that suggest entertainment audio. They lower confidence; they never approve. */
    private val entertainmentMarkers = listOf(
        "official video", "music video", "lyric video", "lyrics", "remix",
        "slowed", "reverb", "bass boosted", "nightcore", "8d audio", "instrumental",
        "anime", "ost", "bollywood", "lofi", "lo-fi", "trap", "hip hop", "rap ",
        "pop song", "dj ", "mashup", "ringtone", "status video", "edit audio"
    )

    /** Recognised Islamic publishers/reciters add confidence, but still cannot approve. */
    private val knownCreators = listOf(
        "mufti menk", "alafasy", "al afasy", "mishary", "abdul basit", "abdulbasit",
        "maher al muaiqly", "maher al meaqli", "farhan ali qadri", "owais raza qadri",
        "junaid jamshed", "hi-tech islamic", "hitech islamic", "voice of farhan",
        "quran", "islamic", "sunnah", "tilawat", "deen", "naat", "islamic relief",
        "muslim central", "quran central", "bayyinah", "yaqeen institute"
    )

    private const val REJECT_THRESHOLD = 40
    private const val HIGH_CONFIDENCE_THRESHOLD = 70

    /**
     * Candidate-only view used by the gateway. A rejected assessment returns null so it
     * cannot leak into the unverified-candidate section.
     */
    fun classify(
        title: String,
        creator: String,
        description: String = "",
        channel: String = "",
        categoryHint: ContentCategory? = null,
        providerId: String? = null
    ): Result? {
        val assessment = assess(title, creator, description, channel, categoryHint, providerId)
        val category = assessment.category ?: return null
        if (assessment.confidence == Confidence.REJECTED) return null
        return Result(
            category = category,
            score = assessment.score,
            confidence = assessment.confidence,
            signals = assessment.signals
        )
    }

    fun assess(
        title: String,
        creator: String,
        description: String = "",
        channel: String = "",
        categoryHint: ContentCategory? = null,
        providerId: String? = null
    ): Assessment {
        val normalizedTitle = normalize(title)
        val normalizedCreator = normalize(creator)
        val normalizedChannel = normalize(channel)
        val normalizedDescription = normalize(description)
        val haystack = normalize("$title $creator $description $channel")
        if (haystack.isBlank()) {
            return Assessment(null, 0, Confidence.REJECTED, emptyList())
        }

        val signals = mutableListOf<String>()
        var best: Rule? = null
        var bestScore = 0

        for (rule in rules) {
            var score = 0
            for (keyword in rule.strong) {
                if (haystack.contains(normalize(keyword))) score += 28
            }
            for (keyword in rule.weak) {
                if (haystack.contains(normalize(keyword))) score += 10
            }
            if (score > bestScore) {
                bestScore = score
                best = rule
            }
        }

        val matchedRule = best
            ?: return Assessment(null, 0, Confidence.REJECTED, listOf("no-islamic-category-signal"))

        signals += matchedRule.strong.filter { haystack.contains(normalize(it)) }.distinct().take(3)
        val category = matchedRule.category

        val titleHasStrongSignal =
            matchedRule.strong.any { normalizedTitle.contains(normalize(it)) }
        val titleHasWeakSignal =
            matchedRule.weak.any { normalizedTitle.contains(normalize(it)) }
        val creatorKnown = knownCreators.any {
            normalizedCreator.contains(normalize(it)) || normalizedChannel.contains(normalize(it))
        }
        val descriptionSignal = matchedRule.strong.any {
            normalizedDescription.contains(normalize(it))
        } || matchedRule.weak.any {
            normalizedDescription.contains(normalize(it))
        }
        val hintMatches = categoryHint == category

        var score = bestScore
        if (hintMatches) {
            score += 12
            signals += "category-hint"
        }
        if (creatorKnown) {
            score += 14
            signals += "known-publisher"
        }

        val negativeHits = entertainmentMarkers.filter { haystack.contains(normalize(it)) }
        if (negativeHits.isNotEmpty()) {
            score -= minOf(30, negativeHits.size * 12)
            signals += "entertainment-marker:" + negativeHits.take(2).joinToString(",")
        }

        if (!titleHasStrongSignal && !titleHasWeakSignal && !hintMatches && !descriptionSignal) {
            // The category came only from a channel/description token. That is not enough to
            // put an arbitrary upload in front of a reviewer as a promising candidate.
            return Assessment(category, score.coerceAtLeast(0), Confidence.REJECTED, signals)
        }

        if (score < REJECT_THRESHOLD || negativeHits.isNotEmpty() && score < HIGH_CONFIDENCE_THRESHOLD) {
            return Assessment(category, score.coerceAtLeast(0), Confidence.REJECTED, signals)
        }

        val independentEvidence = creatorKnown || descriptionSignal || hintMatches
        val confidence = if (
            score >= HIGH_CONFIDENCE_THRESHOLD &&
            titleHasStrongSignal &&
            independentEvidence &&
            negativeHits.isEmpty()
        ) {
            Confidence.HIGH_CONFIDENCE_CANDIDATE
        } else {
            Confidence.NEEDS_REVIEW
        }

        providerId?.takeIf { it.isNotBlank() }?.let { signals += "provider-id:$it" }

        return Assessment(
            category = category,
            score = score.coerceAtMost(100),
            confidence = confidence,
            signals = signals.distinct().take(6)
        )
    }

    private fun normalize(value: String): String = value
        .lowercase()
        .replace('\u2019', '\'')
        .replace('\u2018', '\'')
        .replace(Regex("\\s+"), " ")
        .trim()
}
