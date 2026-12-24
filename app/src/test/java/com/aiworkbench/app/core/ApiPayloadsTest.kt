package com.aiworkbench.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiPayloadsTest {

    private fun parse(text: String): Map<*, *> = MiniJson.parse(text) as Map<*, *>

    private val turns = listOf(
        ChatTurn.user("안녕"),
        ChatTurn.assistant("안녕하세요!"),
        ChatTurn.user("오늘 할 일 정리해 줘"),
    )

    @Test
    fun geminiBody_mapsRolesAndPartsAndSystemInstruction() {
        val root = parse(ApiPayloads.geminiBody(turns, systemPrompt = "시스템 지시", maxOutputTokens = 512, temperature = 0.2))
        val contents = root["contents"] as List<*>
        assertEquals(3, contents.size)
        val first = contents[0] as Map<*, *>
        assertEquals("user", first["role"])
        val parts = first["parts"] as List<*>
        assertEquals("안녕", (parts[0] as Map<*, *>)["text"])
        assertEquals("model", (contents[1] as Map<*, *>)["role"])
        assertEquals("user", (contents[2] as Map<*, *>)["role"])

        val sys = root["systemInstruction"] as Map<*, *>
        val sysParts = sys["parts"] as List<*>
        assertEquals("시스템 지시", (sysParts[0] as Map<*, *>)["text"])

        val config = root["generationConfig"] as Map<*, *>
        assertEquals(512L, (config["maxOutputTokens"] as Number).toLong())
        assertEquals(0.2, (config["temperature"] as Number).toDouble(), 0.0001)
    }

    @Test
    fun geminiBody_omitsSystemInstructionWhenBlank() {
        val root = parse(ApiPayloads.geminiBody(turns, systemPrompt = "   "))
        assertFalse(root.containsKey("systemInstruction"))
    }

    @Test
    fun normalizeTurns_mergesConsecutiveSameRoleAndDropsBlank() {
        val merged = ApiPayloads.normalizeTurns(
            listOf(
                ChatTurn.user("첫 질문"),
                ChatTurn.user("두 번째 질문"),
                ChatTurn.assistant("   "),
                ChatTurn.assistant("답변"),
                ChatTurn.user("꼬리"),
            )
        )
        assertEquals(3, merged.size)
        assertEquals("첫 질문\n\n두 번째 질문", merged[0].text)
        assertEquals(ChatTurn.ROLE_USER, merged[0].role)
        assertEquals("답변", merged[1].text)
        assertEquals("꼬리", merged[2].text)
    }

    @Test
    fun openAiBody_includesSystemAndMessagesForChatGptModel() {
        val root = parse(ApiPayloads.openAiBody("gpt-4o-mini", turns, systemPrompt = "시스템", maxTokens = 1024, temperature = 0.5))
        assertEquals("gpt-4o-mini", root["model"])
        val messages = root["messages"] as List<*>
        assertEquals(4, messages.size)
        val system = messages[0] as Map<*, *>
        assertEquals("system", system["role"])
        assertEquals("시스템", system["content"])
        assertEquals("user", (messages[1] as Map<*, *>)["role"])
        assertEquals("assistant", (messages[2] as Map<*, *>)["role"])
        assertEquals("오늘 할 일 정리해 줘", (messages[3] as Map<*, *>)["content"])
        assertEquals(1024L, (root["max_tokens"] as Number).toLong())
        assertTrue(root.containsKey("temperature"))
        assertFalse(root.containsKey("max_completion_tokens"))
    }

    @Test
    fun openAiBody_usesMaxCompletionTokensForReasoningModels() {
        assertTrue(ApiPayloads.isOpenAiReasoningModel("o3-mini"))
        assertTrue(ApiPayloads.isOpenAiReasoningModel("o1"))
        assertTrue(ApiPayloads.isOpenAiReasoningModel("gpt-5-mini"))
        assertFalse(ApiPayloads.isOpenAiReasoningModel("gpt-4o"))

        val root = parse(ApiPayloads.openAiBody("o3-mini", turns, maxTokens = 900))
        assertEquals(900L, (root["max_completion_tokens"] as Number).toLong())
        assertFalse(root.containsKey("max_tokens"))
        assertFalse(root.containsKey("temperature"))
    }

    @Test
    fun claudeBody_splitsSystemAndMessages() {
        val root = parse(ApiPayloads.claudeBody("claude-sonnet-4-5", turns, systemPrompt = "시스템", maxTokens = 2048))
        assertEquals("claude-sonnet-4-5", root["model"])
        assertEquals("시스템", root["system"])
        assertEquals(2048L, (root["max_tokens"] as Number).toLong())
        val messages = root["messages"] as List<*>
        assertEquals(3, messages.size)
        assertEquals("user", (messages[0] as Map<*, *>)["role"])
        assertEquals("assistant", (messages[1] as Map<*, *>)["role"])
    }

    @Test
    fun claudeBody_prependsUserTurnWhenConversationStartsWithAssistant() {
        val root = parse(ApiPayloads.claudeBody("claude-sonnet-4-5", listOf(ChatTurn.assistant("먼저 말함"))))
        val messages = root["messages"] as List<*>
        assertEquals(2, messages.size)
        assertEquals("user", (messages[0] as Map<*, *>)["role"])
        assertEquals("assistant", (messages[1] as Map<*, *>)["role"])
    }

    @Test
    fun geminiProvider_defaultModelAndChipsUseCurrentModels() {
        assertEquals("gemini-3.8-flash", AiProvider.GEMINI.defaultModel)
        assertEquals(
            listOf("gemini-3.8-flash", "gemini-helium", "gemini-4-hydrogen", "gemini-3.5-flash-lite"),
            AiProvider.GEMINI.modelChips,
        )
        assertFalse(AiProvider.GEMINI.modelChips.any { it.startsWith("gemini-2.5") })
    }

    @Test
    fun testConnectionTokenBudgetAllowsThinkingModels() {
        assertEquals(1024, ApiPayloads.TEST_MAX_OUTPUT_TOKENS)
        assertTrue(ApiPayloads.TEST_MAX_OUTPUT_TOKENS > 32)
    }

    @Test
    fun builders_escapeQuotesAndNewlinesInUserText() {
        val tricky = "그는 \"좋아\"라고 말했다\n둘째 줄 \\ 백슬래시"
        val gemini = parse(ApiPayloads.geminiBody(listOf(ChatTurn.user(tricky))))
        val part = ((gemini["contents"] as List<*>)[0] as Map<*, *>)["parts"] as List<*>
        assertEquals(tricky, (part[0] as Map<*, *>)["text"])

        val claude = parse(ApiPayloads.claudeBody("claude-sonnet-4-5", listOf(ChatTurn.user(tricky))))
        val msg = (claude["messages"] as List<*>)[0] as Map<*, *>
        assertEquals(tricky, msg["content"])

        val openAi = parse(ApiPayloads.openAiBody("gpt-4o", listOf(ChatTurn.user(tricky))))
        val oMsg = (openAi["messages"] as List<*>)[0] as Map<*, *>
        assertEquals(tricky, oMsg["content"])
        assertNotNull(oMsg["content"])
    }
}
