package com.aiworkbench.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DivisionPipelineTest {

    @Test
    fun stagesFollowResearchVerifyFinalOrder() {
        val stages = DivisionPipeline.stages
        assertEquals(3, stages.size)
        assertEquals(listOf(1, 2, 3), stages.map { it.index })
        assertEquals(listOf("조사", "검증·리스크", "정리·최종안"), stages.map { it.title })
        assertEquals(
            listOf(AiProvider.GEMINI, AiProvider.CLAUDE, AiProvider.CHATGPT),
            stages.map { it.preferred },
        )
    }

    @Test
    fun planWithAllKeysKeepsDefaultAssignments() {
        val plan = DivisionPipeline.plan(AiProvider.entries.toSet())
        assertTrue(plan.hasAnyRunnable)
        assertEquals(0, plan.skippedCount)
        assertEquals(
            listOf(AiProvider.GEMINI, AiProvider.CLAUDE, AiProvider.CHATGPT),
            plan.plans.map { it.assigned },
        )
        assertTrue(plan.plans.all { it.note == null })
    }

    @Test
    fun planWithoutClaudeKeySubstitutesSelectedProvider() {
        val plan = DivisionPipeline.plan(
            available = setOf(AiProvider.GEMINI, AiProvider.CHATGPT),
            selected = setOf(AiProvider.GEMINI, AiProvider.CHATGPT),
        )
        val verify = plan.plans.first { it.index == 2 }
        assertEquals(AiProvider.GEMINI, verify.assigned)
        assertTrue(verify.note!!.contains("Claude"))
        assertTrue(verify.note!!.contains("Gemini"))
        // 1단계는 원래 담당 그대로
        assertEquals(AiProvider.GEMINI, plan.plans.first { it.index == 1 }.assigned)
        assertEquals(AiProvider.CHATGPT, plan.plans.first { it.index == 3 }.assigned)
    }

    @Test
    fun planWithoutAnyKeySkipsEveryStage() {
        val plan = DivisionPipeline.plan(available = emptySet())
        assertFalse(plan.hasAnyRunnable)
        assertEquals(3, plan.skippedCount)
        assertTrue(plan.plans.all { it.assigned == null && it.skipped })
        assertTrue(plan.plans.first().note!!.contains("건너뛰어요"))
    }

    @Test
    fun planWithOnlyOneKeyReusesItForAllStages() {
        val plan = DivisionPipeline.plan(available = setOf(AiProvider.CHATGPT), selected = setOf(AiProvider.CHATGPT))
        assertEquals(3, plan.runnable.size)
        assertTrue(plan.plans.all { it.assigned == AiProvider.CHATGPT })
        assertEquals(0, plan.skippedCount)
    }

    @Test
    fun planPrefersSelectedFallbackOverUnselectedProvider() {
        val plan = DivisionPipeline.plan(
            available = setOf(AiProvider.GEMINI, AiProvider.CHATGPT),
            selected = setOf(AiProvider.CHATGPT),
        )
        // 1단계: 기본 담당 Gemini 키가 있으면 그대로 맡는다 (선택 여부와 무관)
        assertEquals(AiProvider.GEMINI, plan.plans.first { it.index == 1 }.assigned)
        // 2단계: Claude 키 없음 → 대체 풀(선택한 ChatGPT) 중 ChatGPT
        assertEquals(AiProvider.CHATGPT, plan.plans.first { it.index == 2 }.assigned)
        assertEquals(AiProvider.CHATGPT, plan.plans.first { it.index == 3 }.assigned)
    }

    @Test
    fun stagePrompt1ContainsTopicAndRole() {
        val prompt = DivisionPipeline.stagePrompt(1, "  2027년 여행 계획  ")
        assertTrue(prompt.contains("1단계 '조사'"))
        assertTrue(prompt.contains("주제: 2027년 여행 계획"))
        assertTrue(prompt.contains("확인 필요"))
    }

    @Test
    fun stagePrompt2CarriesResearchResult() {
        val prompt = DivisionPipeline.stagePrompt(2, "주제", mapOf(1 to "조사 결과 본문"))
        assertTrue(prompt.contains("2단계 '검증·리스크'"))
        assertTrue(prompt.contains("[1단계 조사 결과]"))
        assertTrue(prompt.contains("조사 결과 본문"))
    }

    @Test
    fun stagePrompt2NotesWhenResearchWasSkipped() {
        val prompt = DivisionPipeline.stagePrompt(2, "주제", emptyMap())
        assertTrue(prompt.contains("1단계 조사는 건너뛰었습니다"))
    }

    @Test
    fun stagePrompt3CarriesBothPreviousStages() {
        val prompt = DivisionPipeline.stagePrompt(3, "주제", mapOf(1 to "조사", 2 to "검증"))
        assertTrue(prompt.contains("[1단계 조사 결과]"))
        assertTrue(prompt.contains("[2단계 검증·리스크]"))
        assertTrue(prompt.contains("핵심 요약"))
        assertTrue(prompt.contains("실행 단계"))
    }

    @Test
    fun assembleReportIncludesHeadingsAndStatuses() {
        val stages = listOf(
            DivisionStageResult(1, "조사", "gemini", "gemini-2.5-flash", DivisionStageStatus.DONE.id, text = "조사 내용"),
            DivisionStageResult(2, "검증·리스크", "claude", "claude-sonnet-4-5", DivisionStageStatus.FAILED.id, error = "HTTP 429"),
            DivisionStageResult(3, "정리·최종안", "chatgpt", "gpt-4o", DivisionStageStatus.SKIPPED.id, note = "키 없음"),
        )
        val report = DivisionPipeline.assembleReport("주제 X", stages)
        assertTrue(report.contains("3AI 분업 리포트"))
        assertTrue(report.contains("주제: 주제 X"))
        assertTrue(report.contains("## 1단계 · 조사 (Gemini)"))
        assertTrue(report.contains("조사 내용"))
        assertTrue(report.contains("_실패_ · HTTP 429"))
        assertTrue(report.contains("_건너뜀_ · 키 없음"))
    }

    @Test
    fun finalAnswerPrefersThirdStageThenLastSuccessful() {
        val done3 = listOf(
            DivisionStageResult(1, "조사", "gemini", "m", DivisionStageStatus.DONE.id, text = "1"),
            DivisionStageResult(3, "정리·최종안", "chatgpt", "m", DivisionStageStatus.DONE.id, text = "3단계 최종"),
        )
        assertEquals("3단계 최종", DivisionPipeline.finalAnswer(done3))

        val no3 = listOf(
            DivisionStageResult(1, "조사", "gemini", "m", DivisionStageStatus.DONE.id, text = "1"),
            DivisionStageResult(2, "검증·리스크", "claude", "m", DivisionStageStatus.DONE.id, text = "2"),
            DivisionStageResult(3, "정리·최종안", "chatgpt", "m", DivisionStageStatus.FAILED.id, error = "x"),
        )
        assertEquals("2", DivisionPipeline.finalAnswer(no3))
        assertEquals("", DivisionPipeline.finalAnswer(emptyList()))
    }

    @Test
    fun stageResultStatusHelpers() {
        val pending = DivisionStageResult(1, "조사", "gemini", "m")
        assertEquals(DivisionStageStatus.PENDING, pending.statusEnum)
        assertFalse(pending.ok)
        val unknown = pending.copy(status = "weird")
        assertEquals(DivisionStageStatus.PENDING, unknown.statusEnum)
        assertEquals("1 단계 · 조사", pending.stageLabel)
        assertNull(DivisionPipeline.spec(99))
    }
}
