package com.aiworkbench.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiResponseParserTest {

    @Test
    fun parseGemini_joinsPartsAndReadsUsage() {
        val raw = """
            {
              "candidates": [{
                "content": {"role": "model", "parts": [{"text": "첫 줄"}, {"text": "\n둘째 줄"}]},
                "finishReason": "STOP"
              }],
              "usageMetadata": {"promptTokenCount": 12, "candidatesTokenCount": 34, "totalTokenCount": 46}
            }
        """.trimIndent()
        val parsed = ApiResponseParser.parse(AiProvider.GEMINI, raw)
        assertNotNull(parsed)
        assertEquals("첫 줄\n둘째 줄", parsed!!.text)
        assertEquals(46, parsed.totalTokens)
        assertEquals(12, parsed.promptTokens)
        assertEquals(34, parsed.outputTokens)
        assertEquals("STOP", parsed.finishReason)
    }

    @Test
    fun parseGemini_blockedReturnsEmptyTextWithBlockReason() {
        val raw = """{"promptFeedback":{"blockReason":"SAFETY"}}"""
        val parsed = ApiResponseParser.parse(AiProvider.GEMINI, raw)
        assertNotNull(parsed)
        assertEquals("", parsed!!.text)
        assertEquals("SAFETY", parsed.finishReason)
    }

    @Test
    fun parseOpenAi_readsChoicesAndUsage() {
        val raw = """
            {
              "choices": [{"message": {"role": "assistant", "content": "안녕하세요"}, "finish_reason": "stop"}],
              "usage": {"prompt_tokens": 8, "completion_tokens": 9, "total_tokens": 17}
            }
        """.trimIndent()
        val parsed = ApiResponseParser.parse(AiProvider.CHATGPT, raw)
        assertNotNull(parsed)
        assertEquals("안녕하세요", parsed!!.text)
        assertEquals(17, parsed.totalTokens)
        assertEquals(8, parsed.promptTokens)
        assertEquals(9, parsed.outputTokens)
        assertEquals("stop", parsed.finishReason)
    }

    @Test
    fun parseOpenAi_readsContentPartsList() {
        val raw = """{"choices":[{"message":{"content":[{"type":"text","text":"가"},{"type":"text","text":"나"}]}}]}"""
        val parsed = ApiResponseParser.parse(AiProvider.CHATGPT, raw)
        assertEquals("가나", parsed!!.text)
        assertNull(parsed.totalTokens)
    }

    @Test
    fun parseClaude_joinsTextBlocksAndSumsUsage() {
        val raw = """
            {
              "content": [
                {"type": "thinking", "thinking": "내부 사고"},
                {"type": "text", "text": "본문 A"},
                {"type": "text", "text": "본문 B"}
              ],
              "stop_reason": "end_turn",
              "usage": {"input_tokens": 20, "output_tokens": 30}
            }
        """.trimIndent()
        val parsed = ApiResponseParser.parse(AiProvider.CLAUDE, raw)
        assertNotNull(parsed)
        assertEquals("본문 A본문 B", parsed!!.text)
        assertEquals(50, parsed.totalTokens)
        assertEquals(20, parsed.promptTokens)
        assertEquals(30, parsed.outputTokens)
        assertEquals("end_turn", parsed.finishReason)
    }

    @Test
    fun parse_returnsNullForInvalidOrBlankBody() {
        assertNull(ApiResponseParser.parse(AiProvider.GEMINI, "<html>error</html>"))
        assertNull(ApiResponseParser.parse(AiProvider.CHATGPT, ""))
        assertNull(ApiResponseParser.parse(AiProvider.CLAUDE, null))
    }

    @Test
    fun extractErrorMessage_readsErrorFieldForAllProviders() {
        assertEquals(
            "API key not valid",
            ApiResponseParser.extractErrorMessage("""{"error":{"code":400,"message":"API key not valid","status":"INVALID_ARGUMENT"}}"""),
        )
        assertEquals(
            "Incorrect API key provided",
            ApiResponseParser.extractErrorMessage("""{"error":{"message":"Incorrect API key provided","type":"invalid_request_error"}}"""),
        )
        assertEquals(
            "overloaded_error",
            ApiResponseParser.extractErrorMessage("""{"type":"error","error":{"type":"overloaded_error","message":"overloaded_error"}}"""),
        )
        assertNull(ApiResponseParser.extractErrorMessage("<html>nope</html>"))
        assertEquals(
            "RESOURCE_EXHAUSTED",
            ApiResponseParser.extractErrorMessage("""{"error":{"status":"RESOURCE_EXHAUSTED"}}"""),
        )
    }

    @Test
    fun finishReasonLabel_mapsKnownReasons() {
        assertEquals("출력 한도 도달", ApiResponseParser.finishReasonLabel("MAX_TOKENS"))
        assertEquals("안전 필터 차단", ApiResponseParser.finishReasonLabel("SAFETY"))
        assertEquals("안전 필터 차단", ApiResponseParser.finishReasonLabel("content_filter"))
        assertEquals("정상 종료", ApiResponseParser.finishReasonLabel("end_turn"))
        assertEquals("정상 종료", ApiResponseParser.finishReasonLabel("STOP"))
        assertEquals("WEIRD", ApiResponseParser.finishReasonLabel("WEIRD"))
        assertNull(ApiResponseParser.finishReasonLabel("  "))
    }

    @Test
    fun parserHandlesKoreanAndEmojiText() {
        val raw = """{"choices":[{"message":{"content":"좋아요 👍 한글도 그대로"}}]}"""
        val parsed = ApiResponseParser.parse(AiProvider.CHATGPT, raw)
        assertTrue(parsed!!.text == "좋아요 👍 한글도 그대로")
    }
}
