package com.aiworkbench.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowInsetsControllerCompat
import com.aiworkbench.app.data.AppTheme

/**
 * AI 작업실의 두 가지 다크 팔레트.
 *
 * - 프리미엄 다크(기본): 배경 #0B0D12 · 서피스 #151821 · 카드 #1F2430 · 1dp 테두리
 * - 파스텔 핑크 다크: 설정 탭 상단 스위치로 전환
 */
data class WorkbenchPalette(
    val background: Color,
    val surface: Color,
    val card: Color,
    val cardRaised: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentBorder: Color,
    val onAccent: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
)

val PremiumDarkPalette = WorkbenchPalette(
    background = Color(0xFF0B0D12),
    surface = Color(0xFF151821),
    card = Color(0xFF1F2430),
    cardRaised = Color(0xFF262C3A),
    border = Color(0xFF2B3242),
    borderStrong = Color(0xFF3A4358),
    textPrimary = Color(0xFFF4F6FB),
    textSecondary = Color(0xFF9AA3B5),
    textTertiary = Color(0xFF6B7488),
    accent = Color(0xFF8B9CFF),
    accentSoft = Color(0x268B9CFF),
    accentBorder = Color(0x668B9CFF),
    onAccent = Color(0xFF0B1020),
    success = Color(0xFF4ADE80),
    successSoft = Color(0x264ADE80),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0x26FBBF24),
    danger = Color(0xFFFF6B72),
    dangerSoft = Color(0x26FF6B72),
)

val PastelPinkDarkPalette = WorkbenchPalette(
    background = Color(0xFF150E14),
    surface = Color(0xFF1F1420),
    card = Color(0xFF2B1B2B),
    cardRaised = Color(0xFF352235),
    border = Color(0xFF412C40),
    borderStrong = Color(0xFF573B55),
    textPrimary = Color(0xFFFFF1F7),
    textSecondary = Color(0xFFD0AEC2),
    textTertiary = Color(0xFF9A7C8F),
    accent = Color(0xFFFF9EC4),
    accentSoft = Color(0x2BFF9EC4),
    accentBorder = Color(0x73FF9EC4),
    onAccent = Color(0xFF3A0F23),
    success = Color(0xFF86EFAC),
    successSoft = Color(0x2686EFAC),
    warning = Color(0xFFFCD34D),
    warningSoft = Color(0x26FCD34D),
    danger = Color(0xFFFF7A90),
    dangerSoft = Color(0x26FF7A90),
)

val LocalWorkbenchPalette = staticCompositionLocalOf { PremiumDarkPalette }

object WorkbenchTheme {
    val colors: WorkbenchPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalWorkbenchPalette.current
}

fun paletteFor(theme: AppTheme): WorkbenchPalette = when (theme) {
    AppTheme.PREMIUM_DARK -> PremiumDarkPalette
    AppTheme.PASTEL_PINK_DARK -> PastelPinkDarkPalette
}

@Composable
fun AiWorkbenchTheme(
    theme: AppTheme = AppTheme.PREMIUM_DARK,
    content: @Composable () -> Unit,
) {
    val palette = paletteFor(theme)
    val scheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        secondary = palette.accent,
        onSecondary = palette.onAccent,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.card,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.cardRaised,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.textTertiary,
        error = palette.danger,
        onError = palette.onAccent,
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = palette.background.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = palette.background.toArgb()
            val controller = WindowInsetsControllerCompat(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

    CompositionLocalProvider(LocalWorkbenchPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography(),
            content = content,
        )
    }
}
