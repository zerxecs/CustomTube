package com.customtube.android

data class FilterRules(
    val blockedKeywords: List<String>,
    val filterTitle: Boolean = true,
    val filterChannel: Boolean = true,
    val filterDescription: Boolean = true,
    val partialMatching: Boolean = false
)

data class FilterDecision(
    val allowed: Boolean,
    val matchedKeyword: String? = null,
    val matchedField: String? = null
)

object FilterEngine {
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
        return FilterDecision(true)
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
