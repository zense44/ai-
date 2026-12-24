package com.aiworkbench.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aiworkbench.app.core.ChatRecord
import com.aiworkbench.app.ui.components.AiBadge
import com.aiworkbench.app.ui.components.AppIcons
import com.aiworkbench.app.ui.components.ConfirmDialog
import com.aiworkbench.app.ui.components.IconButtonRound
import com.aiworkbench.app.ui.components.MissingRecordCard
import com.aiworkbench.app.ui.components.ScreenTopBar
import com.aiworkbench.app.ui.components.WorkbenchField
import com.aiworkbench.app.ui.theme.WorkbenchTheme
import com.aiworkbench.app.util.copyToClipboard
import com.aiworkbench.app.util.shareText

/** 1:1 대화 상세 화면 — 이어서 질문 · 복사 · 공유 · 재시도 · 삭제. */
@Composable
internal fun ChatScreen(
    viewModel: WorkbenchViewModel,
    conversationId: String,
    onBack: () -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val context = LocalContext.current
    val history by viewModel.history.collectAsStateWithLifecycle()
    val sendingIds by viewModel.chatSendingIds.collectAsStateWithLifecycle()
    val record = history.firstOrNull { it.id == conversationId } as? ChatRecord

    if (record == null) {
        MissingRecordCard("대화 기록을 찾을 수 없어요. 삭제되었을 수 있어요.", onBack)
        return
    }

    val provider = record.provider
    val sending = conversationId in sendingIds
    var input by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val lastAssistantId = record.lastAssistant?.id
    val itemCount = record.messages.size + if (sending) 1 else 0

    LaunchedEffect(itemCount) {
        if (itemCount > 0) listState.animateScrollToItem(itemCount - 1)
    }

    val send: () -> Unit = {
        val text = input.trim()
        if (text.isNotEmpty() && !sending) {
            viewModel.sendChatMessage(record.id, text)
            input = ""
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = "${provider.label}와 1:1 대화",
                subtitle = "${record.model.ifBlank { provider.defaultModel }} · 질문 ${record.messages.count { it.isUser }}개",
                onBack = onBack,
                leading = { AiBadge(provider = provider, size = 26.dp) },
                actions = {
                    IconButtonRound(
                        icon = if (record.favorite) AppIcons.StarFilled else AppIcons.Star,
                        contentDescription = "즐겨찾기",
                        onClick = { viewModel.toggleFavorite(record.id) },
                        tint = if (record.favorite) palette.warning else palette.textSecondary,
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButtonRound(
                        icon = AppIcons.Trash,
                        contentDescription = "대화 삭제",
                        onClick = { confirmDelete = true },
                        tint = palette.danger,
                    )
                },
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                items(record.messages, key = { it.id }) { message ->
                    ChatMessageRow(
                        message = message,
                        provider = provider,
                        onCopy = {
                            copyToClipboard(context, "AI 응답", message.text)
                            viewModel.showMessage("응답을 복사했어요")
                        },
                        onShare = { shareText(context, message.text, "${provider.label} 응답 공유") },
                        onRetry = if (!message.isUser && message.id == lastAssistantId) {
                            { viewModel.retryChat(record.id) }
                        } else {
                            null
                        },
                        retryEnabled = !sending,
                    )
                }
                if (sending) {
                    item(key = "typing-row") {
                        TypingRow(provider = provider)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                WorkbenchField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = "${provider.label}에게 이어서 질문…",
                    modifier = Modifier.weight(1f),
                    singleLine = false,
                    maxLines = 4,
                    imeAction = ImeAction.Send,
                    onImeAction = send,
                )
                Spacer(Modifier.width(8.dp))
                IconButtonRound(
                    icon = AppIcons.Send,
                    contentDescription = "보내기",
                    onClick = send,
                    tint = palette.onAccent,
                    background = if (input.isNotBlank() && !sending) palette.accent else palette.cardRaised,
                    size = 44.dp,
                    iconSize = 20.dp,
                    enabled = input.isNotBlank() && !sending,
                )
            }
        }

        if (confirmDelete) {
            ConfirmDialog(
                title = "대화를 삭제할까요?",
                message = "이 대화의 메시지 ${record.messages.size}개가 보관함에서도 함께 지워지고 되돌릴 수 없어요.",
                confirmLabel = "삭제",
                onConfirm = {
                    viewModel.deleteHistoryEntry(record.id)
                    onBack()
                },
                onDismiss = { confirmDelete = false },
            )
        }
    }
}
