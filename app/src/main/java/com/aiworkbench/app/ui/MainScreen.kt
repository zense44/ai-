package com.aiworkbench.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aiworkbench.app.ui.components.AppIcons
import com.aiworkbench.app.ui.components.EdgeSwipeBackContainer
import com.aiworkbench.app.ui.components.NoticeBar
import com.aiworkbench.app.ui.theme.AiWorkbenchTheme
import com.aiworkbench.app.ui.theme.WorkbenchTheme
import kotlinx.coroutines.delay

/** 하단 탭 4개. */
enum class AppTab(
    val label: String,
    val icon: ImageVector,
) {
    WORKBENCH("작업실", AppIcons.Sparkles),
    LIBRARY("보관함", AppIcons.Library),
    TEMPLATES("템플릿", AppIcons.Template),
    SETTINGS("설정", AppIcons.Sliders),
}

/** 탭 위에 쌓이는 하위 화면 (왼쪽 스와이프 뒤로가기 적용 대상). */
sealed interface AppScreen {
    val id: String

    data class Chat(override val id: String) : AppScreen
    data class Compare(override val id: String) : AppScreen
    data class Division(override val id: String) : AppScreen
    data class LibraryDetail(override val id: String) : AppScreen
    data class TemplateEdit(val templateId: String?) : AppScreen {
        override val id: String get() = "template-edit-${templateId ?: "new"}"
    }
}

@Composable
fun MainScreen(viewModel: WorkbenchViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(AppTab.WORKBENCH) }
    val backStack = remember { mutableStateListOf<AppScreen>() }

    LaunchedEffect(notice?.id) {
        if (notice != null) {
            delay(4500L)
            viewModel.dismissNotice()
        }
    }

    AiWorkbenchTheme(theme = settings.theme) {
        val palette = WorkbenchTheme.colors
        val pop: () -> Unit = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
        val open: (AppScreen) -> Unit = { backStack.add(it) }
        val goSettings: () -> Unit = {
            backStack.clear()
            tab = AppTab.SETTINGS
        }

        // 시스템 뒤로가기(Predictive Back 포함) → 화면 스택 한 칸.
        BackHandler(enabled = backStack.isNotEmpty()) { pop() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    when (tab) {
                        AppTab.WORKBENCH -> WorkbenchTab(
                            viewModel = viewModel,
                            onOpen = open,
                            onOpenSettings = goSettings,
                            onOpenLibrary = { tab = AppTab.LIBRARY },
                        )
                        AppTab.LIBRARY -> LibraryTab(
                            viewModel = viewModel,
                            onOpen = open,
                        )
                        AppTab.TEMPLATES -> TemplatesTab(
                            viewModel = viewModel,
                            onEdit = { templateId -> open(AppScreen.TemplateEdit(templateId)) },
                            onUseTemplate = { tab = AppTab.WORKBENCH },
                        )
                        AppTab.SETTINGS -> SettingsTab(viewModel = viewModel)
                    }
                }
                Spacer(Modifier.height(4.dp))
                BottomNav(current = tab, onSelect = { tab = it })
                Spacer(Modifier.height(6.dp))
            }

            // 하위 화면: 왼쪽 끝 스와이프로 뒤로 한 칸.
            val screen = backStack.lastOrNull()
            if (screen != null) {
                EdgeSwipeBackContainer(
                    enabled = settings.edgeSwipeBack,
                    onBack = pop,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.background)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp),
                    ) {
                        when (screen) {
                            is AppScreen.Chat -> ChatScreen(
                                viewModel = viewModel,
                                conversationId = screen.id,
                                onBack = pop,
                            )
                            is AppScreen.Compare -> CompareScreen(
                                viewModel = viewModel,
                                recordId = screen.id,
                                onBack = pop,
                                onOpenSettings = goSettings,
                            )
                            is AppScreen.Division -> DivisionScreen(
                                viewModel = viewModel,
                                recordId = screen.id,
                                onBack = pop,
                            )
                            is AppScreen.LibraryDetail -> LibraryDetailScreen(
                                viewModel = viewModel,
                                recordId = screen.id,
                                onBack = pop,
                            )
                            is AppScreen.TemplateEdit -> TemplateEditScreen(
                                viewModel = viewModel,
                                templateId = screen.templateId,
                                onBack = pop,
                            )
                        }
                    }
                }
            }

            val currentNotice = notice
            if (currentNotice != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    NoticeBar(notice = currentNotice, onDismiss = viewModel::dismissNotice)
                }
            }
        }
    }
}

@Composable
private fun BottomNav(
    current: AppTab,
    onSelect: (AppTab) -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, palette.border, shape)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AppTab.entries.forEach { item ->
            val selected = item == current
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) palette.accentSoft else Color.Transparent)
                    .clickable { onSelect(item) }
                    .padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = if (selected) palette.accent else palette.textTertiary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.label,
                    color = if (selected) palette.accent else palette.textTertiary,
                    fontSize = 10.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

/** 탭 화면 공용 제목 줄. */
@Composable
internal fun TabHeader(
    title: String,
    subtitle: String,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val palette = WorkbenchTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )
        }
        trailing()
    }
}
