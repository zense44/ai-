package com.aiworkbench.app.core

import java.util.Locale

/**
 * 세 AI 의 REST 요청 본문을 만든다. 모두 순수 Kotlin 이라 단위 테스트로 본문 모양을 고정한다.
 *
 * - Gemini   : POST /v1beta/models/{model}:generateContent (contents / systemInstruction / generationConfig)
 * - OpenAI   : POST /v1/chat/completions (messages, reasoning 모델은 max_completion_tokens)
 * - Anthropic: POST /v1/messages (messages, system 분리, max_tokens 필수)
 */
object ApiPayloads {
    const val DEFAULT_MAX_OUTPUT_TOKENS = 2048
    const val TEST_MAX_OUTPUT_TOKENS = 1024
    const val DEFAULT_TEMPERATURE = 0.7
    const val TEST_PROMPT = "연결 테스트입니다. '연결됨'이라고만 짧게 답하세요."

    const val SYSTEM_PROMPT_COMPARE =
        "당신은 사용자의 업무를 돕는 유능한 AI입니다. 질문에 한국어로 정확하고 실용적으로 답하세요. " +
            "서론은 짧게, 핵심은 구조화해서 답하세요."

    const val SYSTEM_PROMPT_CHAT =
        "당신은 사용자의 업무를 돕는 유능한 AI 대화 상대입니다. 한국어로 친절하지만 군더더기 없이 답하세요."

    /** 같은 role 이 연달아 오면 하나로 합친다. (Anthropic 은 user/assistant 교대가 필수) */
    fun normalizeTurns(turns: List<ChatTurn>): List<ChatTurn> {
        val out = ArrayList<ChatTurn>()
        for (turn in turns) {
            if (turn.text.isBlank()) continue
            val role = if (turn.isUser) ChatTurn.ROLE_USER else ChatTurn.ROLE_ASSISTANT
            val last = out.lastOrNull()
            if (last != null && last.role == role) {
                out[out.size - 1] = ChatTurn(role, last.text + "\n\n" + turn.text)
            } else {
                out.add(ChatTurn(role, turn.text))
            }
        }
        return out
    }

    fun geminiBody(
        turns: List<ChatTurn>,
        systemPrompt: String? = null,
        maxOutputTokens: Int = DEFAULT_MAX_OUTPUT_TOKENS,
        temperature: Double = DEFAULT_TEMPERATURE,
    ): String {
        val contents = normalizeTurns(turns).map { turn ->
            linkedMapOf<String, Any?>(
                "role" to if (turn.isUser) "user" else "model",
                "parts" to listOf(mapOf("text" to turn.text)),
            )
        }
        val root = linkedMapOf<String, Any?>()
        root["contents"] = contents
        val sys = systemPrompt?.trim().orEmpty()
        if (sys.isNotEmpty()) {
            root["systemInstruction"] = linkedMapOf<String, Any?>(
                "parts" to listOf(mapOf("text" to sys)),
            )
        }
        root["generationConfig"] = linkedMapOf<String, Any?>(
            "temperature" to temperature,
            "maxOutputTokens" to maxOutputTokens.coerceAtLeast(1),
        )
        return MiniJson.stringify(root)
    }

    /** OpenAI 추론 모델(o1/o3/o4/gpt-5 계열)은 max_tokens·temperature 를 거부한다. */
    fun isOpenAiReasoningModel(model: String): Boolean {
        val m = model.trim().lowercase(Locale.ROOT)
        return m.startsWith("o1") || m.startsWith("o3") || m.startsWith("o4") || m.startsWith("gpt-5")
    }

    fun openAiBody(
        model: String,
        turns: List<ChatTurn>,
        systemPrompt: String? = null,
        maxTokens: Int = DEFAULT_MAX_OUTPUT_TOKENS,
        temperature: Double = DEFAULT_TEMPERATURE,
    ): String {
        val messages = ArrayList<Map<String, Any?>>()
        val sys = systemPrompt?.trim().orEmpty()
        if (sys.isNotEmpty()) {
            messages.add(linkedMapOf("role" to "system", "content" to sys))
        }
        normalizeTurns(turns).forEach { turn ->
            messages.add(linkedMapOf("role" to turn.role, "content" to turn.text))
        }
        val cleanModel = model.trim().ifBlank { AiProvider.CHATGPT.defaultModel }
        val root = linkedMapOf<String, Any?>(
            "model" to cleanModel,
            "messages" to messages,
        )
        if (isOpenAiReasoningModel(cleanModel)) {
            root["max_completion_tokens"] = maxTokens.coerceAtLeast(1)
        } else {
            root["max_tokens"] = maxTokens.coerceAtLeast(1)
            root["temperature"] = temperature
        }
        return MiniJson.stringify(root)
    }

    fun claudeBody(
        model: String,
        turns: List<ChatTurn>,
        systemPrompt: String? = null,
        maxTokens: Int = DEFAULT_MAX_OUTPUT_TOKENS,
        temperature: Double = DEFAULT_TEMPERATURE,
    ): String {
        val normalized = normalizeTurns(turns).toMutableList()
        // Anthropic 은 첫 메시지가 user 여야 한다.
        if (normalized.isNotEmpty() && !normalized.first().isUser) {
            normalized.add(0, ChatTurn.user("이전 대화를 이어서 진행해 주세요."))
        }
        val messages = normalized.map { turn ->
            linkedMapOf<String, Any?>(
                "role" to if (turn.isUser) "user" else "assistant",
                "content" to turn.text,
            )
        }
        val cleanModel = model.trim().ifBlank { AiProvider.CLAUDE.defaultModel }
        val root = linkedMapOf<String, Any?>(
            "model" to cleanModel,
            "max_tokens" to maxTokens.coerceAtLeast(1),
            "messages" to messages,
            "temperature" to temperature.coerceIn(0.0, 1.0),
        )
        val sys = systemPrompt?.trim().orEmpty()
        if (sys.isNotEmpty()) root["system"] = sys
        return MiniJson.stringify(root)
    }
}
