package com.benkhelifafarouk.vocabsnap.domain

import com.benkhelifafarouk.vocabsnap.data.local.VocabWordEntity
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

enum class MasteryFilter {
    ALL,
    NEW,
    STRUGGLING,
    MASTERED,
}

enum class DateFilter {
    ANY,
    TODAY,
    LAST_7_DAYS,
    LAST_30_DAYS,
}

/** Pure filtering used by the History screen and covered by unit tests. */
object HistoryQuery {
    fun filter(
        words: List<VocabWordEntity>,
        searchQuery: String = "",
        masteryFilter: MasteryFilter = MasteryFilter.ALL,
        dateFilter: DateFilter = DateFilter.ANY,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<VocabWordEntity> {
        val query = searchQuery.trim().lowercase(Locale.ROOT)
        val minTime = earliestAllowed(dateFilter, nowMillis, zoneId)
        return words.asSequence()
            .filter { matchesMastery(it, masteryFilter) }
            .filter { it.lastSearchedAt >= minTime }
            .filter { word ->
                query.isEmpty() ||
                    word.word.lowercase(Locale.ROOT).contains(query) ||
                    word.normalizedWord.contains(query) ||
                    word.translationArabic.lowercase(Locale.ROOT).contains(query)
            }
            .sortedByDescending { it.lastSearchedAt }
            .toList()
    }

    private fun matchesMastery(word: VocabWordEntity, filter: MasteryFilter): Boolean = when (filter) {
        MasteryFilter.ALL -> true
        MasteryFilter.NEW -> MasteryPolicy.isNew(word)
        MasteryFilter.STRUGGLING -> MasteryPolicy.isStruggling(word)
        MasteryFilter.MASTERED -> MasteryPolicy.isMastered(word)
    }

    private fun earliestAllowed(filter: DateFilter, nowMillis: Long, zoneId: ZoneId): Long {
        if (filter == DateFilter.ANY) return Long.MIN_VALUE
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val startDate = when (filter) {
            DateFilter.TODAY -> today
            DateFilter.LAST_7_DAYS -> today.minusDays(6)
            DateFilter.LAST_30_DAYS -> today.minusDays(29)
            DateFilter.ANY -> today
        }
        return startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
    }
}
