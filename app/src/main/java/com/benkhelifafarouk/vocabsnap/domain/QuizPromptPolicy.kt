package com.benkhelifafarouk.vocabsnap.domain

/** Automatic quiz prompt rules. Kept pure so the trigger behaviour is unit-testable. */
object QuizPromptPolicy {
    val THRESHOLD_OPTIONS: List<Int> = listOf(5, 10, 15, 20)
    const val DEFAULT_THRESHOLD = 5

    fun normalizeThreshold(value: Int): Int =
        if (value in THRESHOLD_OPTIONS) value else DEFAULT_THRESHOLD

    /**
     * Prompt once when the unquizzed count reaches the threshold.
     * After a prompt/dismissal, lastPromptedCount is stored (>= threshold), so adding
     * a sixth or seventh word does not nag again until the quiz is finished/reset.
     */
    fun shouldPrompt(unquizzedCount: Int, threshold: Int, lastPromptedCount: Int): Boolean {
        val safeThreshold = normalizeThreshold(threshold)
        return safeThreshold > 0 &&
            unquizzedCount >= safeThreshold &&
            lastPromptedCount.coerceAtLeast(0) < safeThreshold
    }

    /** Once the backlog drops below the threshold, re-arm the prompt for the next batch. */
    fun shouldReset(unquizzedCount: Int, threshold: Int, lastPromptedCount: Int): Boolean {
        val safeThreshold = normalizeThreshold(threshold)
        return lastPromptedCount != 0 && unquizzedCount < safeThreshold
    }
}
