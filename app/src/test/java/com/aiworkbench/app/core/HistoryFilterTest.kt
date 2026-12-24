package com.aiworkbench.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryFilterTest {

    private val oldChat = ChatRecord(
        id = "chat_old",
        title = "점심 메뉴 추천",
        providerId = AiProvider.GEMINI.id,
        model = "gemini-3.8-flash",
        messages = listOf(ChatMessage(id = "m", role = ChatTurn.ROLE_USER, text = "점심 뭐 먹지")),
        createdAt = 1000L,
        updatedAt = 1000L,
    )

    private val favCompare = CompareRecord(
        id = "compare_fav",
        prompt = "2027년 5월 베트남 항공권 최저가 비교",
        entries = listOf(
            CompareEntry(providerId = AiProvider.CHATGPT.id, model = "gpt-4o", ok = true, text = "다낭 55만원"),
            CompareEntry(providerId = AiProvider.CLAUDE.id, model = "claude-sonnet-4-5", ok = true, text = "호치민 61만원"),
        ),
        createdAt = 2000L,
        updatedAt = 4000L,
        favorite = true,
    )

    private val division = DivisionRecord(
        id = "division_1",
        topic = "연말정산 카드 소득공제 정리",
        stages = listOf(DivisionStageResult(1, "조사", AiProvider.GEMINI.id, "m", DivisionStageStatus.DONE.id, text = "공제율 정리")),
        finalReport = "최종 리포트 본문",
        createdAt = 3000L,
        updatedAt = 3000L,
    )

    private val items: List<HistoryEntry> = listOf(oldChat, favCompare, division)

    @Test
    fun applyWithoutFilterSortsFavoritesFirstThenUpdatedDesc() {
        val result = HistoryFilter.apply(items)
        assertEquals(listOf("compare_fav", "division_1", "chat_old"), result.map { it.id })
    }

    @Test
    fun applyFiltersByKind() {
        assertEquals(listOf("chat_old"), HistoryFilter.apply(items, kind = HistoryKind.CHAT).map { it.id })
        assertEquals(listOf("compare_fav"), HistoryFilter.apply(items, kind = HistoryKind.COMPARE).map { it.id })
        assertEquals(listOf("division_1"), HistoryFilter.apply(items, kind = HistoryKind.DIVISION).map { it.id })
    }

    @Test
    fun applyFiltersByProvider() {
        assertEquals(
            listOf("compare_fav"),
            HistoryFilter.apply(items, providerId = AiProvider.CLAUDE.id).map { it.id },
        )
        assertEquals(
            listOf("division_1", "chat_old"),
            HistoryFilter.apply(items, providerId = AiProvider.GEMINI.id).map { it.id },
        )
        assertTrue(HistoryFilter.apply(items, providerId = "nope").isEmpty())
    }

    @Test
    fun applySearchesTitleAndBodyCaseInsensitively() {
        assertEquals(listOf("compare_fav"), HistoryFilter.apply(items, query = "항공권").map { it.id })
        assertEquals(listOf("compare_fav"), HistoryFilter.apply(items, query = "다낭").map { it.id })
        assertEquals(listOf("division_1"), HistoryFilter.apply(items, query = "소득공제").map { it.id })
        assertEquals(listOf("division_1"), HistoryFilter.apply(items, query = "최종 리포트").map { it.id })
        assertTrue(HistoryFilter.apply(items, query = "없는말").isEmpty())
    }

    @Test
    fun applyFavoritesOnly() {
        assertEquals(listOf("compare_fav"), HistoryFilter.apply(items, favoritesOnly = true).map { it.id })
    }

    @Test
    fun applyCombinesFilters() {
        assertTrue(HistoryFilter.apply(items, kind = HistoryKind.CHAT, favoritesOnly = true).isEmpty())
        assertTrue(HistoryFilter.apply(items, kind = HistoryKind.COMPARE, providerId = AiProvider.CLAUDE.id, query = "베트남").map { it.id } == listOf("compare_fav"))
    }

    @Test
    fun countHelpers() {
        assertEquals(3, HistoryFilter.countByKind(items, null))
        assertEquals(1, HistoryFilter.countByKind(items, HistoryKind.DIVISION))
        assertEquals(2, HistoryFilter.usesProvider(items, AiProvider.GEMINI.id).size)
        assertEquals(1, HistoryFilter.usesProvider(items, AiProvider.CHATGPT.id).size)
    }
}
