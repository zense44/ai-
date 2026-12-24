package com.aiworkbench.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import com.aiworkbench.app.core.CompareRecord
import com.aiworkbench.app.core.Formatters
import com.aiworkbench.app.ui.components.ActionButton
import com.aiworkbench.app.ui.components.AppIcons
import com.aiworkbench.app.ui.components.IconButtonRound
import com.aiworkbench.app.ui.components.MissingRecordCard
import com.aiworkbench.app.ui.components.ScreenTopBar
import com.aiworkbench.app.ui.theme.WorkbenchTheme
import com.aiworkbench.app.util.copyToClipboard
import com.aiworkbench.app.util.shareText

/** 동시 비교 결과 화면 — AI별 응답 카드(응답 시간 · 글자수 · 토큰 · 복사 · 공유). */
@Composable
internal fun CompareScreen(
    viewModel: WorkbenchViewModel,
    recordId: String,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val context = LocalContext.current
    val history by viewModel.history.collectAsStateWithLifecycle()
    val runningIds by viewModel.compareRunningIds.collectAsStateWithLifecycle()
    val record = history.firstOrNull { it.id == recordId } as? CompareRecord

    if (record == null) {
        MissingRecordCard("비교 기록을 찾을 수 없어요. 삭제되었을 수 있어요.", onBack)
        return
    }

    val running = recordId in runningIds
    val shareAll: () -> Unit = { shareText(context, buildCompareShareText(record), "동시 비교 공유") }
    val copyAll: () -> Unit = {
        copyToClipboard(context, "동시 비교", buildCompareShareText(record))
        viewModel.showMessage("비교 결과를 복사했어요")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = "동시 비교",
            subtitle = "${record.okCount}/${record.entries.size}개 응답 · ${Formatters.formatTimestamp(record.createdAt)}",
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
                    contentDescription = "전체 복사",
                    onClick = copyAll,
                )
                Spacer(Modifier.width(6.dp))
                IconButtonRound(
                    icon = AppIcons.Share,
                    contentDescription = "전체 공유",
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
            item(key = "prompt") {
                PromptCard(label = "질문", text = record.prompt)
            }
            items(record.entries, key = { it.providerId }) { entry ->
                val pending = running && !entry.ok && !entry.keyMissing && entry.error == null && entry.text.isEmpty()
                CompareEntryCard(
                    entry = entry,
                    pending = pending,
                    onCopy = {
                        copyToClipboard(context, "${entry.provider.label} 응답", entry.text)
                        viewModel.showMessage("${entry.provider.label} 응답을 복사했어요")
                    },
                    onShare = { shareText(context, entry.text, "${entry.provider.label} 응답 공유") },
                    onOpenSettings = onOpenSettings,
                    onRetry = { viewModel.retryCompare(record.id) },
                )
            }
            item(key = "retry") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton(
                        text = if (running) "응답을 기다리는 중…" else "같은 질문으로 다시 비교",
                        onClick = { viewModel.retryCompare(record.id) },
                        icon = AppIcons.Refresh,
                        filled = true,
                        enabled = !running,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

internal fun buildCompareShareText(record: CompareRecord): String = buildString {
    append("AI 작업실 · 동시 비교\n")
    append("질문: ").append(record.prompt.trim()).append("\n\n")
    for (entry in record.entries) {
        append("[").append(entry.provider.label)
        append(" · ").append(entry.model.ifBlank { entry.provider.defaultModel }).append("]")
        if (entry.latencyMs != null) append(" (").append(Formatters.formatLatency(entry.latencyMs)).append(")")
        append("\n")
        when {
            entry.ok -> append(entry.text.trim()).append("\n\n")
            entry.keyMissing -> append("(API 키 없음)\n\n")
            else -> append("(실패) ").append(entry.error ?: "응답 없음").append("\n\n")
        }
    }
    append("— AI 작업실에서 생성 —")
}
