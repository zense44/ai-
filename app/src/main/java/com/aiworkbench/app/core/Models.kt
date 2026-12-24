package com.aiworkbench.app.core

/** 한 번의 대화 발화. role 은 "user" 또는 "assistant". */
data class ChatTurn(
    val role: String,
    val text: String,
) {
    val isUser: Boolean get() = role == ROLE_USER

    companion object {
        const val ROLE_USER = "user"
        const val ROLE_ASSISTANT = "assistant"

        fun user(text: String) = ChatTurn(ROLE_USER, text)
        fun assistant(text: String) = ChatTurn(ROLE_ASSISTANT, text)
    }
}

/** 1:1 대화의 메시지 한 줄. 실패한 assistant 메시지는 API 재전송 대상에서 빠진다. */
data class ChatMessage(
    val id: String,
    val role: String,
    val text: String,
    val providerId: String? = null,
    val model: String? = null,
    val timestamp: Long = 0L,
    val latencyMs: Long? = null,
    val failed: Boolean = false,
    val error: String? = null,
) {
    val isUser: Boolean get() = role == ChatTurn.ROLE_USER
    val isAssistant: Boolean get() = role == ChatTurn.ROLE_ASSISTANT

    /** API 로 다시 보낼 수 있는 발화인지 (사용자 발화 또는 성공한 AI 응답). */
    val isSendable: Boolean get() = text.isNotBlank() && !failed

    fun toTurn(): ChatTurn = ChatTurn(role = if (isUser) ChatTurn.ROLE_USER else ChatTurn.ROLE_ASSISTANT, text = text)
}

/** 동시 비교에서 AI 한 곳의 응답. */
data class CompareEntry(
    val providerId: String,
    val model: String,
    val ok: Boolean = false,
    val text: String = "",
    val error: String? = null,
    val latencyMs: Long? = null,
    val totalTokens: Int? = null,
    val keyMissing: Boolean = false,
) {
    val charCount: Int get() = text.length
    val provider: AiProvider get() = AiProvider.fromId(providerId) ?: AiProvider.GEMINI
}

/** 3AI 분업 단계 상태. */
enum class DivisionStageStatus(
    val id: String,
    val label: String,
) {
    PENDING("pending", "대기"),
    RUNNING("running", "진행 중"),
    DONE("done", "완료"),
    FAILED("failed", "실패"),
    SKIPPED("skipped", "건너뜀"),
    ;

    companion object {
        fun fromId(id: String?): DivisionStageStatus =
            entries.firstOrNull { it.id == id } ?: PENDING
    }
}

/** 3AI 분업에서 한 단계(조사 / 검증·리스크 / 정리·최종안)의 결과. */
data class DivisionStageResult(
    val index: Int,
    val title: String,
    val providerId: String,
    val model: String,
    val status: String = DivisionStageStatus.PENDING.id,
    val text: String = "",
    val error: String? = null,
    val note: String? = null,
    val latencyMs: Long? = null,
    val totalTokens: Int? = null,
) {
    val statusEnum: DivisionStageStatus get() = DivisionStageStatus.fromId(status)
    val ok: Boolean get() = status == DivisionStageStatus.DONE.id
    val skipped: Boolean get() = status == DivisionStageStatus.SKIPPED.id
    val failed: Boolean get() = status == DivisionStageStatus.FAILED.id
    val provider: AiProvider get() = AiProvider.fromId(providerId) ?: AiProvider.GEMINI
    val stageLabel: String get() = "$index 단계 · $title"
}

/** 사용자가 추가하는 사용자 지정 프롬프트 템플릿. */
data class PromptTemplate(
    val id: String,
    val title: String,
    val body: String,
    val builtIn: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

/** 설정 화면의 AI 연결 테스트 결과. */
data class ConnectionTestResult(
    val ok: Boolean,
    val message: String,
    val latencyMs: Long? = null,
)
