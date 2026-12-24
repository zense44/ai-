package com.aiworkbench.app.core

/** 3AI 분업의 한 단계 정의. 기본 담당 AI 는 진우님이 좋아한 'AI 사무실' 흐름을 따른다. */
data class DivisionStageSpec(
    val index: Int,
    val roleId: String,
    val title: String,
    val preferred: AiProvider,
    val goal: String,
)

/** 단계별 배정 결과. [assigned] 가 null 이면 키가 없어 건너뛴다. */
data class StagePlan(
    val index: Int,
    val title: String,
    val preferred: AiProvider,
    val assigned: AiProvider?,
    val note: String? = null,
) {
    val skipped: Boolean get() = assigned == null
}

data class DivisionPlan(val plans: List<StagePlan>) {
    val runnable: List<StagePlan> get() = plans.filter { !it.skipped }
    val hasAnyRunnable: Boolean get() = runnable.isNotEmpty()
    val skippedCount: Int get() = plans.count { it.skipped }
}

/**
 * 3AI 분업 파이프라인: 조사 → 검증·리스크 → 정리·최종안.
 *
 * 키가 없는 단계는 사용자가 작업실에서 고른 AI(키가 있는 것)로 대체하고,
 * 대체할 AI 도 없으면 그 단계를 건너뛴 채 기록한다.
 */
object DivisionPipeline {

    val stages: List<DivisionStageSpec> = listOf(
        DivisionStageSpec(
            index = 1,
            roleId = "research",
            title = "조사",
            preferred = AiProvider.GEMINI,
            goal = "핵심 사실·동향·쟁점을 폭넓게 모아요",
        ),
        DivisionStageSpec(
            index = 2,
            roleId = "verify",
            title = "검증·리스크",
            preferred = AiProvider.CLAUDE,
            goal = "사실관계를 검증하고 반대 관점·리스크를 짚어요",
        ),
        DivisionStageSpec(
            index = 3,
            roleId = "final",
            title = "정리·최종안",
            preferred = AiProvider.CHATGPT,
            goal = "조사와 검증을 합쳐 실행 가능한 최종안을 써요",
        ),
    )

    fun spec(index: Int): DivisionStageSpec? = stages.firstOrNull { it.index == index }

    fun roleLabel(index: Int): String = spec(index)?.title ?: "${index}단계"

    /** 정해진 기본 담당으로 실행 계획을 세운다. */
    fun plan(
        available: Set<AiProvider>,
        selected: Set<AiProvider> = emptySet(),
    ): DivisionPlan {
        val fallbackPool = buildList {
            AiProvider.workbenchOrder
                .filter { it in available && (selected.isEmpty() || it in selected) }
                .forEach { add(it) }
            if (isEmpty()) {
                AiProvider.workbenchOrder.filter { it in available }.forEach { add(it) }
            }
        }
        val plans = stages.map { stage ->
            when {
                stage.preferred in available -> StagePlan(
                    index = stage.index,
                    title = stage.title,
                    preferred = stage.preferred,
                    assigned = stage.preferred,
                    note = null,
                )
                fallbackPool.isNotEmpty() -> {
                    val substitute = fallbackPool.first()
                    StagePlan(
                        index = stage.index,
                        title = stage.title,
                        preferred = stage.preferred,
                        assigned = substitute,
                        note = "${stage.preferred.label} 키가 없어 ${substitute.label}가 대신 맡아요",
                    )
                }
                else -> StagePlan(
                    index = stage.index,
                    title = stage.title,
                    preferred = stage.preferred,
                    assigned = null,
                    note = "${stage.preferred.label} 키가 없어 이 단계는 건너뛰어요",
                )
            }
        }
        return DivisionPlan(plans)
    }

