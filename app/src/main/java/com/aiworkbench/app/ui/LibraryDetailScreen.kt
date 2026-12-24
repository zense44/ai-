package com.aiworkbench.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aiworkbench.app.core.ChatRecord
import com.aiworkbench.app.core.CompareRecord
import com.aiworkbench.app.core.DivisionRecord
import com.aiworkbench.app.core.Formatters
import com.aiworkbench.app.ui.components.AppIcons
import com.aiworkbench.app.ui.components.ConfirmDialog
import com.aiworkbench.app.ui.components.IconButtonRound
import com.aiworkbench.app.ui.components.MissingRecordCard
import com.aiworkbench.app.ui.components.ScreenTopBar
import com.aiworkbench.app.ui.theme.WorkbenchTheme
import com.aiworkbench.app.util.copyToClipboard
import com.aiworkbench.app.util.shareText

/** 보관함 기록 상세 — 종류에 맞는 전체 내용 + 즐겨찾기 · 복사 · 공유 · 삭제. */
@Composable
internal fun LibraryDetailScreen(
    viewModel: WorkbenchViewModel,
    recordId: String,
    onBack: () -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val context = LocalContext.current
    val history by viewModel.history.collectAsStateWithLifecycle()
    val chatSending by viewModel.chatSendingIds.collectAsStateWithLifecycle()
    val compareRunning by viewModel.compareRunningIds.collectAsStateWithLifecycle()
    val divisionRunning by viewModel.divisionRunningIds.collectAsStateWithLifecycle()
    val entry = history.firstOrNull { it.id == recordId }
    var confirmDelete by remember { mutableStateOf(false) }

    if (entry == null) {
        MissingRecordCard("기록을 찾을 수 없어요. 삭제되었을 수 있어요.", onBack)
        return
    }

    val fullText = when (entry) {
        is ChatRecord -> buildChatShareText(entry)
        is CompareRecord -> buildCompareShareText(entry)
        is DivisionRecord -> buildDivisionShareText(entry)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = entry.kind.label,
                subtitle = "${Formatters.formatTimestamp(entry.updatedAt)} · ${entry.title}",
                onBack = onBack,
                actions = {
                    IconButtonRound(
                        icon = if (entry.favorite) AppIcons.StarFilled else AppIcons.Star,
                        contentDescription = "즐겨찾기",
                        onClick = { viewModel.toggleFavorite(entry.id) },
                        tint = if (entry.favorite) palette.warning else palette.textSecondary,
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButtonRound(
                        icon = AppIcons.Copy,
                        contentDescription = "전체 복사",
                        onClick = {
                            copyToClipboard(context, entry.kind.label, fullText)
                            viewModel.showMessage("${entry.kind.label} 내용을 복사했어요")
                        },
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButtonRound(
                        icon = AppIcons.Share,
                        contentDescription = "전체 공유",
                        onClick = { shareText(context, fullText, "${entry.kind.label} 공유") },
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButtonRound(
                        icon = AppIcons.Trash,
                        contentDescription = "기록 삭제",
                        onClick = { confirmDelete = true },
                        tint = palette.danger,
                    )
                },
            )

            when (entry) {
                is ChatRecord -> ChatDetailBody(
                    record = entry,
                    sending = entry.id in chatSending,
                    onCopy = { message ->
                        copyToClipboard(context, "AI 응답", message)
                        viewModel.showMessage("응답을 복사했어요")
                    },
                    onShare = { message -> shareText(context, message, "${entry.provider.label} 응답 공유") },
                )
                is CompareRecord -> CompareDetailBody(
                    record = entry,
                    running = entry.id in compareRunning,
                    onCopy = { text, label ->
                        copyToClipboard(context, label, text)
                        viewModel.showMessage("$label 응답을 복사했어요")
                    },
                    onShare = { text, label -> shareText(context, text, "$label 응답 공유") },
                )
                is DivisionRecord -> DivisionDetailBody(
                    record = entry,
                    running = entry.id in divisionRunning,
                    onCopyAll = {
                        copyToClipboard(context, "3AI 분업 리포트", buildDivisionShareText(entry))
                        viewModel.showMessage("분업 리포트를 복사했어요")
                    },
                    onShareAll = { shareText(context, buildDivisionShareText(entry), "3AI 분업 리포트 공유") },
                )
            }
        }

        if (confirmDelete) {
            ConfirmDialog(
                title = "기록을 삭제할까요?",
                message = "이 ${entry.kind.label} 기록을 보관함에서 지워요. 되돌릴 수 없어요.",
                confirmLabel = "삭제",
                onConfirm = {
                    viewModel.deleteHistoryEntry(entry.id)
                    onBack()
                },
                onDismiss = { confirmDelete = false },
            )
        }
    }
}

@Composable
private fun ColumnScope.ChatDetailBody(
    record: ChatRecord,
    sending: Boolean,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
) {
    val provider = record.provider
    LazyColumn(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        items(record.messages, key = { it.id }) { message ->
            ChatMessageRow(
                message = message,
                provider = provider,
                onCopy = { onCopy(message.text) },
                onShare = { onShare(message.text) },
                onRetry = null,
                retryEnabled = !sending,
            )
        }
        if (sending) {
            item(key = "typing-row") {
                TypingRow(provider = provider)
            }
        }
    }
}

@Composable
private fun ColumnScope.CompareDetailBody(
    record: CompareRecord,
    running: Boolean,
    onCopy: (String, String) -> Unit,
    onShare: (String, String) -> Unit,
) {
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
                onCopy = { onCopy(entry.text, entry.provider.label) },
                onShare = { onShare(entry.text, entry.provider.label) },
                onOpenSettings = null,
                onRetry = null,
            )
        }
    }
}

@Composable
private fun ColumnScope.DivisionDetailBody(
    record: DivisionRecord,
    running: Boolean,
    onCopyAll: () -> Unit,
    onShareAll: () -> Unit,
) {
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
                onCopyAll = onCopyAll,
                onShareAll = onShareAll,
            )
        }
    }
}

internal fun buildChatShareText(record: ChatRecord): String = buildString {
    append("AI 작업실 · ${record.provider.label} 대화\n")
    append("제목: ").append(record.title).append("\n\n")
    for (message in record.messages) {
        if (message.isUser) {
            append("나: ").append(message.text.trim()).append("\n\n")
        } else if (!message.failed && message.text.isNotBlank()) {
            append("${record.provider.label}: ").append(message.text.trim()).append("\n\n")
        }
    }
    append("— AI 작업실에서 생성 —")
}
