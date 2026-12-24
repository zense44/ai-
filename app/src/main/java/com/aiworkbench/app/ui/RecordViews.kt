package com.aiworkbench.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aiworkbench.app.core.AiProvider
import com.aiworkbench.app.core.ChatMessage
import com.aiworkbench.app.core.CompareEntry
import com.aiworkbench.app.core.DivisionRecord
import com.aiworkbench.app.core.DivisionStageResult
import com.aiworkbench.app.core.DivisionStageStatus
import com.aiworkbench.app.core.Formatters
import com.aiworkbench.app.ui.components.ActionButton
import com.aiworkbench.app.ui.components.AiBadge
import com.aiworkbench.app.ui.components.AppIcons
import com.aiworkbench.app.ui.components.Pill
import com.aiworkbench.app.ui.components.SectionCard
import com.aiworkbench.app.ui.components.providerColor
import com.aiworkbench.app.ui.theme.WorkbenchTheme

/** 기록 화면들이 함께 쓰는 조각들 — 대화 말풍선 · 비교 카드 · 분업 단계 카드 · 최종 리포트. */

@Composable
internal fun SmallAction(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val palette = WorkbenchTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(palette.cardRaised)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) palette.textSecondary else palette.textTertiary,
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            color = if (enabled) palette.textSecondary else palette.textTertiary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
internal fun PromptCard(label: String, text: String) {
    val palette = WorkbenchTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, palette.border, shape)
            .padding(14.dp),
    ) {
        Text(
            text = label,
            color = palette.textTertiary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        SelectionContainer {
            Text(
                text = text,
                color = palette.textPrimary,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
            )
        }
    }
}

