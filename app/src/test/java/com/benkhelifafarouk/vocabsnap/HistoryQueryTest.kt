package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.domain.DateFilter
import com.benkhelifafarouk.vocabsnap.domain.HistoryQuery
import com.benkhelifafarouk.vocabsnap.domain.MasteryFilter
import com.benkhelifafarouk.vocabsnap.domain.MasteryPolicy
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class HistoryQueryTest {

    private val zone = ZoneId.of("UTC")
    private val now = Instant.parse("2026-12-24T12:00:00Z").toEpochMilli()
    private val hour = 60L * 60L * 1000L
    private val day = 24L * hour

    private val newWord = testWord(
        id = 1L,
        word = "Hund",
        translationArabic = "كلب",
        createdAt = now - hour,
        lastSearchedAt = now - hour,
    )
    private val masteredWord = testWord(
        id = 2L,
        word = "Katze",
        translationArabic = "قطة",
        createdAt = now - 3 * day,
        lastSearchedAt = now - 3 * day,
        masteryLevel = MasteryPolicy.LEVEL_MASTERED,
        correctStreak = 2,
        quizAttempts = 2,
    )
    private val strugglingWord = testWord(
        id = 3L,
        word = "Buch",
        translationArabic = "كتاب",
        createdAt = now - 10 * day,
        lastSearchedAt = now - 10 * day,
        masteryLevel = MasteryPolicy.LEVEL_LEARNING,
        errorCount = 2,
        quizAttempts = 2,
        needsReview = true,
    )
    private val almostWord = testWord(
        id = 4L,
        word = "Haus",
        translationArabic = "منزل",
        createdAt = now - 40 * day,
        lastSearchedAt = now - 40 * day,
        masteryLevel = MasteryPolicy.LEVEL_ALMOST,
        correctStreak = 1,
        quizAttempts = 1,
    )
    private val words = listOf(strugglingWord, newWord, almostWord, masteredWord)

    private fun query(
        search: String = "",
        mastery: MasteryFilter = MasteryFilter.ALL,
        date: DateFilter = DateFilter.ANY,
    ) = HistoryQuery.filter(words, search, mastery, date, now, zone).map { it.id }

    @Test
    fun anyDate_returnsNewestFirst() {
        assertEquals(listOf(1L, 2L, 3L, 4L), query())
    }

    @Test
    fun masteryFilters_partitionTheHistory() {
        assertEquals(listOf(1L), query(mastery = MasteryFilter.NEW))
        assertEquals(listOf(3L), query(mastery = MasteryFilter.STRUGGLING))
        assertEquals(listOf(2L), query(mastery = MasteryFilter.MASTERED))
        assertEquals(listOf(1L, 2L, 3L, 4L), query(mastery = MasteryFilter.ALL))
    }

    @Test
    fun dateFilters_useCalendarWindowsEndingToday() {
        assertEquals(listOf(1L), query(date = DateFilter.TODAY))
        assertEquals(listOf(1L, 2L), query(date = DateFilter.LAST_7_DAYS))
        assertEquals(listOf(1L, 2L, 3L), query(date = DateFilter.LAST_30_DAYS))
        assertEquals(listOf(1L, 2L, 3L, 4L), query(date = DateFilter.ANY))
    }

    @Test
    fun searchMatchesWordOrArabicTranslationIgnoringCase() {
        assertEquals(listOf(1L), query(search = "hund"))
        assertEquals(listOf(2L), query(search = "KATZE"))
        assertEquals(listOf(3L), query(search = "كتاب"))
        assertEquals(emptyList<Long>(), query(search = "nichts"))
    }

    @Test
    fun masteryAndDateFiltersCombine() {
        assertEquals(emptyList<Long>(), query(mastery = MasteryFilter.STRUGGLING, date = DateFilter.LAST_7_DAYS))
        assertEquals(listOf(1L), query(search = "hund", mastery = MasteryFilter.NEW, date = DateFilter.TODAY))
    }
}
