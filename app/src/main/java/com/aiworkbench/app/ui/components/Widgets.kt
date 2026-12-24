package com.aiworkbench.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aiworkbench.app.core.AiProvider
import com.aiworkbench.app.core.HistoryKind
import com.aiworkbench.app.ui.Notice
import com.aiworkbench.app.ui.theme.WorkbenchTheme
import kotlinx.coroutines.delay

/** AI 작업실 공용 위젯 — 1dp 테두리 카드 · 필드 · 버튼 · 배지. */

@Composable
internal fun SectionCard(
    title: String? = null,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.border, shape)
            .padding(16.dp),
    ) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        if (!subtitle.isNullOrBlank()) {
            if (!title.isNullOrBlank()) Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )
        }
        if (!title.isNullOrBlank() || !subtitle.isNullOrBlank()) Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
internal fun WorkbenchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    maxLines: Int = 6,
    minHeight: Dp = 0.dp,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    backgroundColor: Color? = null,
) {
    val palette = WorkbenchTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val focusManager = LocalFocusManager.current
    val submit: () -> Unit = {
        focusManager.clearFocus()
        onImeAction?.invoke()
    }
    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(shape)
            .background(backgroundColor ?: palette.cardRaised)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.TopStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else maxLines,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onDone = { submit() },
                onGo = { submit() },
                onSearch = { submit() },
                onSend = { submit() },
            ),
            visualTransformation = visualTransformation,
            textStyle = TextStyle(
                color = if (enabled) palette.textPrimary else palette.textTertiary,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
            ),
            cursorBrush = SolidColor(palette.accent),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            color = palette.textTertiary,
                            fontSize = 13.sp,
                            maxLines = if (singleLine) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

@Composable
internal fun Pill(
    text: String,
    color: Color,
    fontSizeSp: TextUnit = 10.5.sp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = color,
            fontSize = fontSizeSp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
internal fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color? = null,
    filled: Boolean = false,
    icon: ImageVector? = null,
    iconAtEnd: Boolean = false,
    fontSizeSp: TextUnit = 12.5.sp,
) {
    val palette = WorkbenchTheme.colors
    val accentColor = accent ?: palette.accent
    val shape = RoundedCornerShape(14.dp)
    val background = when {
        !enabled -> palette.cardRaised
        filled -> accentColor
        else -> palette.cardRaised
    }
    val foreground = when {
        !enabled -> palette.textTertiary
        filled -> palette.onAccent
        else -> accentColor
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null && !iconAtEnd) {
                Icon(imageVector = icon, contentDescription = null, tint = foreground, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = text,
                color = foreground,
                fontSize = fontSizeSp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (icon != null && iconAtEnd) {
                Spacer(Modifier.width(3.dp))
                Icon(imageVector = icon, contentDescription = null, tint = foreground, modifier = Modifier.size(15.dp))
            }
        }
    }
}

/** 아이콘만 있는 작은 버튼 (복사·공유·즐겨찾기·뒤로가기 등). */
@Composable
internal fun IconButtonRound(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    background: Color? = null,
    size: Dp = 34.dp,
    iconSize: Dp = 17.dp,
    enabled: Boolean = true,
) {
    val palette = WorkbenchTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background ?: palette.cardRaised)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) (tint ?: palette.textSecondary) else palette.textTertiary,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
internal fun WorkbenchSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = WorkbenchTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = palette.onAccent,
            checkedTrackColor = palette.accent,
            checkedBorderColor = palette.accent,
            uncheckedThumbColor = palette.textSecondary,
            uncheckedTrackColor = palette.cardRaised,
            uncheckedBorderColor = palette.textTertiary,
        ),
    )
}

@Composable
internal fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = WorkbenchTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                color = palette.textSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
        Spacer(Modifier.width(10.dp))
        WorkbenchSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** 두 번 눌러야 실행되는 확인 버튼 (4초 안에 두 번째 탭). */
@Composable
internal fun ConfirmActionButton(
    text: String,
    confirmText: String,
    accent: Color? = null,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
) {
    val palette = WorkbenchTheme.colors
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed) {
        if (armed) {
            delay(4000L)
            armed = false
        }
    }
    ActionButton(
        text = if (armed) confirmText else text,
        onClick = {
            if (armed) {
                armed = false
                onConfirm()
            } else {
                armed = true
            }
        },
        modifier = modifier,
        enabled = enabled,
        accent = if (armed) palette.danger else (accent ?: palette.accent),
        filled = filled || armed,
    )
}

@Composable
internal fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val palette = WorkbenchTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.border, shape)
            .padding(horizontal = 18.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            color = palette.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = description,
            color = palette.textSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        content()
    }
}

@Composable
internal fun Hairline(modifier: Modifier = Modifier) {
    val palette = WorkbenchTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(palette.border),
    )
}

@Composable
internal fun NoticeBar(
    notice: Notice,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = WorkbenchTheme.colors
    val tint = if (notice.isError) palette.danger else palette.success
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.35f), shape)
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = notice.text,
            color = tint,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        IconButtonRound(
            icon = AppIcons.Close,
            contentDescription = "알림 닫기",
            onClick = onDismiss,
            tint = tint,
            background = Color.Transparent,
            size = 28.dp,
            iconSize = 14.dp,
        )
    }
}

@Composable
internal fun KindBadge(kind: HistoryKind) {
    val palette = WorkbenchTheme.colors
    val tint = when (kind) {
        HistoryKind.CHAT -> palette.accent
        HistoryKind.COMPARE -> palette.warning
        HistoryKind.DIVISION -> palette.success
    }
    Pill(text = kind.label, color = tint)
}

/** 기록에 쓰인 AI들의 실제 아이콘을 겹치지 않게 나열. */
@Composable
internal fun ProviderIconRow(
    providerIds: List<String>,
    iconSize: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        providerIds.forEach { pid ->
            val provider = AiProvider.fromId(pid) ?: return@forEach
            AiBadge(provider = provider, size = iconSize)
        }
    }
}

/** 상세 화면 공용 상단 바: 뒤로가기 · 제목 · 오른쪽 액션. */
@Composable
internal fun ScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val palette = WorkbenchTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButtonRound(
                icon = AppIcons.Back,
                contentDescription = "뒤로",
                onClick = onBack,
                tint = palette.textPrimary,
                background = palette.card,
                size = 38.dp,
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(10.dp))
        }
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        actions()
    }
}
