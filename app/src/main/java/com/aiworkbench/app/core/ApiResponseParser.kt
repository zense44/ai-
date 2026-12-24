package com.aiworkbench.app.core

/** 한 AI 응답에서 뽑아낸 본문과 사용량. */
data class ParsedResponse(
    val text: String,
    val totalTokens: Int? = null,
    val promptTokens: Int? = null,
    val outputTokens: Int? = null,
    val finishReason: String? = null,
)

/**
 * Gemini / OpenAI / Anthropic 응답 JSON 파서.
 * Android `org.json` 대신 [MiniJson] 을 써서 로컬 JVM 단위 테스트에서 그대로 돌아간다.
 */
object ApiResponseParser {

    fun parse(provider: AiProvider, raw: String?): ParsedResponse? {
        if (raw.isNullOrBlank()) return null
        val root = MiniJson.parseOrNull(raw) as? Map<*, *> ?: return null
        return when (provider) {
            AiProvider.GEMINI -> parseGemini(root)
            AiProvider.CHATGPT -> parseOpenAi(root)
            AiProvider.CLAUDE -> parseClaude(root)
        }
    }

    private fun parseInt(value: Any?): Int? = (value as? Number)?.toInt()

    private fun parseGemini(root: Map<*, *>): ParsedResponse? {
        val usage = root.jsonObject("usageMetadata")
        val promptTokens = parseInt(usage?.get("promptTokenCount"))
        val outTokens = parseInt(usage?.get("candidatesTokenCount"))
        val total = parseInt(usage?.get("totalTokenCount"))

        val candidates = root.jsonArray("candidates")
        val first = candidates?.firstOrNull() as? Map<*, *>
        if (first == null) {
            val blockReason = root.jsonObject("promptFeedback")?.jsonString("blockReason").orEmpty().ifBlank { null }
            return ParsedResponse(text = "", total, promptTokens, outTokens, blockReason)
        }
        val parts = first.jsonObject("content")?.jsonArray("parts").orEmpty()
        val text = buildString {
            for (part in parts) {
                val partText = (part as? Map<*, *>)?.jsonString("text")
                if (!partText.isNullOrEmpty()) append(partText)
            }
        }
        val finish = first.jsonString("finishReason").ifBlank { null }
        return ParsedResponse(
            text = text.trim(),
            totalTokens = total,
            promptTokens = promptTokens,
            outputTokens = outTokens,
            finishReason = finish,
        )
    }

    private fun parseOpenAi(root: Map<*, *>): ParsedResponse? {
        val usage = root.jsonObject("usage")
        val promptTokens = parseInt(usage?.get("prompt_tokens"))
        val outTokens = parseInt(usage?.get("completion_tokens"))
        val total = parseInt(usage?.get("total_tokens"))

        val first = root.jsonArray("choices")?.firstOrNull() as? Map<*, *>
            ?: return ParsedResponse(text = "", total, promptTokens, outTokens, null)
        val content = first.jsonObject("message")?.get("content")
        val text = when (content) {
            is String -> content
            is List<*> -> content.filterIsInstance<Map<*, *>>()
                .mapNotNull { it.jsonString("text").ifBlank { null } }
                .joinToString("")
            else -> ""
        }
        val finish = first.jsonString("finish_reason").ifBlank { null }
        return ParsedResponse(text.trim(), total, promptTokens, outTokens, finish)
    }

    private fun parseClaude(root: Map<*, *>): ParsedResponse? {
        val usage = root.jsonObject("usage")
        val promptTokens = parseInt(usage?.get("input_tokens"))
        val outTokens = parseInt(usage?.get("output_tokens"))
        val total = if (promptTokens != null || outTokens != null) (promptTokens ?: 0) + (outTokens ?: 0) else null

        val blocks = root.jsonArray("content") ?: return ParsedResponse(text = "", total, promptTokens, outTokens, null)
        val text = buildString {
            for (raw in blocks) {
                val block = raw as? Map<*, *> ?: continue
                if (block.jsonString("type") == "text") append(block.jsonString("text"))
            }
        }
        val stop = root.jsonString("stop_reason").ifBlank { null }
        return ParsedResponse(text.trim(), total, promptTokens, outTokens, stop)
    }

    /** 오류 응답에서 한국어 안내에 곁들일 짧은 원인을 꺼낸다. (세 API 모두 error.message 형태) */
    fun extractErrorMessage(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val root = MiniJson.parseOrNull(raw) as? Map<*, *> ?: return null
        val error = root.jsonObject("error") ?: return null
        val message = error.jsonString("message").trim()
        if (message.isNotEmpty()) return message
        return error.jsonString("status").trim().ifBlank { null }
    }

    /** 빈 응답의 finishReason 을 사람이 읽을 한국어로. */
    fun finishReasonLabel(reason: String?): String? {
        val r = reason?.trim().orEmpty()
        if (r.isEmpty()) return null
        return when (r.uppercase()) {
            "STOP", "END_TURN", "STOP_SEQUENCE" -> "정상 종료"
            "MAX_TOKENS", "LENGTH" -> "출력 한도 도달"
            "SAFETY", "RECITATION", "BLOCKLIST", "PROHIBITED_CONTENT", "SPII", "CONTENT_FILTER", "REFUSAL" ->
                "안전 필터 차단"
            else -> r
        }
    }
}
