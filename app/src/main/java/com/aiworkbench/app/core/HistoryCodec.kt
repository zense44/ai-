package com.aiworkbench.app.core

/**
 * 보관함 JSON 직렬화/역직렬화. 파일 입출력·Android API 와 무관한 순수 Kotlin 이라
 * JVM 단위 테스트에서 그대로 검증한다.
 *
 * 형식: {"version":1,"items":[{...기록...}, ...]}
 */
object HistoryCodec {
    const val VERSION = 1

    fun encode(entries: List<HistoryEntry>): String =
        MiniJson.stringify(
            linkedMapOf(
                "version" to VERSION,
                "items" to entries.map { it.toJson() },
            )
        )

    fun decode(text: String): List<HistoryEntry> {
        if (text.isBlank()) return emptyList()
        val root = MiniJson.parseOrNull(text) as? Map<*, *> ?: return emptyList()
        val items = root.jsonArray("items") ?: return emptyList()
        return items.mapNotNull { raw -> (raw as? Map<*, *>)?.let { parseEntry(it) } }
    }

    private fun parseEntry(map: Map<*, *>): HistoryEntry? = when (map.jsonString("type")) {
        HistoryKind.CHAT.id -> parseChat(map)
        HistoryKind.COMPARE.id -> parseCompare(map)
        HistoryKind.DIVISION.id -> parseDivision(map)
        else -> null
    }

    private fun parseChat(m: Map<*, *>): ChatRecord? {
        val id = m.jsonString("id").ifBlank { return null }
        val providerId = m.jsonString("providerId").ifBlank { AiProvider.GEMINI.id }
        val messages = m.jsonArray("messages").orEmpty().mapNotNull { raw ->
            val mm = raw as? Map<*, *> ?: return@mapNotNull null
            ChatMessage(
                id = mm.jsonString("id"),
                role = mm.jsonString("role", ChatTurn.ROLE_USER),
                text = mm.jsonString("text"),
                providerId = mm.jsonString("providerId").ifBlank { null },
                model = mm.jsonString("model").ifBlank { null },
                timestamp = mm.jsonLong("timestamp"),
                latencyMs = (mm["latencyMs"] as? Number)?.toLong(),
                failed = mm.jsonBool("failed"),
                error = mm.jsonString("error").ifBlank { null },
            )
        }
        return ChatRecord(
            id = id,
            title = m.jsonString("title").ifBlank { "1:1 대화" },
            providerId = providerId,
            model = m.jsonString("model"),
            messages = messages,
            createdAt = m.jsonLong("createdAt"),
            updatedAt = m.jsonLong("updatedAt"),
            favorite = m.jsonBool("favorite"),
        )
    }

    private fun parseCompare(m: Map<*, *>): CompareRecord? {
        val id = m.jsonString("id").ifBlank { return null }
        val entries = m.jsonArray("entries").orEmpty().mapNotNull { raw ->
            val e = raw as? Map<*, *> ?: return@mapNotNull null
            val providerId = e.jsonString("providerId")
            if (AiProvider.fromId(providerId) == null) return@mapNotNull null
            CompareEntry(
                providerId = providerId,
                model = e.jsonString("model"),
                ok = e.jsonBool("ok"),
                text = e.jsonString("text"),
                error = e.jsonString("error").ifBlank { null },
                latencyMs = (e["latencyMs"] as? Number)?.toLong(),
                totalTokens = (e["totalTokens"] as? Number)?.toInt(),
                keyMissing = e.jsonBool("keyMissing"),
            )
        }
        return CompareRecord(
            id = id,
            prompt = m.jsonString("prompt"),
            entries = entries,
            createdAt = m.jsonLong("createdAt"),
            updatedAt = m.jsonLong("updatedAt"),
            favorite = m.jsonBool("favorite"),
        )
    }

    private fun parseDivision(m: Map<*, *>): DivisionRecord? {
        val id = m.jsonString("id").ifBlank { return null }
        val stages = m.jsonArray("stages").orEmpty().mapNotNull { raw ->
            val s = raw as? Map<*, *> ?: return@mapNotNull null
            val providerId = s.jsonString("providerId").ifBlank { AiProvider.GEMINI.id }
            DivisionStageResult(
                index = s.jsonInt("index"),
                title = s.jsonString("title"),
                providerId = providerId,
                model = s.jsonString("model"),
                status = s.jsonString("status", DivisionStageStatus.PENDING.id),
                text = s.jsonString("text"),
                error = s.jsonString("error").ifBlank { null },
                note = s.jsonString("note").ifBlank { null },
                latencyMs = (s["latencyMs"] as? Number)?.toLong(),
                totalTokens = (s["totalTokens"] as? Number)?.toInt(),
            )
        }
        return DivisionRecord(
            id = id,
            topic = m.jsonString("topic"),
            stages = stages,
            finalReport = m.jsonString("finalReport"),
            createdAt = m.jsonLong("createdAt"),
            updatedAt = m.jsonLong("updatedAt"),
            favorite = m.jsonBool("favorite"),
        )
    }
}
