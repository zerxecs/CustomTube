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
}
