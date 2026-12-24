package com.aiworkbench.app.core

import org.junit.Assert.assertTrue
import org.junit.Test

class ApiErrorsTest {

    @Test
    fun networkFailureMentionsProviderAndNetwork() {
        val msg = ApiErrors.message(AiProvider.GEMINI, null, null, "Unable to resolve host")
        assertTrue(msg.contains("인터넷에 연결하지 못했어요"))
    }

    @Test
    fun timeoutIsExplained() {
        val msg = ApiErrors.message(AiProvider.CHATGPT, null, null, "request timed out")
        assertTrue(msg.contains("제한 시간"))
        assertTrue(msg.contains("ChatGPT"))
    }

    @Test
    fun unauthorizedMentionsKeyCheck() {
        val msg = ApiErrors.message(AiProvider.CLAUDE, 401, """{"error":{"message":"invalid x-api-key"}}""")
        assertTrue(msg.contains("API 키가 올바르지 않아요"))
        assertTrue(msg.contains("HTTP 401"))
        assertTrue(msg.contains("invalid x-api-key"))
    }

    @Test
    fun notFoundSuggestsModelCheck() {
        val msg = ApiErrors.message(AiProvider.GEMINI, 404, null)
        assertTrue(msg.contains("모델을 찾을 수 없어요"))
        assertTrue(msg.contains("HTTP 404"))
    }

    @Test
    fun rateLimitSuggestsRetryOrBilling() {
        val msg = ApiErrors.message(AiProvider.CHATGPT, 429, """{"error":{"message":"You exceeded your current quota"}}""")
        assertTrue(msg.contains("사용 한도에 걸렸어요"))
        assertTrue(msg.contains("결제·크레딧"))
        assertTrue(msg.contains("quota"))
    }

    @Test
    fun serverErrorsMentionStatusCode() {
        assertTrue(ApiErrors.message(AiProvider.GEMINI, 500, null).contains("HTTP 500"))
        assertTrue(ApiErrors.message(AiProvider.CLAUDE, 529, null).contains("혼잡"))
        assertTrue(ApiErrors.message(AiProvider.GEMINI, 503, null).contains("서버 오류"))
    }

    @Test
    fun forbiddenAndPayloadTooLargeHaveKoreanGuidance() {
        assertTrue(ApiErrors.message(AiProvider.CLAUDE, 403, null).contains("권한·결제"))
        assertTrue(ApiErrors.message(AiProvider.CHATGPT, 413, null).contains("너무 커요"))
    }

    @Test
    fun unknownCodeStillReturnsReadableSentence() {
        val msg = ApiErrors.message(AiProvider.CHATGPT, 418, null)
        assertTrue(msg.contains("HTTP 418"))
        assertTrue(msg.contains("ChatGPT"))
    }

    @Test
    fun errorDetailIsTruncated() {
        val long = "x".repeat(500)
        val msg = ApiErrors.message(AiProvider.GEMINI, 400, """{"error":{"message":"$long"}}""")
        assertTrue(msg.length < 500)
    }
}
