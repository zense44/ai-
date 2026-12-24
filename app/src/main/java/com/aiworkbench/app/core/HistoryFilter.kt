package com.aiworkbench.app.core

import java.util.Locale

/** 보관함 검색·필터·정렬. 순수 함수라 단위 테스트로 고정한다. */
object HistoryFilter {

    fun apply(
        items: List<HistoryEntry>,
        query: String = "",
        kind: HistoryKind? = null,
        providerId: String? = null,
        favoritesOnly: Boolean = false,
    ): List<HistoryEntry> {
        val q = query.trim().lowercase(Locale.ROOT)
        return items
            .asSequence()
            .filter { entry ->
                (kind == null || entry.kind == kind) &&
                    (providerId == null || providerId in entry.providerIds) &&
                    (!favoritesOnly || entry.favorite)
            }
            .filter { entry ->
                if (q.isEmpty()) true
                else entry.title.lowercase(Locale.ROOT).contains(q) ||
                    entry.searchableText.lowercase(Locale.ROOT).contains(q)
            }
            .sortedWith(compareByDescending<HistoryEntry> { it.favorite }.thenByDescending { it.updatedAt })
            .toList()
    }

    /** 종류별 개수 (필터 칩 옆에 표시). */
    fun countByKind(items: List<HistoryEntry>, kind: HistoryKind?): Int =
        if (kind == null) items.size else items.count { it.kind == kind }

    /** 해당 기록이 이 AI 를 썼는지 (필터 칩용). */
    fun usesProvider(items: List<HistoryEntry>, providerId: String): List<HistoryEntry> =
        items.filter { providerId in it.providerIds }
}
