package com.aiworkbench.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aiworkbench.app.R
import com.aiworkbench.app.core.AiProvider

/** 각 사 공식 심볼 아이콘 리소스 (drawable-nodpi, 512px PNG). */
fun aiIconRes(provider: AiProvider): Int = when (provider) {
    AiProvider.GEMINI -> R.drawable.ic_ai_gemini
    AiProvider.CHATGPT -> R.drawable.ic_ai_chatgpt
    AiProvider.CLAUDE -> R.drawable.ic_ai_claude
}

fun providerColor(provider: AiProvider): Color = Color(provider.accentArgb)

/** Gemini · ChatGPT · Claude 실제 로고. */
@Composable
fun AiBadge(
    provider: AiProvider,
    size: Dp = 26.dp,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(id = aiIconRes(provider)),
        contentDescription = "${provider.label} 로고",
        modifier = modifier.size(size),
    )
}
