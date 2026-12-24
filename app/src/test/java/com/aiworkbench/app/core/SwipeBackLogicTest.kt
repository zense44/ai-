package com.aiworkbench.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeBackLogicTest {

    @Test
    fun edgeZoneIs28dp() {
        assertEquals(28f, SwipeBackLogic.edgePx(1f), 0.001f)
        assertEquals(56f, SwipeBackLogic.edgePx(2f), 0.001f)
        assertEquals(84f, SwipeBackLogic.edgePx(3f), 0.001f)
    }

    @Test
    fun canStartOnlyInsideLeftEdge() {
        val density = 3f
        assertTrue(SwipeBackLogic.canStartAt(0f, density))
        assertTrue(SwipeBackLogic.canStartAt(50f, density))
        assertTrue(SwipeBackLogic.canStartAt(84f, density))
        assertFalse(SwipeBackLogic.canStartAt(85f, density))
        assertFalse(SwipeBackLogic.canStartAt(400f, density))
        assertFalse(SwipeBackLogic.canStartAt(-1f, density))
    }

    @Test
    fun dragOffsetClampsToScreenWidth() {
        assertEquals(0f, SwipeBackLogic.dragOffset(-30f, 1000f), 0.001f)
        assertEquals(120f, SwipeBackLogic.dragOffset(120f, 1000f), 0.001f)
        assertEquals(1000f, SwipeBackLogic.dragOffset(1400f, 1000f), 0.001f)
        assertEquals(0f, SwipeBackLogic.dragOffset(120f, 0f), 0.001f)
    }

    @Test
    fun progressIsClampedRatio() {
        assertEquals(0f, SwipeBackLogic.progress(0f, 1000f), 0.001f)
        assertEquals(0.3f, SwipeBackLogic.progress(300f, 1000f), 0.001f)
        assertEquals(1f, SwipeBackLogic.progress(1500f, 1000f), 0.001f)
        assertEquals(0f, SwipeBackLogic.progress(300f, 0f), 0.001f)
    }

    @Test
    fun shouldPopWhenDraggedAtLeastThirtyPercentOfWidth() {
        val density = 3f
        assertTrue(SwipeBackLogic.shouldPop(dragDx = 300f, velocityDpPerSec = 0f, widthPx = 1000f, density = density))
        assertTrue(SwipeBackLogic.shouldPop(dragDx = 420f, velocityDpPerSec = -200f, widthPx = 1000f, density = density))
        assertFalse(SwipeBackLogic.shouldPop(dragDx = 299f, velocityDpPerSec = 0f, widthPx = 1000f, density = density))
    }

    @Test
    fun shouldPopOnQuickFlickEvenBelowDistanceThreshold() {
        val density = 3f
        // 100px = 33dp, 30% of 1000px would be 300px but flick velocity 900dp/s ≥ 700
        assertTrue(SwipeBackLogic.shouldPop(dragDx = 100f, velocityDpPerSec = 900f, widthPx = 1000f, density = density))
        assertTrue(SwipeBackLogic.shouldPop(dragDx = 48f, velocityDpPerSec = 700f, widthPx = 1000f, density = density))
        // 너무 짧은 플릭(16dp 미만)은 무시
        assertFalse(SwipeBackLogic.shouldPop(dragDx = 40f, velocityDpPerSec = 1500f, widthPx = 1000f, density = density))
        // 느린 짧은 드래그는 복귀
        assertFalse(SwipeBackLogic.shouldPop(dragDx = 150f, velocityDpPerSec = 699f, widthPx = 1000f, density = density))
    }

    @Test
    fun shouldNotPopForZeroOrNegativeMovementOrWidth() {
        assertFalse(SwipeBackLogic.shouldPop(0f, 2000f, 1000f, 3f))
        assertFalse(SwipeBackLogic.shouldPop(-100f, 2000f, 1000f, 3f))
        assertFalse(SwipeBackLogic.shouldPop(500f, 2000f, 0f, 3f))
    }
}
