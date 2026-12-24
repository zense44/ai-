package com.aiworkbench.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryCodecTest {

    private fun sampleChat(): ChatRecord = ChatRecord(
        id = "chat_1",
        title = "오늘 할 일 정리",
        providerId = AiProvider.GEMINI.id,
        model = "gemini-2.5-flash",
        messages = listOf(
            ChatMessage(id = "m1", role = ChatTurn.ROLE_USER, text = "오늘 할 일 정리해 줘", timestamp = 1000L),
            ChatMessage(
                id = "m2",
                role = ChatTurn.ROLE_ASSISTANT,
                text = "1. 장보기\n2. \"회의\" 준비 👍",
                providerId = AiProvider.GEMINI.id,
                model = "gemini-2.5-flash",
                timestamp = 2000L,
                latencyMs = 1234L,
            ),
            ChatMessage(
                id = "m3",
                role = ChatTurn.ROLE_ASSISTANT,
                text = "",
                providerId = AiProvider.GEMINI.id,
                model = "gemini-2.5-flash",
                timestamp = 3000L,
                failed = true,
                error = "HTTP 429 사용 한도",
            ),
        ),
        createdAt = 1000L,
        updatedAt = 3000L,
        favorite = true,
    )

    private fun sampleCompare(): CompareRecord = CompareRecord(
        id = "compare_1",
        prompt = "2027년 5월 베트남 여행 최저가 알려줘",
        entries = listOf(
            CompareEntry(
                providerId = AiProvider.GEMINI.id,
                model = "gemini-2.5-flash",
                ok = true,
                text = "다낭 직항이 저렴해요",
                latencyMs = 900L,
                totalTokens = 120,
            ),
            CompareEntry(
                providerId = AiProvider.CHATGPT.id,
                model = "gpt-4o-mini",
                ok = false,
                keyMissing = true,
                error = "ChatGPT API 키가 등록되지 않았어요.",
            ),
        ),
        createdAt = 4000L,
        updatedAt = 5000L,
    )

    private fun sampleDivision(): DivisionRecord = DivisionRecord(
        id = "division_1",
        topic = "주말 제주도 여행 계획",
        stages = listOf(
            DivisionStageResult(1, "조사", AiProvider.GEMINI.id, "gemini-2.5-flash", DivisionStageStatus.DONE.id, text = "조사", latencyMs = 800L),
            DivisionStageResult(2, "검증·리스크", AiProvider.CLAUDE.id, "claude-sonnet-4-5", DivisionStageStatus.SKIPPED.id, note = "키 없음"),
            DivisionStageResult(3, "정리·최종안", AiProvider.CHATGPT.id, "gpt-4o", DivisionStageStatus.FAILED.id, error = "timeout"),
        ),
        finalReport = "AI 작업실 · 3AI 분업 리포트\n주제: 주말 제주도 여행 계획",
        createdAt = 6000L,
        updatedAt = 7000L,
        favorite = true,
    )

    @Test
    fun encodeDecode_roundTripsAllThreeKinds() {
        val entries = listOf<HistoryEntry>(sampleDivision(), sampleCompare(), sampleChat())
        val json = HistoryCodec.encode(entries)
        val decoded = HistoryCodec.decode(json)
        assertEquals(3, decoded.size)

        val chat = decoded.filterIsInstance<ChatRecord>().single()
        val originalChat = sampleChat()
        assertEquals(originalChat.id, chat.id)
        assertEquals(originalChat.title, chat.title)
        assertEquals(originalChat.providerId, chat.providerId)
        assertEquals(originalChat.model, chat.model)
        assertEquals(originalChat.favorite, chat.favorite)
        assertEquals(originalChat.messages.size, chat.messages.size)
        assertEquals(originalChat.messages[1].text, chat.messages[1].text)
        assertEquals(1234L, chat.messages[1].latencyMs)
        assertTrue(chat.messages[2].failed)
        assertEquals("HTTP 429 사용 한도", chat.messages[2].error)
        assertEquals(originalChat.updatedAt, chat.updatedAt)

        val compare = decoded.filterIsInstance<CompareRecord>().single()
        assertEquals(sampleCompare().prompt, compare.prompt)
        assertEquals(2, compare.entries.size)
        assertTrue(compare.entries[0].ok)
        assertEquals(120, compare.entries[0].totalTokens)
        assertEquals(900L, compare.entries[0].latencyMs)
        assertTrue(compare.entries[1].keyMissing)
        assertEquals(1, compare.okCount)

        val division = decoded.filterIsInstance<DivisionRecord>().single()
        assertEquals("주말 제주도 여행 계획", division.topic)
        assertEquals(3, division.stages.size)
        assertEquals(DivisionStageStatus.DONE, division.stages[0].statusEnum)
        assertEquals(DivisionStageStatus.SKIPPED, division.stages[1].statusEnum)
        assertEquals("키 없음", division.stages[1].note)
        assertEquals(DivisionStageStatus.FAILED, division.stages[2].statusEnum)
        assertEquals("timeout", division.stages[2].error)
        assertTrue(division.finalReport.startsWith("AI 작업실"))
        assertEquals(1, division.doneCount)
    }

    @Test
    fun decode_toleratesBrokenOrUnknownItems() {
        val json = """{"version":1,"items":[{"type":"unknown","id":"x"},{"type":"chat","id":""},{"type":"compare","id":"c","entries":[{"providerId":"not-ai"}]},{"type":"division","id":"d","stages":[{"index":1,"title":"조사","providerId":"gemini"}]}]}"""
        val decoded = HistoryCodec.decode(json)
        assertEquals(2, decoded.size)
        val compare = decoded.filterIsInstance<CompareRecord>().single()
        assertTrue(compare.entries.isEmpty())
        val division = decoded.filterIsInstance<DivisionRecord>().single()
        assertEquals(DivisionStageStatus.PENDING, division.stages.single().statusEnum)
    }

    @Test
    fun decode_returnsEmptyForGarbage() {
        assertTrue(HistoryCodec.decode("not json").isEmpty())
        assertTrue(HistoryCodec.decode("").isEmpty())
        assertTrue(HistoryCodec.decode("""{"items": "oops"}""").isEmpty())
    }

    @Test
    fun derivedPropertiesAreUseful() {
        val chat = sampleChat()
        assertEquals(HistoryKind.CHAT, chat.kind)
        assertEquals(listOf(AiProvider.GEMINI.id), chat.providerIds)
        assertTrue(chat.preview.contains("장보기"))
        assertTrue(chat.searchableText.contains("회의"))
        assertEquals(2, chat.contextTurns().size) // 실패한 응답은 문맥에서 제외
        assertEquals(ChatTurn.ROLE_ASSISTANT, chat.contextTurns().last().role)

        val compare = sampleCompare()
        assertEquals("2027년 5월 베트남 여행 최저가 알려줘", compare.title)
        assertTrue("gemini" in compare.providerIds)
        assertTrue("chatgpt" in compare.providerIds)

        val division = sampleDivision()
        assertEquals("주말 제주도 여행 계획", division.title)
        assertTrue(division.searchableText.contains("조사"))
    }

    @Test
    fun withFavoriteOnlyTogglesFavorite() {
        val chat = sampleChat().withFavorite(false)
        assertFalse(chat.favorite)
        assertNotNull(chat.messages)
        assertEquals("chat_1", chat.id)
        val division = sampleDivision().withFavorite(false)
        assertFalse(division.favorite)
    }

    @Test
    fun titleFallsBackWhenPromptBlank() {
        val blankCompare = CompareRecord("c", "   \n  ", emptyList(), 1L, 1L)
        assertEquals("동시 비교", blankCompare.title)
        val blankDivision = DivisionRecord("d", "", emptyList(), "", 1L, 1L)
        assertEquals("3AI 분업", blankDivision.title)
    }
}
