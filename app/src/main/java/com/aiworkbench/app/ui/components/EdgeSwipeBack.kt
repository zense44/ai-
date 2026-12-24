package com.aiworkbench.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import com.aiworkbench.app.core.SwipeBackLogic
import com.aiworkbench.app.ui.theme.WorkbenchTheme
import kotlinx.coroutines.launch

/**
 * 아이폰식 '왼쪽 끝에서 옆으로 밀어 뒤로 한 칸' 제스처 컨테이너.
 *
 * - 화면 왼쪽 끝 [SwipeBackLogic.EDGE_WIDTH_DP] 안에서 손가락이 내려와야 반응한다.
 * - 끄는 동안 화면이 손가락을 따라 오른쪽으로 밀리고, 놓을 때 임계값(너비 30% 또는 빠른 플릭)을
 *   넘으면 화면이 오른쪽으로 빠져나가며 [onBack] 을 부른다. 못 넘으면 제자리로 스프링 복귀.
 * - 상단 뒤로가기 버튼·시스템 뒤로가기(Predictive Back 포함)와 함께 그대로 쓸 수 있다.
 */
@Composable
fun EdgeSwipeBackContainer(
    enabled: Boolean = true,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val animatable = remember { Animatable(0f) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat()
        val effectiveOffset = if (dragging) dragOffset else animatable.value

        // 화면이 밀려나며 뒤쪽에 드러나는 배경
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = effectiveOffset }
                .pointerInput(enabled, widthPx) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!SwipeBackLogic.canStartAt(down.position.x, density)) return@awaitEachGesture

                        var totalDx = 0f
                        var smoothedVelocityPx = 0f
                        var lastTime = down.uptimeMillis
                        var moved = false

                        val completed = drag(down.id) { change ->
                            val dx = change.positionChange().x
                            val dtMs = (change.uptimeMillis - lastTime).coerceAtLeast(1L)
                            lastTime = change.uptimeMillis
                            if (dx != 0f) {
                                totalDx += dx
                                val instant = dx / dtMs * 1000f
                                smoothedVelocityPx = if (!moved) instant else smoothedVelocityPx * 0.6f + instant * 0.4f
                                moved = true
                            }
                            if (totalDx < 0f) totalDx = 0f
                            dragOffset = SwipeBackLogic.dragOffset(totalDx, widthPx)
                            dragging = true
                            change.consume()
                        }

                        val velocityDpPerSec = if (density > 0f) smoothedVelocityPx / density else 0f
                        val shouldPop = completed &&
                            SwipeBackLogic.shouldPop(totalDx, velocityDpPerSec, widthPx, density)

                        scope.launch {
                            // 드래그 중이던 위치에서 애니메이션을 이어받는다.
                            animatable.snapTo(dragOffset)
                            dragging = false
                            if (shouldPop) {
                                animatable.animateTo(widthPx, animationSpec = tween(durationMillis = 170))
                                dragOffset = 0f
                                onBack()
                                animatable.snapTo(0f)
                            } else {
                                animatable.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        stiffness = Spring.StiffnessMediumLow,
                                        dampingRatio = 0.85f,
                                    ),
                                )
                                dragOffset = 0f
                            }
                        }
                    }
                },
        ) {
            content()
        }
    }
}
