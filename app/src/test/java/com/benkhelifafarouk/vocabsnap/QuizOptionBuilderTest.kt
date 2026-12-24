package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.domain.QuizOptionBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizOptionBuilderTest {

    @Test
    fun historyDistractorsArePreferredWhenEnoughExist() {
        val history = listOf("قطة", "كتاب", "منزل", "شجرة", "ماء")
        val fallback = listOf("خبز", "جبن", "حليب", "سكر", "ملح")

        val options = QuizOptionBuilder.buildOptions(
            correctTranslation = "كلب",
            historyTranslations = history,
            fallbackTranslations = fallback,
            random = Random(42),
        )

        assertEquals(4, options.size)
        assertEquals(4, options.distinct().size)
        assertTrue("كلب" in options)
        assertTrue(options.all { it == "كلب" || it in history })
        assertTrue(options.none { it in fallback })
    }

    @Test
    fun fallbackFillsOnlyTheMissingSlots() {
        val history = listOf("قطة", "كتاب")
        val fallback = listOf("خبز", "جبن", "حليب", "سكر")

        val options = QuizOptionBuilder.buildOptions(
            correctTranslation = "كلب",
            historyTranslations = history,
            fallbackTranslations = fallback,
            random = Random(7),
        )

        assertEquals(4, options.size)
        assertEquals(4, options.distinct().size)
        assertTrue("كلب" in options)
        assertTrue("قطة" in options)
        assertTrue("كتاب" in options)
        assertEquals(1, options.count { it in fallback })
    }

    @Test
    fun emptyHistoryUsesSafeFallbackTranslations() {
        val fallback = listOf("خبز", "جبن", "حليب", "سكر", "ملح")
        val options = QuizOptionBuilder.buildOptions(
            correctTranslation = "كلب",
            historyTranslations = emptyList(),
            fallbackTranslations = fallback,
            random = Random(1),
        )

        assertEquals(4, options.size)
        assertTrue("كلب" in options)
        assertEquals(3, options.count { it in fallback })
    }

    @Test
    fun duplicateOrCorrectTranslationsNeverCreateDuplicateOptions() {
        val options = QuizOptionBuilder.buildOptions(
            correctTranslation = "كلب",
            historyTranslations = listOf("كلب", "قطة", "قطة", "كتاب"),
            fallbackTranslations = listOf("كلب", "جبن", "ماء", "جبن"),
            random = Random(99),
        )

        assertEquals(4, options.size)
        assertEquals(4, options.distinct().size)
        assertEquals(1, options.count { it == "كلب" })
        assertTrue("قطة" in options)
        assertTrue("كتاب" in options)
    }

    @Test
    fun emergencyDistractorsGuaranteeFourOptions() {
        val options = QuizOptionBuilder.buildOptions(
            correctTranslation = "كلب",
            historyTranslations = emptyList(),
            fallbackTranslations = emptyList(),
            random = Random(5),
        )

        assertEquals(4, options.size)
        assertEquals(4, options.distinct().size)
        assertTrue("كلب" in options)
    }

    @Test
    fun sameSeedProducesSameOrderAndDifferentSeedCanShuffle() {
        val history = listOf("قطة", "كتاب", "منزل", "شجرة", "ماء")
        val first = QuizOptionBuilder.buildOptions("كلب", history, emptyList(), Random(123))
        val second = QuizOptionBuilder.buildOptions("كلب", history, emptyList(), Random(123))
        assertEquals(first, second)

        val variants = (1..20).map { seed ->
            QuizOptionBuilder.buildOptions("كلب", history, emptyList(), Random(seed))
        }
        assertTrue(variants.any { it != first })
        assertNotEquals(0, variants.count { it == first })
    }
}
