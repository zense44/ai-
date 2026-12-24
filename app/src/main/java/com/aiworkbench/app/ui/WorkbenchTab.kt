package com.aiworkbench.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aiworkbench.app.core.AiProvider
import com.aiworkbench.app.core.WorkbenchMode
import com.aiworkbench.app.ui.components.ActionButton
import com.aiworkbench.app.ui.components.AiBadge
import com.aiworkbench.app.ui.components.AppIcons
import com.aiworkbench.app.ui.components.SectionCard
import com.aiworkbench.app.ui.components.WorkbenchField
import com.aiworkbench.app.ui.components.providerColor
import com.aiworkbench.app.ui.theme.WorkbenchTheme

/** 작업실(홈) 탭 — AI 다중 선택 · 모드 선택 · 프롬프트 입력·전송. */
@Composable
internal fun WorkbenchTab(
    viewModel: WorkbenchViewModel,
    onOpen: (AppScreen) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLibrary: () -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val selected by viewModel.selectedProviders.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val prompt by viewModel.prompt.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()

    val canSend = prompt.isNotBlank() && selected.isNotEmpty()
    val submit: () -> Unit = {
        if (canSend) {
            val screen: AppScreen? = when (mode) {
                WorkbenchMode.CHAT -> viewModel.startChat()?.let { AppScreen.Chat(it) }
                WorkbenchMode.COMPARE -> viewModel.startCompare()?.let { AppScreen.Compare(it) }
                WorkbenchMode.DIVISION -> viewModel.startDivision()?.let { AppScreen.Division(it) }
            }
            if (screen != null) onOpen(screen)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item {
            TabHeader(
                title = "AI 작업실",
                subtitle = "Gemini · ChatGPT · Claude를 한곳에서 비교하고 분업시키고 대화해요",
            )
        }

        item {
            SectionCard(
                title = "AI 선택",
                subtitle = "함께 쓸 AI를 고르세요. 동시 비교는 고른 AI 모두에게, 1:1 대화는 첫 번째 AI에게 보내요.",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiProvider.workbenchOrder.forEach { provider ->
                        ProviderChip(
                            provider = provider,
                            selected = provider in selected,
                            hasKey = settings.hasKey(provider),
                            onClick = { viewModel.toggleProvider(provider) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item {
            SectionCard(title = "모드") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WorkbenchMode.entries.forEach { item ->
                        ModeChip(
                            label = item.label,
                            selected = item == mode,
                            onClick = { viewModel.setMode(item) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = mode.description,
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
            }
        }

        item {
            SectionCard(title = "프롬프트") {
                WorkbenchField(
                    value = prompt,
                    onValueChange = viewModel::setPrompt,
                    placeholder = when (mode) {
                        WorkbenchMode.CHAT -> "${selected.firstOrNull()?.label ?: "AI"}에게 물어볼 내용을 입력하세요"
                        WorkbenchMode.COMPARE -> "세 AI에게 똑같이 물어볼 질문을 입력하세요"
                        WorkbenchMode.DIVISION -> "AI들이 조사하고 검증해 최종안을 만들 주제를 입력하세요"
                    },
                    singleLine = false,
                    maxLines = 6,
                    minHeight = 96.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "템플릿 불러오기",
                    color = palette.textTertiary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    templates.take(8).forEach { template ->
                        TemplateQuickChip(
                            title = template.title,
                            onClick = { viewModel.useTemplate(template) },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                ActionButton(
                    text = when (mode) {
                        WorkbenchMode.CHAT -> "${selected.firstOrNull()?.label ?: "AI"}와 대화 시작"
                        WorkbenchMode.COMPARE -> "${selected.size}개 AI 동시 비교 시작"
                        WorkbenchMode.DIVISION -> "3AI 분업 시작"
                    },
                    onClick = submit,
                    filled = true,
                    icon = AppIcons.Send,
                    enabled = canSend,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (selected.none { settings.hasKey(it) }) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "아직 API 키가 하나도 없어요. 설정 탭에서 키를 입력하면 바로 쓸 수 있어요.",
                        color = palette.warning,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    ActionButton(
                        text = "설정에서 API 키 입력하기",
                        onClick = onOpenSettings,
                        accent = palette.warning,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (history.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "최근 작업",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "보관함에서 모두 보기",
                        color = palette.accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onOpenLibrary),
                    )
                }
            }
            items(history.take(3), key = { it.id }) { entry ->
                HistoryCard(
                    entry = entry,
                    onOpen = { onOpen(AppScreen.LibraryDetail(entry.id)) },
                    onToggleFavorite = { viewModel.toggleFavorite(entry.id) },
                )
            }
        }
    }
}

@Composable
private fun ProviderChip(
    provider: AiProvider,
    selected: Boolean,
    hasKey: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = WorkbenchTheme.colors
    val accent = providerColor(provider)
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.13f) else palette.cardRaised)
            .border(1.dp, if (selected) accent else palette.border, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AiBadge(provider = provider, size = 34.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            text = provider.label,
            color = if (selected) palette.textPrimary else palette.textSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (hasKey) palette.success else palette.textTertiary)
            )
            Text(
                text = if (hasKey) "키 있음" else "키 없음",
                color = if (hasKey) palette.success else palette.textTertiary,
                fontSize = 9.5.sp,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = if (selected) "선택됨" else "눌러서 선택",
            color = if (selected) accent else palette.textTertiary,
            fontSize = 9.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = WorkbenchTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) palette.accentSoft else palette.cardRaised)
            .border(1.dp, if (selected) palette.accentBorder else palette.border, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) palette.accent else palette.textSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun TemplateQuickChip(title: String, onClick: () -> Unit) {
    val palette = WorkbenchTheme.colors
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, palette.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = title,
            color = palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}
