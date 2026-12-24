package com.benkhelifafarouk.vocabsnap.domain

import kotlin.random.Random

/**
 * Builds exactly four unique Arabic options for the multiple-choice step.
 * Real translations from the user's own history are preferred as distractors;
 * bundled dictionary translations fill any remaining slots.
 */
object QuizOptionBuilder {
    private val emergencyDistractors = listOf(
        "شيء آخر",
        "كلمة مختلفة",
        "معنى آخر",
        "تعبير مختلف",
    )

    fun buildOptions(
        correctTranslation: String,
        historyTranslations: List<String>,
        fallbackTranslations: List<String>,
        random: Random = Random.Default,
    ): List<String> {
        val correct = correctTranslation.trim()
        val chosen = ArrayList<String>(4)
        if (correct.isNotEmpty()) chosen += correct

        fun tryAdd(raw: String) {
            val candidate = raw.trim()
            if (chosen.size >= 4 || candidate.isEmpty()) return
            if (chosen.none { it.equals(candidate, ignoreCase = true) }) {
                chosen += candidate
            }
        }

        historyTranslations.shuffled(random).forEach(::tryAdd)
        fallbackTranslations.shuffled(random).forEach(::tryAdd)
        emergencyDistractors.forEach(::tryAdd)

        return chosen.shuffled(random)
    }
}