    /** 단계별 프롬프트. 이전 단계 결과([previous]: 단계 번호 → 본문)를 이어 붙인다. */
    fun stagePrompt(
        index: Int,
        topic: String,
        previous: Map<Int, String> = emptyMap(),
    ): String {
        val t = topic.trim()
        return when (index) {
            1 -> buildString {
                append("당신은 3AI 분업의 1단계 '조사' 담당입니다.\n")
                append("주제: ").append(t).append("\n\n")
                append("요청: 주제에 대해 (1) 핵심 사실과 배경, (2) 최신 동향, (3) 주요 쟁점, ")
                append("(4) 참고할 수치·사례를 빠짐없이 조사해 한국어 개요로 정리하세요. ")
                append("확실하지 않은 내용은 '확인 필요'로 표시하고, 출처를 알면 함께 적으세요.")
            }
            2 -> buildString {
                append("당신은 3AI 분업의 2단계 '검증·리스크' 담당입니다.\n")
                append("주제: ").append(t).append("\n\n")
                val research = previous[1]?.trim().orEmpty()
                if (research.isNotEmpty()) {
                    append("[1단계 조사 결과]\n").append(research).append("\n\n")
                } else {
                    append("(1단계 조사는 건너뛰었습니다. 주제만 보고 직접 검증하세요.)\n\n")
                }
                append("요청: 위 조사 내용에서 (1) 사실관계 오류·과장·누락, (2) 반대 관점과 리스크, ")
                append("(3) 빠진 질문을 검증해 지적하고, 각 지적에 보완 방법을 붙여 목록으로 정리하세요.")
            }
            else -> buildString {
                append("당신은 3AI 분업의 3단계 '정리·최종안' 담당입니다.\n")
                append("주제: ").append(t).append("\n\n")
                val research = previous[1]?.trim().orEmpty()
                val verify = previous[2]?.trim().orEmpty()
                if (research.isNotEmpty()) append("[1단계 조사 결과]\n").append(research).append("\n\n")
                if (verify.isNotEmpty()) append("[2단계 검증·리스크]\n").append(verify).append("\n\n")
                if (research.isEmpty() && verify.isEmpty()) {
                    append("(앞 단계 결과가 없습니다. 주제만 보고 작성하세요.)\n\n")
                }
                append("요청: 앞 단계 내용을 반영해 사용자가 바로 실행할 수 있는 최종안을 한국어 보고서로 작성하세요. ")
                append("구성: ① 핵심 요약 ② 권고안 ③ 실행 단계 ④ 주의사항·리스크.")
            }
        }
    }

    /** 단계 결과를 한 편의 저장·공유용 리포트로 묶는다. */
    fun assembleReport(topic: String, stages: List<DivisionStageResult>): String = buildString {
        append("AI 작업실 · 3AI 분업 리포트\n")
        append("주제: ").append(topic.trim()).append("\n")
        append("════════════════════════\n\n")
        for (stage in stages.sortedBy { it.index }) {
            append("## ").append(stage.index).append("단계 · ").append(stage.title)
            append(" (").append(stage.provider.label).append(")\n")
            when {
                stage.status == DivisionStageStatus.DONE.id -> {
                    append(stage.text.trim()).append("\n")
                }
                stage.status == DivisionStageStatus.SKIPPED.id -> {
                    append("_건너뜀_")
                    if (!stage.note.isNullOrBlank()) append(" · ").append(stage.note.trim())
                    append("\n")
                }
                stage.status == DivisionStageStatus.FAILED.id -> {
                    append("_실패_")
                    if (!stage.error.isNullOrBlank()) append(" · ").append(stage.error.trim())
                    append("\n")
                }
                else -> append("_대기 중_\n")
            }
            append("\n")
        }
        val finalStage = stages.firstOrNull { it.index == 3 }
        if (finalStage != null && finalStage.ok) {
            append("────────────────────────\n")
            append("최종안은 3단계 결과를 참고해 정리하세요.\n")
        }
        append("— AI 작업실에서 생성 —\n")
    }.trimEnd() + "\n"

    /** 최종안 카드에 띄울 본문: 3단계가 성공했으면 그 본문, 아니면 이전 단계 중 마지막 성공 본문. */
    fun finalAnswer(stages: List<DivisionStageResult>): String {
        val sorted = stages.sortedBy { it.index }
        sorted.firstOrNull { it.index == 3 && it.ok }?.let { if (it.text.isNotBlank()) return it.text }
        sorted.lastOrNull { it.ok && it.text.isNotBlank() }?.let { return it.text }
        return ""
    }
}
