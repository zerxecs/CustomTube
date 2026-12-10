package com.customtube.android

import androidx.compose.ui.graphics.Color
import org.junit.Assert.*
import org.junit.Test

class FilterEngineTest {
    private val sample = DemoVideo(
        id = "test", title = "The Ultimate Budget Phone Buying Guide",
        channel = "Tech Everyday", description = "Comparing mobile devices and what to buy.",
        views = "1K views", age = "today", duration = "10:00",
        category = "Technology", color = Color.Blue
    )

    @Test fun blocksKeywordInTitle() {
        val result = FilterEngine.evaluate(sample, FilterRules(listOf("phone")))
        assertFalse(result.allowed)
        assertEquals("phone", result.matchedKeyword)
        assertEquals("title", result.matchedField)
    }

    @Test fun matchingIsCaseInsensitive() {
        assertTrue(FilterEngine.matches("New PHONE review", "phone"))
    }

    @Test fun wholeWordDoesNotMatchInsideLargerWord() {
        assertFalse(FilterEngine.matches("phonetic alphabet", "phone"))
    }

    @Test fun partialMatchingMatchesInsideLargerWord() {
        assertTrue(FilterEngine.matches("smartphone camera", "phone", partial = true))
    }

    @Test fun canDisableTitleField() {
        val result = FilterEngine.evaluate(sample, FilterRules(listOf("phone"), filterTitle = false))
        assertTrue(result.allowed)
    }

    @Test fun checksDescriptionWhenEnabled() {
        val result = FilterEngine.evaluate(
            sample,
            FilterRules(listOf("mobile devices"), filterTitle = false, filterChannel = false, filterDescription = true)
        )
        assertFalse(result.allowed)
        assertEquals("description", result.matchedField)
    }

    @Test fun blankKeywordNeverMatches() {
        assertFalse(FilterEngine.matches("anything here", "   "))
    }
    @Test fun phoneSmartTopicAlsoBlocksTablets() {
        val tablet = sample.copy(title = "Best Android tablet for students", description = "A tablet comparison.")
        val result = FilterEngine.evaluate(tablet, FilterRules(emptyList(), blockedSmartTopics = setOf("phone")))
        assertFalse(result.allowed)
        assertTrue(result.matchedKeyword.orEmpty().contains("tablet"))
    }

    @Test fun aiSmartTopicBlocksRelatedConcepts() {
        val aiVideo = sample.copy(title = "How large language models work", description = "An introduction to neural networks.")
        val result = FilterEngine.evaluate(aiVideo, FilterRules(emptyList(), blockedSmartTopics = setOf("ai")))
        assertFalse(result.allowed)
    }

    @Test fun philippinesPoliticsRuleBlocksLocalPoliticalContent() {
        val politicsVideo = sample.copy(title = "Philippine election updates and Comelec briefing")
        val result = FilterEngine.evaluate(politicsVideo, FilterRules(emptyList(), blockedSmartTopics = setOf("politics:PH")))
        assertFalse(result.allowed)
    }

    @Test fun philippinesPoliticsRuleDoesNotBlockUnrelatedForeignPolitics() {
        val politicsVideo = sample.copy(title = "United States presidential election analysis")
        val result = FilterEngine.evaluate(politicsVideo, FilterRules(emptyList(), blockedSmartTopics = setOf("politics:PH")))
        assertTrue(result.allowed)
    }

    @Test fun smartTopicAlsoBlocksSearchQueries() {
        assertTrue(FilterEngine.isQueryBlocked("tablet review", FilterRules(emptyList(), blockedSmartTopics = setOf("phone"))))
        assertTrue(FilterEngine.isQueryBlocked("pho", FilterRules(emptyList(), blockedSmartTopics = setOf("phone"))))
    }

}
