package com.aiworkbench.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aiworkbench.app.core.DivisionRecord
import com.aiworkbench.app.core.DivisionStageStatus
import com.aiworkbench.app.core.Formatters
import com.aiworkbench.app.ui.components.ActionButton
import com.aiworkbench.app.ui.components.AppIcons
import com.aiworkbench.app.ui.components.IconButtonRound
import com.aiworkbench.app.ui.components.MissingRecordCard
import com.aiworkbench.app.ui.components.ScreenTopBar
import com.aiworkbench.app.ui.theme.WorkbenchTheme
import com.aiworkbench.app.util.copyToClipboard
import com.aiworkbench.app.util.shareText

/** 3AI 분업 결과 화면 — 단계별 진행(조사 → 검증·리스크 → 정리·최종안)과 최종 리포트. */
@Composable
internal fun DivisionScreen(
    viewModel: WorkbenchViewModel,
    recordId: String,
    onBack: () -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val context = LocalContext.current
    val history by viewModel.history.collectAsStateWithLifecycle()
    val runningIds by viewModel.divisionRunningIds.collectAsStateWithLifecycle()
    val record = history.firstOrNull { it.id == recordId } as? DivisionRecord

    if (record == null) {
        MissingRecordCard("분업 기록을 찾을 수 없어요. 삭제되었을 수 있어요.", onBack)
        return
    }

    val running = recordId in runningIds
    val fullText = { buildDivisionShareText(record) }
    val copyAll: () -> Unit = {
        copyToClipboard(context, "3AI 분업 리포트", fullText())
        viewModel.showMessage("분업 리포트를 복사했어요")
    }
    val shareAll: () -> Unit = { shareText(context, fullText(), "3AI 분업 리포트 공유") }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = "3AI 분업",
            subtitle = "${record.doneCount}/${record.stages.size}단계 완료 · ${Formatters.formatTimestamp(record.createdAt)}",
            onBack = onBack,
            actions = {
                IconButtonRound(
                    icon = if (record.favorite) AppIcons.StarFilled else AppIcons.Star,
                    contentDescription = "즐겨찾기",
                    onClick = { viewModel.toggleFavorite(record.id) },
                    tint = if (record.favorite) palette.warning else palette.textSecondary,
                )
                Spacer(Modifier.width(6.dp))
                IconButtonRound(
                    icon = AppIcons.Copy,
                    contentDescription = "리포트 전체 복사",
                    onClick = copyAll,
                )
                Spacer(Modifier.width(6.dp))
                IconButtonRound(
                    icon = AppIcons.Share,
                    contentDescription = "리포트 전체 공유",
                    onClick = shareAll,
                )
            },
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            item(key = "topic") {
                PromptCard(label = "주제", text = record.topic)
            }
            items(record.stages, key = { it.index }) { stage ->
                DivisionStageCard(stage = stage, running = running)
            }
            item(key = "final-report") {
                FinalReportCard(
                    record = record,
                    running = running,
                    onCopyAll = copyAll,
                    onShareAll = shareAll,
                )
            }
            item(key = "retry") {
                ActionButton(
                    text = if (running) "단계를 진행하는 중…" else "이 주제로 분업 다시 실행",
                    onClick = { viewModel.retryDivision(record.id) },
                    icon = AppIcons.Refresh,
                    filled = true,
                    enabled = !running,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

internal fun buildDivisionShareText(record: DivisionRecord): String {
    if (record.finalReport.isNotBlank()) return record.finalReport
    return buildString {
        append("AI 작업실 · 3AI 분업\n")
        append("주제: ").append(record.topic.trim()).append("\n\n")
        for (stage in record.stages.sortedBy { it.index }) {
            append("## ").append(stage.index).append("단계 · ").append(stage.title)
            append(" (").append(stage.provider.label).append(")\n")
            when (stage.statusEnum) {
                DivisionStageStatus.DONE -> append(stage.text.trim()).append("\n")
                DivisionStageStatus.SKIPPED -> append("_건너뜀_\n")
                DivisionStageStatus.FAILED -> append("_실패_ ").append(stage.error.orEmpty()).append("\n")
                else -> append("_대기 중_\n")
            }
            append("\n")
        }
    }
}
