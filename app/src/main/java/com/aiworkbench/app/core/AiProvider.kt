package com.aiworkbench.app.core

/**
 * AI 작업실이 다루는 세 AI.
 *
 * - 아이콘은 각 사의 공개 공식 심볼(SVG 원본 → 512px PNG)을 drawable-nodpi 에 넣어 둔다.
 * - 기본 모델과 선택 칩은 기획안(2026-12-24)의 목록을 그대로 따른다.
 * - `accentArgb` 는 다크 배경에서 로고/이름과 어울리는 포인트 색이다.
 */
enum class AiProvider(
    val id: String,
    val label: String,
    val displayName: String,
    val company: String,
    val defaultModel: String,
    val modelChips: List<String>,
    val accentArgb: Long,
    val iconKey: String,
) {
    GEMINI(
        id = "gemini",
        label = "Gemini",
        displayName = "Google Gemini",
        company = "Google",
        defaultModel = "gemini-3.8-flash",
        modelChips = listOf("gemini-3.8-flash", "gemini-helium", "gemini-4-hydrogen", "gemini-3.5-flash-lite"),
        accentArgb = 0xFF8AB4F8L,
        iconKey = "gemini",
    ),
    CHATGPT(
        id = "chatgpt",
        label = "ChatGPT",
        displayName = "OpenAI ChatGPT",
        company = "OpenAI",
        defaultModel = "gpt-4o-mini",
        modelChips = listOf("gpt-4o-mini", "gpt-4o", "o3-mini"),
        accentArgb = 0xFF19C37DL,
        iconKey = "chatgpt",
    ),
    CLAUDE(
        id = "claude",
        label = "Claude",
        displayName = "Anthropic Claude",
        company = "Anthropic",
        defaultModel = "claude-sonnet-4-5",
        modelChips = listOf("claude-sonnet-4-5", "claude-3-7-sonnet-latest", "claude-3-5-haiku-latest"),
        accentArgb = 0xFFD97757L,
        iconKey = "claude",
    ),
    ;

    companion object {
        /** 화면에 늘 보여 주는 순서: Gemini · ChatGPT · Claude. */
        val workbenchOrder: List<AiProvider> = listOf(GEMINI, CHATGPT, CLAUDE)

        fun fromId(id: String?): AiProvider? = entries.firstOrNull { it.id == id || it.name == id }
    }
}

/** 작업실 홈에서 고르는 실행 모드. */
enum class WorkbenchMode(
    val id: String,
    val label: String,
    val description: String,
) {
    COMPARE(
        id = "compare",
        label = "동시 비교",
        description = "선택한 AI들에게 같은 질문을 동시에 보내고 답과 응답 시간을 나란히 비교해요.",
    ),
    CHAT(
        id = "chat",
        label = "1:1 대화",
        description = "선택한 첫 번째 AI와 이어서 대화해요. 대화 화면에서 계속 질문할 수 있어요.",
    ),
    DIVISION(
        id = "division",
        label = "3AI 분업",
        description = "조사(Gemini) → 검증·리스크(Claude) → 정리·최종안(ChatGPT) 순서로 AI들이 이어서 일해요.",
    ),
    ;

    companion object {
        fun fromId(id: String?): WorkbenchMode = entries.firstOrNull { it.id == id } ?: COMPARE
    }
}

/** 최근 기록·보관함에 저장되는 기록 종류. */
enum class HistoryKind(
    val id: String,
    val label: String,
) {
    CHAT("chat", "1:1 대화"),
    COMPARE("compare", "동시 비교"),
    DIVISION("division", "3AI 분업"),
    ;

    companion object {
        fun fromId(id: String?): HistoryKind? = entries.firstOrNull { it.id == id }
    }
}
