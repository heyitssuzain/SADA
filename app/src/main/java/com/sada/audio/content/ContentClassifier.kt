package com.sada.audio.content

/**
 * Advisory classification of a *discovered* result.
 *
 * It exists only to decide whether an unregistered result is worth showing to a human as a
 * possible candidate. It can never approve anything: [IslamicContentGateway] keeps every
 * result that is not in the verified registry out of the playback pipeline, no matter how
 * many Islamic keywords its title contains.
 */
object ContentClassifier {

    data class Result(
        val category: ContentCategory,
        val score: Int,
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
                "sallallahu", "sarkar", "aQa", "aaqa"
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
                "manqabat", "manqabat", "munqabat", "منقبت", "qasida", "qaseeda"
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
                "durood", "darood", "durud", "salawat", "salawat", "salaam",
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

    private const val THRESHOLD = 45

    fun classify(title: String, creator: String, description: String = ""): Result? {
        val haystack = normalize("$title $creator $description")
        if (haystack.isBlank()) return null

        val signals = mutableListOf<String>()
        var best: ContentCategory? = null
        var bestScore = 0

        for (rule in rules) {
            var score = 0
            val hits = mutableListOf<String>()
            for (keyword in rule.strong) {
                if (haystack.contains(normalize(keyword))) {
                    score += 28
                    hits += keyword
                }
            }
            for (keyword in rule.weak) {
                if (haystack.contains(normalize(keyword))) {
                    score += 10
                    hits += keyword
                }
            }
            if (hits.isNotEmpty() && score > bestScore) {
                bestScore = score
                best = rule.category
                signals.clear()
                signals += hits.distinct().take(4)
            }
        }

        val category = best ?: return null
        var score = bestScore

        val negativeHits = entertainmentMarkers.filter { haystack.contains(normalize(it)) }
        if (negativeHits.isNotEmpty()) {
            score -= minOf(30, negativeHits.size * 12)
            signals += "entertainment-marker:" + negativeHits.take(2).joinToString(",")
        }

        val creatorHits = knownCreators.filter { normalize(creator).contains(normalize(it)) }
        if (creatorHits.isNotEmpty()) {
            score += 14
            signals += "known-publisher"
        }

        if (score < THRESHOLD) return null
        return Result(
            category = category,
            score = score.coerceAtMost(100),
            signals = signals
        )
    }

    private fun normalize(value: String): String = value
        .lowercase()
        .replace('\u2019', '\'')
        .replace('\u2018', '\'')
        .replace(Regex("\\s+"), " ")
        .trim()
}
