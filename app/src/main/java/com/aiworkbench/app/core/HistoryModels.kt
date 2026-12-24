package com.aiworkbench.app.core

/**
 * 보관함에 저장되는 기록 한 건. 대화 · 동시 비교 · 3AI 분업이 같은 목록에 섞여 들어간다.
 * JSON 직렬화는 [HistoryCodec] 가 담당하고, 각 레코드가 자기 [toJson] 을 안다.
 */
sealed interface HistoryEntry {
    val id: String
    val kind: HistoryKind
    val title: String
    val createdAt: Long
    val updatedAt: Long
    val favorite: Boolean
    val providerIds: List<String>

    /** 목록 카드에 보여 줄 한두 줄 미리보기. */
    val preview: String

    /** 검색에 쓰는 전체 텍스트(제목 + 본문). */
    val searchableText: String

    fun withFavorite(value: Boolean): HistoryEntry

    fun toJson(): Map<String, Any?>
}

/** 1:1 대화 기록. */
data class ChatRecord(
    override val id: String,
    override val title: String,
    val providerId: String,
    val model: String,
    val messages: List<ChatMessage>,
    override val createdAt: Long,
    override val updatedAt: Long,
    override val favorite: Boolean = false,
) : HistoryEntry {
    override val kind: HistoryKind get() = HistoryKind.CHAT
    override val providerIds: List<String> get() = listOf(providerId)
    override val preview: String
        get() = messages.lastOrNull { it.isAssistant && !it.failed && it.text.isNotBlank() }?.text?.take(160)
            ?: messages.lastOrNull { it.text.isNotBlank() }?.text?.take(160)
            ?: "아직 메시지가 없어요"
    override val searchableText: String
        get() = buildString {
            append(title)
            for (m in messages) {
                append(' ').append(m.text)
            }
        }

    val provider: AiProvider get() = AiProvider.fromId(providerId) ?: AiProvider.GEMINI
    val lastAssistant: ChatMessage? get() = messages.lastOrNull { it.isAssistant }
    val lastUser: ChatMessage? get() = messages.lastOrNull { it.isUser }

    /** API 로 보낼 대화 문맥 (실패한 응답 제외). */
    fun contextTurns(): List<ChatTurn> = messages.filter { it.isSendable }.map { it.toTurn() }

    override fun withFavorite(value: Boolean): ChatRecord = copy(favorite = value)

    override fun toJson(): Map<String, Any?> = linkedMapOf(
        "type" to HistoryKind.CHAT.id,
        "id" to id,
        "title" to title,
        "providerId" to providerId,
        "model" to model,
        "messages" to messages.map { m ->
            linkedMapOf(
                "id" to m.id,
                "role" to m.role,
                "text" to m.text,
                "providerId" to m.providerId,
                "model" to m.model,
                "timestamp" to m.timestamp,
                "latencyMs" to m.latencyMs,
                "failed" to m.failed,
                "error" to m.error,
            )
        },
        "createdAt" to createdAt,
        "updatedAt" to updatedAt,
        "favorite" to favorite,
    )
}

/** 동시 비교 기록. */
data class CompareRecord(
    override val id: String,
    val prompt: String,
    val entries: List<CompareEntry>,
    override val createdAt: Long,
    override val updatedAt: Long,
    override val favorite: Boolean = false,
) : HistoryEntry {
    override val kind: HistoryKind get() = HistoryKind.COMPARE
    override val title: String
        get() = prompt.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }?.take(60) ?: "동시 비교"
    override val providerIds: List<String> get() = entries.map { it.providerId }
    override val preview: String
        get() = entries.firstOrNull { it.ok && it.text.isNotBlank() }?.text?.take(160)
            ?: entries.firstOrNull { it.error != null }?.error?.take(160)
            ?: "응답을 기다리는 중이에요"
    override val searchableText: String
        get() = buildString {
            append(prompt)
            for (e in entries) {
                append(' ').append(e.text)
                if (e.error != null) append(' ').append(e.error)
            }
        }

    val okCount: Int get() = entries.count { it.ok }

    override fun withFavorite(value: Boolean): CompareRecord = copy(favorite = value)

    override fun toJson(): Map<String, Any?> = linkedMapOf(
        "type" to HistoryKind.COMPARE.id,
        "id" to id,
        "prompt" to prompt,
        "entries" to entries.map { e ->
            linkedMapOf(
                "providerId" to e.providerId,
                "model" to e.model,
                "ok" to e.ok,
                "text" to e.text,
                "error" to e.error,
                "latencyMs" to e.latencyMs,
                "totalTokens" to e.totalTokens,
                "keyMissing" to e.keyMissing,
            )
        },
        "createdAt" to createdAt,
        "updatedAt" to updatedAt,
        "favorite" to favorite,
    )
}

/** 3AI 분업 기록. */
data class DivisionRecord(
    override val id: String,
    val topic: String,
    val stages: List<DivisionStageResult>,
    val finalReport: String,
    override val createdAt: Long,
    override val updatedAt: Long,
    override val favorite: Boolean = false,
) : HistoryEntry {
    override val kind: HistoryKind get() = HistoryKind.DIVISION
    override val title: String
        get() = topic.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }?.take(60) ?: "3AI 분업"
    override val providerIds: List<String> get() = stages.map { it.providerId }.distinct()
    override val preview: String
        get() = finalReport.take(160).ifBlank { stages.lastOrNull { it.text.isNotBlank() }?.text?.take(160) ?: "아직 결과가 없어요" }
    override val searchableText: String
        get() = buildString {
            append(topic)
            for (s in stages) {
                append(' ').append(s.text)
                if (s.error != null) append(' ').append(s.error)
                if (s.note != null) append(' ').append(s.note)
            }
            append(' ').append(finalReport)
        }

    val doneCount: Int get() = stages.count { it.ok }

    override fun withFavorite(value: Boolean): DivisionRecord = copy(favorite = value)

    override fun toJson(): Map<String, Any?> = linkedMapOf(
        "type" to HistoryKind.DIVISION.id,
        "id" to id,
        "topic" to topic,
        "stages" to stages.map { s ->
            linkedMapOf(
                "index" to s.index,
                "title" to s.title,
                "providerId" to s.providerId,
                "model" to s.model,
                "status" to s.status,
                "text" to s.text,
                "error" to s.error,
                "note" to s.note,
                "latencyMs" to s.latencyMs,
                "totalTokens" to s.totalTokens,
            )
        },
        "finalReport" to finalReport,
        "createdAt" to createdAt,
        "updatedAt" to updatedAt,
        "favorite" to favorite,
    )
}
