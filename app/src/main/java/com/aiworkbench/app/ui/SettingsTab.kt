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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aiworkbench.app.core.AiProvider
import com.aiworkbench.app.core.ConnectionTestResult
import com.aiworkbench.app.data.AppSettings
import com.aiworkbench.app.data.AppTheme
import com.aiworkbench.app.ui.components.ActionButton
import com.aiworkbench.app.ui.components.AiBadge
import com.aiworkbench.app.ui.components.AppIcons
import com.aiworkbench.app.ui.components.ConfirmActionButton
import com.aiworkbench.app.ui.components.IconButtonRound
import com.aiworkbench.app.ui.components.Pill
import com.aiworkbench.app.ui.components.SectionCard
import com.aiworkbench.app.ui.components.ToggleRow
import com.aiworkbench.app.ui.components.WorkbenchField
import com.aiworkbench.app.ui.components.providerColor
import com.aiworkbench.app.ui.theme.PastelPinkDarkPalette
import com.aiworkbench.app.ui.theme.PremiumDarkPalette
import com.aiworkbench.app.ui.theme.WorkbenchTheme

/** 설정 탭 — 테마 스위치 · AI별 API 키/연결 테스트/모델 선택 · 스와이프 뒤로가기 · 기록 전체 삭제. */
@Composable
internal fun SettingsTab(viewModel: WorkbenchViewModel) {
    val palette = WorkbenchTheme.colors
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val testing by viewModel.testingProvider.collectAsStateWithLifecycle()
    val testResults by viewModel.testResults.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item {
            TabHeader(
                title = "설정",
                subtitle = "API 키 · 모델 버전 · 테마 · 스와이프 뒤로가기",
            )
        }

        item {
            SectionCard(
                title = "테마",
                subtitle = "스위치 하나로 프리미엄 다크와 파스텔 핑크 다크를 바꿔요.",
            ) {
                ToggleRow(
                    title = "파스텔 핑크 다크",
                    description = if (settings.theme == AppTheme.PASTEL_PINK_DARK) {
                        "켜짐 · 지금 파스텔 핑크 다크 테마를 쓰고 있어요"
                    } else {
                        "꺼짐 · 지금 프리미엄 다크(#0B0D12) 테마를 쓰고 있어요"
                    },
                    checked = settings.theme == AppTheme.PASTEL_PINK_DARK,
                    onCheckedChange = { on ->
                        viewModel.setTheme(if (on) AppTheme.PASTEL_PINK_DARK else AppTheme.PREMIUM_DARK)
                    },
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeSwatch(
                        label = AppTheme.PREMIUM_DARK.label,
                        background = PremiumDarkPalette.background,
                        card = PremiumDarkPalette.card,
                        accent = PremiumDarkPalette.accent,
                        selected = settings.theme == AppTheme.PREMIUM_DARK,
                        onClick = { viewModel.setTheme(AppTheme.PREMIUM_DARK) },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeSwatch(
                        label = AppTheme.PASTEL_PINK_DARK.label,
                        background = PastelPinkDarkPalette.background,
                        card = PastelPinkDarkPalette.card,
                        accent = PastelPinkDarkPalette.accent,
                        selected = settings.theme == AppTheme.PASTEL_PINK_DARK,
                        onClick = { viewModel.setTheme(AppTheme.PASTEL_PINK_DARK) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        items(AiProvider.workbenchOrder, key = { it.id }) { provider ->
            ProviderSettingsCard(
                provider = provider,
                settings = settings,
                testResult = testResults[provider],
                testing = testing == provider,
                onSaveKey = { key -> viewModel.saveApiKey(provider, key) },
                onClearKey = { viewModel.clearApiKey(provider) },
                onSelectModel = { model -> viewModel.setModel(provider, model) },
                onTest = { viewModel.testConnection(provider) },
            )
        }

        item {
            SectionCard(
                title = "스와이프 뒤로가기",
                subtitle = "아이폰처럼 화면 왼쪽 끝에서 오른쪽으로 밀면 뒤로 한 칸 가요. 대화 · 비교 결과 · 분업 결과 · 보관함 상세 · 템플릿 편집 화면에 적용돼요.",
            ) {
                ToggleRow(
                    title = "왼쪽 스와이프 뒤로가기",
                    description = if (settings.edgeSwipeBack) {
                        "켜짐 · 왼쪽 끝 28dp 안에서 시작해 너비 30% 이상 밀거나 빠르게 플릭하면 뒤로 가요"
                    } else {
                        "꺼짐 · 상단 뒤로가기 버튼과 시스템 뒤로가기만 써요"
                    },
                    checked = settings.edgeSwipeBack,
                    onCheckedChange = viewModel::setEdgeSwipeBack,
                )
            }
        }

        item {
            SectionCard(
                title = "기록 전체 삭제",
                subtitle = "보관함에 저장된 대화 · 동시 비교 · 3AI 분업 기록 ${history.size}건을 모두 지워요. API 키와 템플릿은 그대로 남아요.",
            ) {
                ConfirmActionButton(
                    text = "기록 전체 삭제",
                    confirmText = "한 번 더 누르면 전체 삭제",
                    accent = palette.danger,
                    onConfirm = viewModel::clearAllHistory,
                    enabled = history.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item {
            Text(
                text = "AI 작업실 · v1.0.0 (1)\n진우님 전용 독립 Android 앱\nAPI 키는 Android Keystore(AES-GCM)로 암호화해 이 기기에만 저장돼요.",
                color = palette.textTertiary,
                fontSize = 10.5.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun ThemeSwatch(
    label: String,
    background: Color,
    card: Color,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = WorkbenchTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(palette.cardRaised)
            .border(1.dp, if (selected) palette.accent else palette.border, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(background)
                .border(1.dp, palette.border, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = if (selected) palette.textPrimary else palette.textSecondary,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
            Text(
                text = if (selected) "사용 중" else "눌러서 적용",
                color = if (selected) palette.accent else palette.textTertiary,
                fontSize = 9.5.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ProviderSettingsCard(
    provider: AiProvider,
    settings: AppSettings,
    testResult: ConnectionTestResult?,
    testing: Boolean,
    onSaveKey: (String) -> Unit,
    onClearKey: () -> Unit,
    onSelectModel: (String) -> Unit,
    onTest: () -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val accent = providerColor(provider)
    val hasKey = settings.hasKey(provider)

    var editingKey by remember(provider, hasKey) { mutableStateOf(!hasKey) }
    var keyInput by remember(provider) { mutableStateOf("") }
    var keyVisible by remember(provider) { mutableStateOf(false) }
    var customModel by remember(provider, settings.isCustomModel(provider)) { mutableStateOf(settings.isCustomModel(provider)) }
    var customInput by remember(provider) {
        mutableStateOf(if (settings.isCustomModel(provider)) settings.modelFor(provider) else "")
    }
    var chipScroll = rememberScrollState()

    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AiBadge(provider = provider, size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = provider.displayName,
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${provider.company} · 기본 모델 ${provider.defaultModel}",
                    color = palette.textTertiary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(8.dp))
            Pill(
                text = if (hasKey) "키 등록됨" else "키 없음",
                color = if (hasKey) palette.success else palette.textTertiary,
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "API 키",
            color = palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))

        if (hasKey && !editingKey) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = settings.maskedKey(provider).ifBlank { "••••" },
                    color = palette.textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                ActionButton(
                    text = "변경",
                    onClick = {
                        editingKey = true
                        keyInput = ""
                        keyVisible = false
                    },
                    accent = accent,
                )
                Spacer(Modifier.width(6.dp))
                ActionButton(
                    text = "삭제",
                    onClick = {
                        onClearKey()
                        editingKey = true
                        keyInput = ""
                    },
                    accent = palette.danger,
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WorkbenchField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    placeholder = "${provider.label} API 키 붙여넣기",
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardType = KeyboardType.Password,
                )
                Spacer(Modifier.width(6.dp))
                IconButtonRound(
                    icon = if (keyVisible) AppIcons.EyeOff else AppIcons.Eye,
                    contentDescription = if (keyVisible) "키 숨기기" else "키 보기",
                    onClick = { keyVisible = !keyVisible },
                    size = 42.dp,
                    iconSize = 18.dp,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton(
                    text = "저장",
                    onClick = {
                        onSaveKey(keyInput)
                        if (keyInput.isNotBlank()) {
                            keyInput = ""
                            keyVisible = false
                            editingKey = false
                        }
                    },
                    accent = accent,
                    filled = true,
                    enabled = keyInput.isNotBlank(),
                    modifier = Modifier.weight(1f),
                )
                if (hasKey) {
                    ActionButton(
                        text = "취소",
                        onClick = {
                            editingKey = false
                            keyInput = ""
                            keyVisible = false
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "키는 Android Keystore(AES-GCM)로 암호화해 이 기기에만 저장하고, 화면에는 앞뒤 4자리만 보여요.",
                color = palette.textTertiary,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "모델 버전",
            color = palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(chipScroll),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            provider.modelChips.forEach { chip ->
                val selected = !customModel && settings.modelFor(provider) == chip
                ModelChip(
                    text = chip,
                    selected = selected,
                    accent = accent,
                    onClick = {
                        customModel = false
                        onSelectModel(if (chip == provider.defaultModel) "" else chip)
                    },
                )
            }
            ModelChip(
                text = "직접 입력",
                selected = customModel,
                accent = accent,
                onClick = { customModel = true },
            )
        }
        if (customModel) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                WorkbenchField(
                    value = customInput,
                    onValueChange = { customInput = it },
                    placeholder = "예: gpt-4.1-mini",
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                Spacer(Modifier.width(6.dp))
                ActionButton(
                    text = "적용",
                    onClick = { onSelectModel(customInput.trim()) },
                    accent = accent,
                    filled = true,
                    enabled = customInput.isNotBlank(),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "현재 모델: ${settings.modelFor(provider)}" + if (settings.isCustomModel(provider)) " (직접 입력)" else " (기본)",
            color = palette.textSecondary,
            fontSize = 11.sp,
        )

        Spacer(Modifier.height(14.dp))
        ActionButton(
            text = if (testing) "연결 테스트 중…" else "연결 테스트",
            onClick = onTest,
            accent = accent,
            filled = true,
            icon = AppIcons.Refresh,
            enabled = !testing,
            modifier = Modifier.fillMaxWidth(),
        )
        if (testResult != null) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Top) {
                Pill(
                    text = if (testResult.ok) "성공" else "실패",
                    color = if (testResult.ok) palette.success else palette.danger,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = testResult.message,
                    color = if (testResult.ok) palette.success else palette.danger,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ModelChip(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.18f) else palette.cardRaised)
            .border(1.dp, if (selected) accent else palette.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Text(
            text = text,
            color = if (selected) accent else palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}
