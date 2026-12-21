package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

@Suppress("CheckReturnValue")
val SimpIcons.ErrorOutline: ImageVector
    get() {
        if (_ErrorOutline != null) {
            return _ErrorOutline!!
        }
        _ErrorOutline =
            ImageVector
                .Builder(
                    name = "ErrorOutline",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                ).apply {
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.Companion.NonZero,
                    ) {
                        // Outer circle (radius 10, center 12,12)
                        moveTo(12f, 2f)
                        quadTo(9.93f, 2f, 8.1f, 2.79f)
                        quadTo(6.28f, 3.57f, 4.93f, 4.93f)
                        quadTo(3.58f, 6.27f, 2.79f, 8.1f)
                        quadTo(2f, 9.92f, 2f, 12f)
                        reflectiveQuadToRelative(0.79f, 3.9f)
                        quadTo(3.58f, 17.73f, 4.93f, 19.08f)
                        quadTo(6.28f, 20.43f, 8.1f, 21.21f)
                        quadTo(9.93f, 22f, 12f, 22f)
                        reflectiveQuadToRelative(3.9f, -0.79f)
                        quadToRelative(1.82f, -0.78f, 3.17f, -2.14f)
                        reflectiveQuadToRelative(2.14f, -3.17f)
                        quadTo(22f, 14.08f, 22f, 12f)
                        reflectiveQuadToRelative(-0.79f, -3.9f)
                        quadToRelative(-0.79f, -1.83f, -2.14f, -3.17f)
                        reflectiveQuadTo(15.9f, 2.79f)
                        quadTo(14.07f, 2f, 12f, 2f)
                        close()
                        // Inner cutout circle (radius 8, counter-clockwise for ring fill)
                        moveTo(12f, 20f)
                        quadToRelative(-3.35f, 0f, -5.675f, -2.325f)
                        reflectiveQuadTo(4f, 12f)
                        reflectiveQuadToRelative(2.325f, -5.675f)
                        reflectiveQuadTo(12f, 4f)
                        reflectiveQuadToRelative(5.675f, 2.325f)
                        reflectiveQuadTo(20f, 12f)
                        reflectiveQuadToRelative(-2.325f, 5.675f)
                        reflectiveQuadTo(12f, 20f)
                        close()
                        // Exclamation dot
                        moveTo(12f, 17f)
                        quadToRelative(0.425f, 0f, 0.713f, -0.288f)
                        reflectiveQuadTo(13f, 16f)
                        reflectiveQuadToRelative(-0.288f, -0.712f)
                        reflectiveQuadTo(12f, 15f)
                        reflectiveQuadToRelative(-0.712f, 0.288f)
                        reflectiveQuadTo(11f, 16f)
                        reflectiveQuadToRelative(0.288f, 0.713f)
                        reflectiveQuadTo(12f, 17f)
                        close()
                        // Exclamation bar
                        moveTo(12f, 13f)
                        quadToRelative(0.425f, 0f, 0.713f, -0.288f)
                        reflectiveQuadTo(13f, 12f)
                        verticalLineTo(8f)
                        quadToRelative(0f, -0.425f, -0.288f, -0.712f)
                        reflectiveQuadTo(12f, 7f)
                        reflectiveQuadToRelative(-0.712f, 0.288f)
                        reflectiveQuadTo(11f, 8f)
                        verticalLineToRelative(4f)
                        quadToRelative(0f, 0.425f, 0.288f, 0.713f)
                        reflectiveQuadTo(12f, 13f)
                        close()
                    }
                }.buildSimpIcon()
        return _ErrorOutline!!
    }

private var _ErrorOutline: ImageVector? = null
