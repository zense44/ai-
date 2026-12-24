package com.aiworkbench.app.core

/**
 * 아이폰식 '왼쪽 끝에서 옆으로 밀어 뒤로 한 칸' 제스처의 순수 판정 로직.
 * 화면 쪽 [com.aiworkbench.app.ui.components.EdgeSwipeBackContainer] 가 이 함수들만 호출한다.
 *
 * 규칙
 * - 화면 왼쪽 끝 [EDGE_WIDTH_DP] 안에서 손가락이 내려와야 시작한다.
 * - 오른쪽으로 누적 이동 거리가 화면 너비의 [POP_FRACTION] 이상이면 뒤로 간다.
 * - 짧게 밀어도 [FLICK_VELOCITY_DP_PER_SEC] 이상의 빠른 플릭이고 [MIN_FLICK_DISTANCE_DP] 이상 이동했으면 뒤로 간다.
 */
object SwipeBackLogic {
    const val EDGE_WIDTH_DP = 28f
    const val POP_FRACTION = 0.30f
    const val FLICK_VELOCITY_DP_PER_SEC = 700f
    const val MIN_FLICK_DISTANCE_DP = 16f

    fun edgePx(density: Float): Float = EDGE_WIDTH_DP * density.coerceAtLeast(0.1f)

    fun canStart(startX: Float, edgePx: Float): Boolean = startX >= 0f && startX <= edgePx

    /** dp 단위 밀도만 받는 편의 함수. */
    fun canStartAt(startX: Float, density: Float): Boolean = canStart(startX, edgePx(density))

    /** 손가락을 따라 움직일 화면 이동량(px). 0 ~ 화면 너비로 제한. */
    fun dragOffset(dragDx: Float, widthPx: Float): Float = dragDx.coerceIn(0f, widthPx.coerceAtLeast(0f))

    fun progress(dragDx: Float, widthPx: Float): Float = if (widthPx <= 0f) 0f else (dragDx / widthPx).coerceIn(0f, 1f)

    fun shouldPop(
        dragDx: Float,
        velocityDpPerSec: Float,
        widthPx: Float,
        density: Float,
    ): Boolean {
        if (widthPx <= 0f || dragDx <= 0f) return false
        if (dragDx / widthPx >= POP_FRACTION) return true
        val minFlickPx = MIN_FLICK_DISTANCE_DP * density.coerceAtLeast(0.1f)
        return velocityDpPerSec >= FLICK_VELOCITY_DP_PER_SEC && dragDx >= minFlickPx
    }
}
