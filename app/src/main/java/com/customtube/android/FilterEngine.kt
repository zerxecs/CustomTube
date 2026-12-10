package com.customtube.android

data class FilterRules(
    val blockedKeywords: List<String>,
    val filterTitle: Boolean = true,
    val filterChannel: Boolean = true,
    val filterDescription: Boolean = true,
    val partialMatching: Boolean = false,
    val blockedSmartTopics: Set<String> = emptySet(),
    val politicsRegion: String = "PH"
)

data class FilterDecision(
    val allowed: Boolean,
    val matchedKeyword: String? = null,
    val matchedField: String? = null
)

object FilterEngine {
    private val topicTerms = mapOf(
        "phone" to listOf(
            "phone", "smartphone", "mobile phone", "cell phone", "cellphone", "iphone",
            "android phone", "handset", "phablet", "tablet", "ipad", "galaxy tab",
            "android tablet", "tablet pc", "phone review", "phone unboxing",
            "phone comparison", "tablet review", "tablet unboxing", "tablet comparison",
            "mobile device", "mobile devices"
        ),
        "ai" to listOf(
            "ai", "artificial intelligence", "machine learning", "deep learning",
            "generative ai", "large language model", "large language models", "llm", "llms",
            "chatgpt", "openai", "claude ai", "google gemini", "gemini ai", "microsoft copilot",
            "ai chatbot", "ai chatbots", "neural network", "neural networks",
            "diffusion model", "diffusion models", "ai generated", "ai-generated",
            "text to image", "text-to-image", "prompt engineering", "stable diffusion",
            "midjourney", "computer vision", "natural language processing", "nlp",
            "transformer model", "transformer models", "gpt model", "gpt models"
        ),
        "politics:PH" to listOf(
            "philippines", "philippine", "filipino politics", "philippine politics",
            "philippine government", "philippine election", "philippine elections",
            "manila politics", "comelec", "malacanang", "malacañang", "barangay election",
            "bongbong marcos", "ferdinand marcos jr", "bbm", "sara duterte",
            "rodrigo duterte", "leni robredo", "house of representatives of the philippines",
            "senate of the philippines", "philippine senate", "philippine congress",
            "marcos administration", "duterte administration", "pdp-laban",
            "philippine constitution", "philippine political"
        ),
        "politics:GLOBAL" to listOf(
            "politics", "political", "election", "elections", "government", "president",
            "prime minister", "parliament", "congress", "senate", "geopolitics",
            "political party", "campaign", "voting", "democracy", "legislation",
            "public policy", "foreign policy", "political debate", "political news"
        )
    )

    fun evaluate(video: DemoVideo, rules: FilterRules): FilterDecision {
        val fields = buildList {
            if (rules.filterTitle) add("title" to video.title)
            if (rules.filterChannel) add("channel" to video.channel)
            if (rules.filterDescription) add("description" to video.description)
        }
        for (keyword in rules.blockedKeywords.map { it.trim() }.filter { it.isNotEmpty() }) {
            for ((fieldName, value) in fields) {
                if (matches(value, keyword, rules.partialMatching)) {
                    return FilterDecision(false, keyword, fieldName)
                }
            }
        }
        for (topic in rules.blockedSmartTopics) {
            val terms = topicTerms[topic].orEmpty()
            for ((fieldName, value) in fields) {
                val term = terms.firstOrNull { matches(value, it, partial = false) }
                if (term != null) return FilterDecision(false, "topic:$topic ($term)", fieldName)
            }
        }
        return FilterDecision(true)
    }

    fun isQueryBlocked(query: String, rules: FilterRules): Boolean {
        if (query.isBlank()) return false
        val legacyMatch = rules.blockedKeywords.any { keyword ->
            val clean = keyword.trim()
            clean.isNotEmpty() && (
                matches(query, clean, rules.partialMatching) ||
                    query.trim().split(Regex("\\s+")).any { token ->
                        token.length >= 2 && (clean.startsWith(token, ignoreCase = true) || token.startsWith(clean, ignoreCase = true))
                    }
                )
        }
        if (legacyMatch) return true
        return rules.blockedSmartTopics.any { topic ->
            topicTerms[topic].orEmpty().any { term ->
                matches(query, term, partial = false) ||
                    query.trim().split(Regex("\\s+")).any { token ->
                        token.length >= 2 && term.startsWith(token, ignoreCase = true)
                    }
            }
        }
    }

    fun matches(text: String, keyword: String, partial: Boolean = false): Boolean {
        val source = normalize(text)
        val target = normalize(keyword)
        if (target.isBlank()) return false
        if (partial) return source.contains(target)
        val escaped = Regex.escape(target)
        val pattern = Regex("(?<![\\p{L}\\p{N}_])" + escaped + "(?![\\p{L}\\p{N}_])")
        return pattern.containsMatchIn(source)
    }

    private fun normalize(value: String): String =
        java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFKC)
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .trim()
}
