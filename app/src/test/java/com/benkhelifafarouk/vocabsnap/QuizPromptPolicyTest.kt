package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.domain.QuizPromptPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizPromptPolicyTest {

    @Test
    fun defaultThreshold_promptsExactlyWhenFifthNewWordArrives() {
        assertEquals(5, QuizPromptPolicy.DEFAULT_THRESHOLD)
        assertFalse(QuizPromptPolicy.shouldPrompt(unquizzedCount = 4, threshold = 5, lastPromptedCount = 0))
        assertTrue(QuizPromptPolicy.shouldPrompt(unquizzedCount = 5, threshold = 5, lastPromptedCount = 0))
    }

    @Test
    fun dismissedPrompt_doesNotNagAgainForSameBatch() {
        // Dismissing at five words stores lastPromptedCount = 5.
        assertFalse(QuizPromptPolicy.shouldPrompt(unquizzedCount = 5, threshold = 5, lastPromptedCount = 5))
        assertFalse(QuizPromptPolicy.shouldPrompt(unquizzedCount = 6, threshold = 5, lastPromptedCount = 5))
        assertFalse(QuizPromptPolicy.shouldPrompt(unquizzedCount = 9, threshold = 5, lastPromptedCount = 5))

        // After the batch is completed/reset, the next batch can prompt again.
        assertTrue(QuizPromptPolicy.shouldPrompt(unquizzedCount = 5, threshold = 5, lastPromptedCount = 0))
    }

    @Test
    fun allConfigurableThresholds_triggerAtTheirBoundary() {
        for (threshold in listOf(5, 10, 15, 20)) {
            assertFalse(QuizPromptPolicy.shouldPrompt(threshold - 1, threshold, 0))
            assertTrue(QuizPromptPolicy.shouldPrompt(threshold, threshold, 0))
            assertTrue(QuizPromptPolicy.shouldPrompt(threshold + 3, threshold, 0))
            assertFalse(QuizPromptPolicy.shouldPrompt(threshold + 3, threshold, threshold))
        }
    }

    @Test
    fun raisingThresholdAfterEarlierPrompt_promptsAgainAtNewThreshold() {
        // Prompted at 5 words with the old threshold of 5, then the user raises it to 10.
        assertFalse(QuizPromptPolicy.shouldPrompt(9, 10, 5))
        assertTrue(QuizPromptPolicy.shouldPrompt(10, 10, 5))
    }

    @Test
    fun invalidThresholdFallsBackToDefault() {
        assertEquals(5, QuizPromptPolicy.normalizeThreshold(0))
        assertEquals(5, QuizPromptPolicy.normalizeThreshold(7))
        assertEquals(5, QuizPromptPolicy.normalizeThreshold(-10))
        assertEquals(5, QuizPromptPolicy.normalizeThreshold(5))
        assertEquals(10, QuizPromptPolicy.normalizeThreshold(10))
        assertEquals(15, QuizPromptPolicy.normalizeThreshold(15))
        assertEquals(20, QuizPromptPolicy.normalizeThreshold(20))
    }

    @Test
    fun promptResetsOnceBacklogDropsBelowThreshold() {
        assertTrue(QuizPromptPolicy.shouldReset(unquizzedCount = 4, threshold = 5, lastPromptedCount = 5))
        assertTrue(QuizPromptPolicy.shouldReset(unquizzedCount = 0, threshold = 5, lastPromptedCount = 5))
        assertFalse(QuizPromptPolicy.shouldReset(unquizzedCount = 5, threshold = 5, lastPromptedCount = 5))
        assertFalse(QuizPromptPolicy.shouldReset(unquizzedCount = 4, threshold = 5, lastPromptedCount = 0))
    }
}
