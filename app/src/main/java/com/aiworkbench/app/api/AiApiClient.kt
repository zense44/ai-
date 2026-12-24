package com.aiworkbench.app.api

import com.aiworkbench.app.core.ApiErrors
import com.aiworkbench.app.core.AiProvider
import com.aiworkbench.app.core.ApiPayloads
import com.aiworkbench.app.core.ApiResponseParser
import com.aiworkbench.app.core.ChatTurn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import kotlin.math.max

/** 한 번의 API 호출 결과. 실패해도 예외 대신 이 값으로 돌려준다. */
data class ApiCallResult(
    val provider: AiProvider,
    val model: String,
    val ok: Boolean,
    val text: String = "",
    val latencyMs: Long = 0L,
    val totalTokens: Int? = null,
    val finishReason: String? = null,
    val httpCode: Int? = null,
    val errorMessage: String? = null,
    val keyMissing: Boolean = false,
) {
    val charCount: Int get() = text.length
}

/** 한 AI로 보낼 요청 한 묶음. */
data class ProviderRequest(
    val provider: AiProvider,
    val model: String,
    val apiKey: String,
    val turns: List<ChatTurn>,
    val systemPrompt: String? = null,
    val maxOutputTokens: Int = ApiPayloads.DEFAULT_MAX_OUTPUT_TOKENS,
    val temperature: Double = ApiPayloads.DEFAULT_TEMPERATURE,
)

/**
 * Gemini · OpenAI · Anthropic REST 호출 클라이언트.
 *
 * - 키가 없으면 네트워크를 타지 않고 keyMissing 결과를 돌려준다.
 * - 성공하면 본문·응답 시간(ms)·토큰(응답에 있으면)을 함께 돌려준다.
 * - 실패하면 [ApiErrors] 의 한국어 안내 문장을 errorMessage 에 담는다.
 */
class AiApiClient(private val client: OkHttpClient = defaultClient()) {

    suspend fun send(request: ProviderRequest): ApiCallResult = withContext(Dispatchers.IO) {
        val provider = request.provider
        val model = request.model.trim().ifBlank { provider.defaultModel }
        if (request.apiKey.isBlank()) {
            return@withContext ApiCallResult(
                provider = provider,
                model = model,
                ok = false,
                keyMissing = true,
                errorMessage = missingKeyMessage(provider),
            )
        }
        if (request.turns.none { it.text.isNotBlank() }) {
            return@withContext ApiCallResult(
                provider = provider,
                model = model,
                ok = false,
                errorMessage = "보낼 내용이 비어 있어요.",
            )
        }
        val started = System.nanoTime()
        try {
            val httpRequest = buildRequest(request, model)
            client.newCall(httpRequest).execute().use { response ->
                val latency = elapsedMs(started)
                val raw = runCatching { response.body?.string() }.getOrNull().orEmpty()
                if (!response.isSuccessful) {
                    ApiCallResult(
                        provider = provider,
                        model = model,
                        ok = false,
                        latencyMs = latency,
                        httpCode = response.code,
                        errorMessage = ApiErrors.message(provider, response.code, raw),
                    )
                } else {
                    val parsed = ApiResponseParser.parse(provider, raw)
                    val text = parsed?.text.orEmpty()
                    if (text.isBlank()) {
                        val reason = ApiResponseParser.finishReasonLabel(parsed?.finishReason)
                        ApiCallResult(
                            provider = provider,
                            model = model,
                            ok = false,
                            latencyMs = latency,
                            totalTokens = parsed?.totalTokens,
                            finishReason = parsed?.finishReason,
                            httpCode = response.code,
                            errorMessage = if (reason != null) {
                                "${provider.label}가 빈 응답을 돌려줬어요 ($reason)."
                            } else {
                                "${provider.label} 응답을 읽지 못했어요."
                            },
                        )
                    } else {
                        ApiCallResult(
                            provider = provider,
                            model = model,
                            ok = true,
                            text = text,
                            latencyMs = latency,
                            totalTokens = parsed?.totalTokens,
                            finishReason = parsed?.finishReason,
                            httpCode = response.code,
                        )
                    }
                }
            }
        } catch (t: Throwable) {
            val latency = elapsedMs(started)
            ApiCallResult(
                provider = provider,
                model = model,
                ok = false,
                latencyMs = latency,
                errorMessage = ApiErrors.message(
                    provider = provider,
                    httpCode = null,
                    rawBody = null,
                    networkDetail = t.message ?: t.javaClass.simpleName,
                ),
            )
        }
    }

    private fun buildRequest(request: ProviderRequest, model: String): Request {
        val provider = request.provider
        val apiKey = request.apiKey.trim()
        val jsonBody = when (provider) {
            AiProvider.GEMINI -> ApiPayloads.geminiBody(
                turns = request.turns,
                systemPrompt = request.systemPrompt,
                maxOutputTokens = request.maxOutputTokens,
                temperature = request.temperature,
            )
            AiProvider.CHATGPT -> ApiPayloads.openAiBody(
                model = model,
                turns = request.turns,
                systemPrompt = request.systemPrompt,
                maxTokens = request.maxOutputTokens,
                temperature = request.temperature,
            )
            AiProvider.CLAUDE -> ApiPayloads.claudeBody(
                model = model,
                turns = request.turns,
                systemPrompt = request.systemPrompt,
                maxTokens = request.maxOutputTokens,
                temperature = request.temperature,
            )
        }
        val builder = Request.Builder()
            .header("Content-Type", "application/json")
            .post(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
        when (provider) {
            AiProvider.GEMINI -> builder
                .url("$GEMINI_BASE/models/$model:generateContent")
                .header("x-goog-api-key", apiKey)
            AiProvider.CHATGPT -> builder
                .url(OPENAI_URL)
                .header("Authorization", "Bearer $apiKey")
            AiProvider.CLAUDE -> builder
                .url(CLAUDE_URL)
                .header("x-api-key", apiKey)
                .header("anthropic-version", ANTHROPIC_VERSION)
        }
        return builder.build()
    }

    /** 설정 탭의 '연결 테스트' — 아주 짧은 요청 한 번으로 키·모델·네트워크를 함께 확인한다. */
    suspend fun testConnection(provider: AiProvider, model: String, apiKey: String): ApiCallResult =
        send(
            ProviderRequest(
                provider = provider,
                model = model,
                apiKey = apiKey,
                turns = listOf(ChatTurn.user(ApiPayloads.TEST_PROMPT)),
                systemPrompt = null,
                maxOutputTokens = ApiPayloads.TEST_MAX_OUTPUT_TOKENS,
                temperature = 0.0,
            )
        )

    private fun elapsedMs(startedNanos: Long): Long = max(0L, (System.nanoTime() - startedNanos) / 1_000_000L)

    companion object {
        private const val GEMINI_BASE = "https://generativelanguage.googleapis.com/v1beta"
        private const val OPENAI_URL = "https://api.openai.com/v1/chat/completions"
        private const val CLAUDE_URL = "https://api.anthropic.com/v1/messages"
        private const val ANTHROPIC_VERSION = "2023-06-01"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun missingKeyMessage(provider: AiProvider): String =
            "${provider.label} API 키가 등록되지 않았어요. 설정 탭에서 키를 입력하면 사용할 수 있어요."

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }
}
