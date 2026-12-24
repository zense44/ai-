package com.aiworkbench.app.core

/** 자주 쓰는 기본 프롬프트 템플릿과 사용자 템플릿 저장 코덱. */
object PromptTemplates {

    const val BUILTIN_PREFIX = "builtin-"

    fun builtIns(now: Long): List<PromptTemplate> = listOf(
        PromptTemplate(
            id = "builtin-summary",
            title = "핵심 요약",
            body = "다음 내용을 3~5개의 핵심 포인트로 요약해 주세요. 각 포인트는 한 줄로, 숫자·날짜·이름은 그대로 유지하고 마지막에 한 줄 결론을 붙여 주세요.\n\n[내용]\n",
            builtIn = true,
            createdAt = now,
            updatedAt = now,
        ),
        PromptTemplate(
            id = "builtin-translate",
            title = "자연스러운 번역",
            body = "다음 글을 한국어로 자연스럽게 번역해 주세요. 직역투를 피하고 원문의 뉘앙스와 말투를 살려 주세요. 고유명사는 원어를 괄호에 함께 적어 주세요.\n\n[원문]\n",
            builtIn = true,
            createdAt = now,
            updatedAt = now,
        ),
        PromptTemplate(
            id = "builtin-email",
            title = "업무 메일",
            body = "다음 상황에 맞는 정중하고 간결한 업무 이메일을 작성해 주세요. 제목과 본문(인사 · 본론 · 요청 · 마무리)을 포함하고, 필요하면 더 정중한 표현과 짧은 표현 두 가지를 함께 제안해 주세요.\n\n[상황/받는 사람]\n",
            builtIn = true,
            createdAt = now,
            updatedAt = now,
        ),
        PromptTemplate(
            id = "builtin-table",
            title = "비교표 정리",
            body = "다음 항목들을 비교표로 정리해 주세요. 비교 기준을 행, 대상을 열로 두고, 마지막에 어떤 상황에서 무엇을 고르면 좋을지 한 줄씩 추천해 주세요.\n\n[비교할 대상]\n",
            builtIn = true,
            createdAt = now,
            updatedAt = now,
        ),
        PromptTemplate(
            id = "builtin-ideas",
            title = "아이디어 확장",
            body = "다음 아이디어를 브레인스토밍해 주세요. 실현 가능성 · 차별점 · 타깃 · 다음 행동으로 나누어 각각 3개씩, 바로 실행할 수 있는 수준으로 제안해 주세요.\n\n[아이디어]\n",
            builtIn = true,
            createdAt = now,
            updatedAt = now,
        ),
    )

    /** 기본 템플릿의 원래 순서. 목록 정렬에 쓴다. */
    val builtInOrder: List<String> = listOf(
        "builtin-summary",
        "builtin-translate",
        "builtin-email",
        "builtin-table",
        "builtin-ideas",
    )

    fun builtInIndex(id: String): Int {
        val idx = builtInOrder.indexOf(id)
        return if (idx >= 0) idx else Int.MAX_VALUE
    }

    /** 템플릿에 사용자를 끼워 넣는 자리 확인용. 본문이 비어 있으면 저장하지 않는다. */
    fun validate(title: String, body: String): String? = when {
        title.trim().isEmpty() -> "제목을 입력해 주세요"
        body.trim().isEmpty() -> "내용을 입력해 주세요"
        else -> null
    }
}

object TemplateCodec {
    private const val VERSION = 1

    fun encode(templates: List<PromptTemplate>): String = MiniJson.stringify(
        linkedMapOf(
            "version" to VERSION,
            "templates" to templates.map { t ->
                linkedMapOf(
                    "id" to t.id,
                    "title" to t.title,
                    "body" to t.body,
                    "builtIn" to t.builtIn,
                    "createdAt" to t.createdAt,
                    "updatedAt" to t.updatedAt,
                )
            },
        )
    )

    fun decode(text: String): List<PromptTemplate> {
        if (text.isBlank()) return emptyList()
        val root = MiniJson.parseOrNull(text) as? Map<*, *> ?: return emptyList()
        val items = root.jsonArray("templates") ?: return emptyList()
        return items.mapNotNull { raw ->
            val m = raw as? Map<*, *> ?: return@mapNotNull null
            val id = m.jsonString("id").ifBlank { return@mapNotNull null }
            val title = m.jsonString("title").ifBlank { return@mapNotNull null }
            PromptTemplate(
                id = id,
                title = title,
                body = m.jsonString("body"),
                builtIn = m.jsonBool("builtIn"),
                createdAt = m.jsonLong("createdAt"),
                updatedAt = m.jsonLong("updatedAt"),
            )
        }
    }
}
