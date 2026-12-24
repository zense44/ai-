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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aiworkbench.app.core.AiProvider
import com.aiworkbench.app.core.ChatRecord
import com.aiworkbench.app.core.CompareRecord
import com.aiworkbench.app.core.DivisionRecord
import com.aiworkbench.app.core.Formatters
import com.aiworkbench.app.core.HistoryEntry
import com.aiworkbench.app.core.HistoryFilter
import com.aiworkbench.app.core.HistoryKind
import com.aiworkbench.app.ui.components.AiBadge
import com.aiworkbench.app.ui.components.AppIcons
import com.aiworkbench.app.ui.components.EmptyStateCard
import com.aiworkbench.app.ui.components.IconButtonRound
import com.aiworkbench.app.ui.components.KindBadge
import com.aiworkbench.app.ui.components.ProviderIconRow
import com.aiworkbench.app.ui.components.SectionCard
import com.aiworkbench.app.ui.components.WorkbenchField
import com.aiworkbench.app.ui.components.providerColor
import com.aiworkbench.app.ui.theme.WorkbenchTheme

/** 보관함 탭 — 기록 검색 · 종류/AI 필터 · 즐겨찾기 · 상세 보기. */
@Composable
internal fun LibraryTab(
    viewModel: WorkbenchViewModel,
    onOpen: (AppScreen) -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val history by viewModel.history.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf<HistoryKind?>(null) }
    var providerId by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }

    val filtered = remember(history, query, kind, providerId, favoritesOnly) {
        HistoryFilter.apply(
            items = history,
            query = query,
            kind = kind,
            providerId = providerId,
            favoritesOnly = favoritesOnly,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item {
            TabHeader(
                title = "보관함",
                subtitle = "대화 · 동시 비교 · 3AI 분업 기록 ${history.size}건",
            )
        }
        item {
            SectionCard {
                WorkbenchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "제목 · 내용 검색",
                    modifier = Modifier.fillMaxWidth(),
                    imeAction = ImeAction.Search,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        text = "전체 ${history.size}",
                        selected = kind == null,
                        onClick = { kind = null },
                    )
                    HistoryKind.entries.forEach { item ->
                        val count = history.count { it.kind == item }
                        FilterChip(
                            text = "${item.label} $count",
                            selected = kind == item,
                            onClick = { kind = if (kind == item) null else item },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        text = "모든 AI",
                        selected = providerId == null,
                        onClick = { providerId = null },
                    )
                    AiProvider.workbenchOrder.forEach { provider ->
                        ProviderFilterChip(
                            provider = provider,
                            selected = providerId == provider.id,
                            onClick = { providerId = if (providerId == provider.id) null else provider.id },
                        )
                    }
                    FilterChip(
                        text = "★ 즐겨찾기만",
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        selectedColor = palette.warning,
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = AppIcons.Library,
                    title = if (history.isEmpty()) "아직 기록이 없어요" else "조건에 맞는 기록이 없어요",
                    description = if (history.isEmpty()) {
                        "작업실에서 AI와 대화하거나 비교·분업을 시작하면 이곳에 자동으로 저장돼요."
                    } else {
                        "검색어나 필터를 바꿔 보세요."
                    },
                )
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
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
internal fun HistoryCard(
    entry: HistoryEntry,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.border, shape)
            .clickable(onClick = onOpen)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KindBadge(entry.kind)
            Spacer(Modifier.width(8.dp))
            Text(
                text = Formatters.formatTimestamp(entry.updatedAt),
                color = palette.textTertiary,
                fontSize = 10.5.sp,
                modifier = Modifier.weight(1f),
            )
            ProviderIconRow(providerIds = entry.providerIds, iconSize = 17.dp)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = entry.title.ifBlank { entry.kind.label },
            color = palette.textPrimary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = entry.preview,
            color = palette.textSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val meta = when (entry) {
                is ChatRecord -> "질문 ${entry.messages.count { it.isUser }}개"
                is CompareRecord -> "응답 ${entry.okCount}/${entry.entries.size}"
                is DivisionRecord -> "${entry.doneCount}/${entry.stages.size}단계 완료"
            }
            Text(
                text = meta,
                color = palette.textTertiary,
                fontSize = 10.5.sp,
                modifier = Modifier.weight(1f),
            )
            IconButtonRound(
                icon = if (entry.favorite) AppIcons.StarFilled else AppIcons.Star,
                contentDescription = "즐겨찾기",
                onClick = onToggleFavorite,
                tint = if (entry.favorite) palette.warning else palette.textSecondary,
                background = palette.cardRaised,
                size = 32.dp,
                iconSize = 16.dp,
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun FilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    selectedColor: Color? = null,
) {
    val palette = WorkbenchTheme.colors
    val color = selectedColor ?: palette.accent
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) color.copy(alpha = 0.16f) else palette.cardRaised)
            .border(1.dp, if (selected) color else palette.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Text(
            text = text,
            color = if (selected) color else palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

@Composable
private fun ProviderFilterChip(
    provider: AiProvider,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val accent = providerColor(provider)
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.16f) else palette.cardRaised)
            .border(1.dp, if (selected) accent else palette.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AiBadge(provider = provider, size = 15.dp)
        Spacer(Modifier.width(5.dp))
        Text(
            text = provider.label,
            color = if (selected) accent else palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}