@Composable
internal fun ChatMessageRow(
    message: ChatMessage,
    provider: AiProvider,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onRetry: (() -> Unit)? = null,
    retryEnabled: Boolean = true,
) {
    val palette = WorkbenchTheme.colors
    if (message.isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            val shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 6.dp,
            )
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(shape)
                    .background(palette.accent)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            ) {
                SelectionContainer {
                    Text(
                        text = message.text,
                        color = palette.onAccent,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                    )
                }
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AiBadge(provider = provider, size = 20.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = message.model?.takeIf { it.isNotBlank() } ?: provider.label,
                    color = providerColor(provider),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!message.failed && message.latencyMs != null) {
                    Spacer(Modifier.width(6.dp))
                    Pill(
                        text = Formatters.formatLatency(message.latencyMs),
                        color = palette.textSecondary,
                        fontSizeSp = 9.5.sp,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            val shape = RoundedCornerShape(
                topStart = 6.dp,
                topEnd = 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.card)
                    .border(
                        width = 1.dp,
                        color = if (message.failed) palette.danger.copy(alpha = 0.5f) else palette.border,
                        shape = shape,
                    )
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            ) {
                if (message.failed) {
                    Text(
                        text = message.error ?: "응답을 받지 못했어요.",
                        color = palette.danger,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    )
                } else {
                    SelectionContainer {
                        Text(
                            text = message.text,
                            color = palette.textPrimary,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (message.failed) {
                    if (onRetry != null) {
                        SmallAction(
                            text = "다시 시도",
                            icon = AppIcons.Refresh,
                            enabled = retryEnabled,
                            onClick = onRetry,
                        )
                    }
                } else {
                    SmallAction(text = "복사", icon = AppIcons.Copy, onClick = onCopy)
                    SmallAction(text = "공유", icon = AppIcons.Share, onClick = onShare)
                    if (onRetry != null) {
                        SmallAction(
                            text = "재시도",
                            icon = AppIcons.Refresh,
                            enabled = retryEnabled,
                            onClick = onRetry,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TypingRow(provider: AiProvider) {
    val palette = WorkbenchTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AiBadge(provider = provider, size = 20.dp)
        Spacer(Modifier.width(8.dp))
        CircularProgressIndicator(
            modifier = Modifier.size(14.dp),
            strokeWidth = 2.dp,
            color = palette.accent,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${provider.label}가 답하는 중…",
            color = palette.textSecondary,
            fontSize = 12.sp,
        )
    }
}

/** 동시 비교 한 AI 카드. pending 이면 응답을 기다리는 중으로 표시한다. */
@Composable
internal fun CompareEntryCard(
    entry: CompareEntry,
    pending: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
) {
    val palette = WorkbenchTheme.colors
    val provider = entry.provider
    val accent = providerColor(provider)
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, if (pending) accent.copy(alpha = 0.5f) else palette.border, shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AiBadge(provider = provider, size = 26.dp)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = provider.label,
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = entry.model.ifBlank { provider.defaultModel },
                    color = palette.textTertiary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (entry.latencyMs != null) {
                Pill(text = Formatters.formatLatency(entry.latencyMs), color = accent)
            }
        }
        Spacer(Modifier.height(10.dp))

        when {
            entry.keyMissing -> {
                Text(
                    text = entry.error ?: "${provider.label} API 키가 등록되지 않았어요.",
                    color = palette.textSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                )
                if (onOpenSettings != null) {
                    Spacer(Modifier.height(10.dp))
                    ActionButton(
                        text = "설정에서 ${provider.label} 키 입력",
                        onClick = onOpenSettings,
                        accent = accent,
                        filled = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            pending -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = accent,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "응답을 기다리는 중…",
                        color = palette.textSecondary,
                        fontSize = 12.5.sp,
                    )
                }
            }
            entry.ok -> {
                SelectionContainer {
                    Text(
                        text = entry.text,
                        color = palette.textPrimary,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Pill(text = Formatters.formatChars(entry.charCount), color = palette.textSecondary)
                    val tokens = Formatters.formatTokens(entry.totalTokens)
                    if (tokens.isNotEmpty()) Pill(text = tokens, color = palette.textSecondary)
                    Spacer(Modifier.weight(1f))
                    SmallAction(text = "복사", icon = AppIcons.Copy, onClick = onCopy)
                    SmallAction(text = "공유", icon = AppIcons.Share, onClick = onShare)
                }
            }
            else -> {
                Text(
                    text = entry.error ?: "${provider.label} 응답을 받지 못했어요.",
                    color = palette.danger,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                )
                if (onRetry != null) {
                    Spacer(Modifier.height(10.dp))
                    ActionButton(
                        text = "이 비교 다시 시도",
                        onClick = onRetry,
                        accent = accent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** 3AI 분업 한 단계 카드. */
@Composable
internal fun DivisionStageCard(stage: DivisionStageResult, running: Boolean) {
    val palette = WorkbenchTheme.colors
    val provider = stage.provider
    val accent = providerColor(provider)
    val status = stage.statusEnum
    val shape = RoundedCornerShape(20.dp)
    val statusColor = when (status) {
        DivisionStageStatus.DONE -> palette.success
        DivisionStageStatus.RUNNING -> palette.accent
        DivisionStageStatus.FAILED -> palette.danger
        DivisionStageStatus.SKIPPED, DivisionStageStatus.PENDING -> palette.textTertiary
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, if (status == DivisionStageStatus.RUNNING) accent.copy(alpha = 0.5f) else palette.border, shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stage.index.toString(),
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stage.title,
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${provider.label} · ${stage.model.ifBlank { provider.defaultModel }}",
                    color = palette.textTertiary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Pill(text = status.label, color = statusColor)
        }
        if (!stage.note.isNullOrBlank() && status != DivisionStageStatus.DONE) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stage.note,
                color = palette.textTertiary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
        when (status) {
            DivisionStageStatus.DONE -> {
                Spacer(Modifier.height(10.dp))
                SelectionContainer {
                    Text(
                        text = stage.text,
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        lineHeight = 19.5.sp,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val latency = Formatters.formatLatency(stage.latencyMs)
                    if (stage.latencyMs != null) Pill(text = latency, color = palette.textSecondary)
                    val chars = Formatters.formatChars(stage.text.length)
                    Pill(text = chars, color = palette.textSecondary)
                    val tokens = Formatters.formatTokens(stage.totalTokens)
                    if (tokens.isNotEmpty()) Pill(text = tokens, color = palette.textSecondary)
                }
            }
            DivisionStageStatus.RUNNING -> {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = accent,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${provider.label}가 이 단계를 작업 중…",
                        color = palette.textSecondary,
                        fontSize = 12.5.sp,
                    )
                }
            }
            DivisionStageStatus.FAILED -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stage.error ?: "${provider.label} 응답을 받지 못했어요.",
                    color = palette.danger,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                )
            }
            DivisionStageStatus.SKIPPED -> Unit
            DivisionStageStatus.PENDING -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (running) "앞 단계가 끝나면 이어서 시작해요." else "아직 시작하지 않았어요.",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

/** 3AI 분업 전체 리포트 카드. */
@Composable
internal fun FinalReportCard(
    record: DivisionRecord,
    running: Boolean,
    onCopyAll: () -> Unit,
    onShareAll: () -> Unit,
) {
    val palette = WorkbenchTheme.colors
    SectionCard(
        title = "최종 리포트",
        subtitle = if (running) "모든 단계가 끝나면 리포트가 완성돼요." else "단계별 결과를 한 편으로 묶은 저장·공유용 리포트예요.",
    ) {
        if (record.finalReport.isBlank()) {
            if (running) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = palette.accent,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(text = "리포트를 정리하는 중…", color = palette.textSecondary, fontSize = 12.5.sp)
                }
            } else {
                Text(text = "아직 리포트가 없어요. '분업 다시 실행'을 눌러 보세요.", color = palette.textSecondary, fontSize = 12.sp)
            }
        } else {
            SelectionContainer {
                Text(
                    text = record.finalReport,
                    color = palette.textPrimary,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton(
                    text = "전체 복사",
                    onClick = onCopyAll,
                    icon = AppIcons.Copy,
                    modifier = Modifier.weight(1f),
                )
                ActionButton(
                    text = "전체 공유",
                    onClick = onShareAll,
                    icon = AppIcons.Share,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
