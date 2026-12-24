package com.aiworkbench.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 직접 그린 벡터 아이콘 (24dp, 1.7~1.9 stroke).
 * Icon(tint = ...) 가 색을 덮어쓰므로 경로 색은 검정으로 둔다.
 */
object AppIcons {

    private val ink: SolidColor = SolidColor(Color.Black)

    val Back: ImageVector by lazy {
        ImageVector.Builder(name = "Back", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 4.5f)
                lineTo(7.5f, 12f)
                lineTo(15f, 19.5f)
            }
        }.build()
    }

    val Send: ImageVector by lazy {
        ImageVector.Builder(name = "Send", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 19.5f)
                lineTo(12f, 4.8f)
                moveTo(6.2f, 10.6f)
                lineTo(12f, 4.8f)
                lineTo(17.8f, 10.6f)
            }
        }.build()
    }

    val Copy: ImageVector by lazy {
        ImageVector.Builder(name = "Copy", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8.5f, 8.5f)
                lineTo(19.5f, 8.5f)
                lineTo(19.5f, 20f)
                lineTo(8.5f, 20f)
                close()
                moveTo(15.5f, 8.5f)
                lineTo(15.5f, 4.5f)
                lineTo(4.5f, 4.5f)
                lineTo(4.5f, 15.5f)
                lineTo(8.5f, 15.5f)
            }
        }.build()
    }

    val Share: ImageVector by lazy {
        ImageVector.Builder(name = "Share", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 15.5f)
                lineTo(12f, 4f)
                moveTo(7.5f, 8.5f)
                lineTo(12f, 4f)
                lineTo(16.5f, 8.5f)
                moveTo(5f, 13.5f)
                lineTo(5f, 20f)
                lineTo(19f, 20f)
                lineTo(19f, 13.5f)
            }
        }.build()
    }

    val Trash: ImageVector by lazy {
        ImageVector.Builder(name = "Trash", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(9.5f, 7f)
                lineTo(9.5f, 4.5f)
                lineTo(14.5f, 4.5f)
                lineTo(14.5f, 7f)
                moveTo(6.2f, 7f)
                lineTo(7.2f, 20f)
                lineTo(16.8f, 20f)
                lineTo(17.8f, 7f)
                moveTo(10f, 11f)
                lineTo(10f, 16.5f)
                moveTo(14f, 11f)
                lineTo(14f, 16.5f)
            }
        }.build()
    }

    val Star: ImageVector by lazy {
        ImageVector.Builder(name = "Star", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.2f)
                lineTo(14.7f, 8.6f)
                lineTo(20.6f, 9.5f)
                lineTo(16.3f, 13.7f)
                lineTo(17.3f, 19.5f)
                lineTo(12f, 16.7f)
                lineTo(6.7f, 19.5f)
                lineTo(7.7f, 13.7f)
                lineTo(3.4f, 9.5f)
                lineTo(9.3f, 8.6f)
                close()
            }
        }.build()
    }

    val StarFilled: ImageVector by lazy {
        ImageVector.Builder(name = "StarFilled", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = ink) {
                moveTo(12f, 3.2f)
                lineTo(14.7f, 8.6f)
                lineTo(20.6f, 9.5f)
                lineTo(16.3f, 13.7f)
                lineTo(17.3f, 19.5f)
                lineTo(12f, 16.7f)
                lineTo(6.7f, 19.5f)
                lineTo(7.7f, 13.7f)
                lineTo(3.4f, 9.5f)
                lineTo(9.3f, 8.6f)
                close()
            }
        }.build()
    }

    val Refresh: ImageVector by lazy {
        ImageVector.Builder(name = "Refresh", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 12f)
                curveTo(4.5f, 7.8f, 7.8f, 4.5f, 12f, 4.5f)
                curveTo(14.9f, 4.5f, 17.4f, 6.1f, 18.7f, 8.5f)
                moveTo(18.9f, 4.5f)
                lineTo(18.9f, 8.7f)
                lineTo(14.7f, 8.7f)
                moveTo(19.5f, 12f)
                curveTo(19.5f, 16.2f, 16.2f, 19.5f, 12f, 19.5f)
                curveTo(9.1f, 19.5f, 6.6f, 17.9f, 5.3f, 15.5f)
                moveTo(5.1f, 19.5f)
                lineTo(5.1f, 15.3f)
                lineTo(9.3f, 15.3f)
            }
        }.build()
    }

    val Check: ImageVector by lazy {
        ImageVector.Builder(name = "Check", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 12.5f)
                lineTo(10f, 17.5f)
                lineTo(19f, 7f)
            }
        }.build()
    }

    val Close: ImageVector by lazy {
        ImageVector.Builder(name = "Close", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }.build()
    }

    val Eye: ImageVector by lazy {
        ImageVector.Builder(name = "Eye", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2.5f, 12f)
                curveTo(5.5f, 7f, 8.8f, 5f, 12f, 5f)
                curveTo(15.2f, 5f, 18.5f, 7f, 21.5f, 12f)
                curveTo(18.5f, 17f, 15.2f, 19f, 12f, 19f)
                curveTo(8.8f, 19f, 5.5f, 17f, 2.5f, 12f)
                close()
                moveTo(9f, 12f)
                arcToRelative(3f, 3f, 0f, true, true, 6f, 0f)
                arcToRelative(3f, 3f, 0f, true, true, -6f, 0f)
            }
        }.build()
    }

    val EyeOff: ImageVector by lazy {
        ImageVector.Builder(name = "EyeOff", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2.5f, 12f)
                curveTo(5.5f, 7f, 8.8f, 5f, 12f, 5f)
                curveTo(15.2f, 5f, 18.5f, 7f, 21.5f, 12f)
                curveTo(18.5f, 17f, 15.2f, 19f, 12f, 19f)
                curveTo(8.8f, 19f, 5.5f, 17f, 2.5f, 12f)
                close()
                moveTo(4f, 4f)
                lineTo(20f, 20f)
            }
        }.build()
    }

    val Plus: ImageVector by lazy {
        ImageVector.Builder(name = "Plus", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }.build()
    }

    val Edit: ImageVector by lazy {
        ImageVector.Builder(name = "Edit", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 20f)
                lineTo(8.2f, 19.2f)
                lineTo(19.5f, 7.9f)
                lineTo(16.1f, 4.5f)
                lineTo(4.8f, 15.8f)
                close()
                moveTo(14f, 6.6f)
                lineTo(17.4f, 10f)
            }
        }.build()
    }

    val Search: ImageVector by lazy {
        ImageVector.Builder(name = "Search", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 11f)
                arcToRelative(7f, 7f, 0f, true, true, 14f, 0f)
                arcToRelative(7f, 7f, 0f, true, true, -14f, 0f)
                moveTo(16.2f, 16.2f)
                lineTo(21f, 21f)
            }
        }.build()
    }

    val Sparkles: ImageVector by lazy {
        ImageVector.Builder(name = "Sparkles", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = ink) {
                moveTo(11f, 3f)
                curveTo(11.6f, 7.2f, 14.3f, 9.9f, 18.5f, 10.5f)
                curveTo(14.3f, 11.1f, 11.6f, 13.8f, 11f, 18f)
                curveTo(10.4f, 13.8f, 7.7f, 11.1f, 3.5f, 10.5f)
                curveTo(7.7f, 9.9f, 10.4f, 7.2f, 11f, 3f)
                close()
                moveTo(18f, 14f)
                curveTo(18.3f, 16f, 19.2f, 16.9f, 21.2f, 17.2f)
                curveTo(19.2f, 17.5f, 18.3f, 18.4f, 18f, 20.4f)
                curveTo(17.7f, 18.4f, 16.8f, 17.5f, 14.8f, 17.2f)
                curveTo(16.8f, 16.9f, 17.7f, 16f, 18f, 14f)
                close()
            }
        }.build()
    }

    val Library: ImageVector by lazy {
        ImageVector.Builder(name = "Library", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7.5f)
                lineTo(20f, 7.5f)
                lineTo(20f, 20f)
                lineTo(4f, 20f)
                close()
                moveTo(4f, 7.5f)
                lineTo(7f, 4f)
                lineTo(17f, 4f)
                lineTo(20f, 7.5f)
                moveTo(9.5f, 11.5f)
                lineTo(14.5f, 11.5f)
            }
        }.build()
    }

    val Template: ImageVector by lazy {
        ImageVector.Builder(name = "Template", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 3.5f)
                lineTo(13.5f, 3.5f)
                lineTo(18.5f, 8.5f)
                lineTo(18.5f, 20.5f)
                lineTo(7f, 20.5f)
                close()
                moveTo(13.5f, 3.5f)
                lineTo(13.5f, 8.5f)
                lineTo(18.5f, 8.5f)
                moveTo(10f, 12.5f)
                lineTo(15.5f, 12.5f)
                moveTo(10f, 16f)
                lineTo(15.5f, 16f)
            }
        }.build()
    }

    val Sliders: ImageVector by lazy {
        ImageVector.Builder(name = "Sliders", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(4f, 12f)
                lineTo(20f, 12f)
                moveTo(4f, 17f)
                lineTo(20f, 17f)
                moveTo(8f, 5f)
                arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
                arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
                moveTo(12f, 10f)
                arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
                arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
                moveTo(6f, 15f)
                arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
                arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
            }
        }.build()
    }

    val Clock: ImageVector by lazy {
        ImageVector.Builder(name = "Clock", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3.5f, 12f)
                arcToRelative(8.5f, 8.5f, 0f, true, true, 17f, 0f)
                arcToRelative(8.5f, 8.5f, 0f, true, true, -17f, 0f)
                moveTo(12f, 7.5f)
                lineTo(12f, 12f)
                lineTo(15.5f, 14.2f)
            }
        }.build()
    }

    val ChevronRight: ImageVector by lazy {
        ImageVector.Builder(name = "ChevronRight", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 5f)
                lineTo(16f, 12f)
                lineTo(9f, 19f)
            }
        }.build()
    }

    val Warning: ImageVector by lazy {
        ImageVector.Builder(name = "Warning", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(stroke = ink, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 4f)
                lineTo(21f, 19.5f)
                lineTo(3f, 19.5f)
                close()
                moveTo(12f, 9.5f)
                lineTo(12f, 14.5f)
                moveTo(12f, 17f)
                lineTo(12f, 17.2f)
            }
        }.build()
    }
}
