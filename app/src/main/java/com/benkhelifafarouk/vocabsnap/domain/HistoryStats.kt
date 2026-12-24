package com.benkhelifafarouk.vocabsnap.domain

import com.benkhelifafarouk.vocabsnap.data.local.VocabWordEntity

data class HistoryStats(
    val total: Int,
    val newCount: Int,
    val strugglingCount: Int,
    val masteredCount: Int,
    val almostCount: Int,
) {
    /** Words that have never been through a quiz; used by the automatic quiz trigger. */
    val unquizzedCount: Int get() = newCount

    companion object {
        val EMPTY = HistoryStats(
            total = 0,
            newCount = 0,
            strugglingCount = 0,
            masteredCount = 0,
            almostCount = 0,
        )
    }
}

fun List<VocabWordEntity>.toHistoryStats(): HistoryStats = HistoryStats(
    total = size,
    newCount = count { MasteryPolicy.isNew(it) },
    strugglingCount = count { MasteryPolicy.isStruggling(it) },
    masteredCount = count { MasteryPolicy.isMastered(it) },
    almostCount = count {
        !MasteryPolicy.isNew(it) && !MasteryPolicy.isMastered(it) && !MasteryPolicy.isStruggling(it)
    },
)
