package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.maxrave.simpmusic.expect.ui.SHARED_GLASS_BLUR_SCALE
import com.maxrave.simpmusic.expect.ui.SHARED_GLASS_HEAVY_BLUR_DP
import com.maxrave.simpmusic.expect.ui.SHARED_GLASS_HEAVY_BLUR_SCALE
import com.maxrave.simpmusic.expect.ui.SHARED_GLASS_STANDARD_BLUR_DP
import com.maxrave.simpmusic.expect.ui.computeCascadedResidualBlurPx
import com.maxrave.simpmusic.expect.ui.computeSharedBlurLayerSpec
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class LiquidGlassOptimizationTest {

    @Test
    fun glassColorControlsMatrixMatchesKyantColorControlsExactly() {
        val m = buildGlassColorControlsMatrix(brightness = 0.07f, contrast = 1.03f, saturation = 1.75f)
        assertEquals(20, m.size)

        val invSat = 1f - 1.75f
        val r = 0.213f * invSat
        val g = 0.715f * invSat
        val b = 0.072f * invSat
        val t = (0.5f - 1.03f * 0.5f + 0.07f) * 255f
        val cr = 1.03f * r
        val cg = 1.03f * g
        val cb = 1.03f * b
        val cs = 1.03f * 1.75f

        val expected =
            floatArrayOf(
                cr + cs, cg, cb, 0f, t,
                cr, cg + cs, cb, 0f, t,
                cr, cg, cb + cs, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            )
        for (i in expected.indices) {
            assertTrue(
                abs(expected[i] - m[i]) < 1e-5f,
                "Matrix mismatch at index $i: expected=${expected[i]} actual=${m[i]}",
            )
        }
    }

    @Test
    fun blurDownsamplePolicyUsesHalfScaleAtOrAboveThresholdAndFullBelow() {
        val below = computeBlurDownsampleSpec(widthPx = 300f, heightPx = 120f, blurPx = 11.9f)
        assertFalse(below.isDownsampled)
        assertEquals(1f, below.scale)
        assertEquals(300, below.layerWidth)
        assertEquals(120, below.layerHeight)
        assertEquals(11.9f, below.effectiveBlurPx)

        val atThreshold = computeBlurDownsampleSpec(widthPx = 301f, heightPx = 121f, blurPx = 12f)
        assertTrue(atThreshold.isDownsampled)
        assertEquals(0.5f, atThreshold.scale)
        assertEquals(151, atThreshold.layerWidth)
        assertEquals(61, atThreshold.layerHeight)
        assertEquals(6f, atThreshold.effectiveBlurPx)

        val largeBlur = computeBlurDownsampleSpec(widthPx = 1080f, heightPx = 180f, blurPx = 48f)
        assertTrue(largeBlur.isDownsampled)
        assertEquals(540, largeBlur.layerWidth)
        assertEquals(90, largeBlur.layerHeight)
        assertEquals(24f, largeBlur.effectiveBlurPx)
    }

    @Test
    fun blurEffectCacheReusesInstanceUntilRadiusChanges() {
        val cache = GlassBlurEffectCache()
        val first = cache.obtain(12f)
        val second = cache.obtain(12.005f)
        assertSame(first, second)

        val updated = cache.obtain(14f)
        assertNotSame(first, updated)
    }

    @Test
    fun rimDrawCacheReusesAllocationsAcrossIdenticalFramesAndInvalidatesOnChange() {
        val cache = GlassRimDrawCache()
        val density = Density(2f)
        val a = cache.obtain(Size(200f, 64f), LayoutDirection.Ltr, density, CircleShape, isDark = true, rimAlpha = 1f, strokePx = 2f)
        val b = cache.obtain(Size(200f, 64f), LayoutDirection.Ltr, density, CircleShape, isDark = true, rimAlpha = 1f, strokePx = 2f)
        assertSame(a, b)

        val resized = cache.obtain(Size(240f, 64f), LayoutDirection.Ltr, density, CircleShape, isDark = true, rimAlpha = 1f, strokePx = 2f)
        assertNotSame(a, resized)

        val lightTheme = cache.obtain(Size(240f, 64f), LayoutDirection.Ltr, density, CircleShape, isDark = false, rimAlpha = 1f, strokePx = 2f)
        assertNotSame(resized, lightTheme)
    }

    @Test
    fun touchGlowCacheReusesBrushForSameTouchAndQuantizedPress() {
        val cache = GlassTouchGlowCache()
        val first = cache.obtain(Offset(50f, 25f), radius = 100f, press = 0.5f)
        val second = cache.obtain(Offset(50f, 25f), radius = 100f, press = 0.5f)
        assertSame(first, second)

        val moved = cache.obtain(Offset(80f, 25f), radius = 100f, press = 0.5f)
        assertNotSame(first, moved)
    }

    @Test
    fun sharedGlassBlurSpecUsesHalfScaleForStandardAndQuarterScaleForHeavyBlur() {
        val standard =
            computeSharedBlurLayerSpec(
                sourceWidth = 1080f,
                sourceHeight = 2400f,
                scale = SHARED_GLASS_BLUR_SCALE,
                targetBlurPx = SHARED_GLASS_STANDARD_BLUR_DP * 3f,
            )
        assertEquals(0.5f, standard.scale)
        assertEquals(540, standard.layerWidth)
        assertEquals(1200, standard.layerHeight)
        assertEquals(18f, standard.effectiveBlurPx)

        val residualPx =
            computeCascadedResidualBlurPx(
                baseBlurPx = SHARED_GLASS_STANDARD_BLUR_DP * 3f,
                targetBlurPx = SHARED_GLASS_HEAVY_BLUR_DP * 3f,
            )
        val expectedResidual = sqrt(72f * 72f - 36f * 36f)
        assertTrue(abs(expectedResidual - residualPx) < 1e-4f)

        val heavy =
            computeSharedBlurLayerSpec(
                sourceWidth = 1080f,
                sourceHeight = 2400f,
                scale = SHARED_GLASS_HEAVY_BLUR_SCALE,
                targetBlurPx = residualPx,
            )
        assertEquals(0.25f, heavy.scale)
        assertEquals(270, heavy.layerWidth)
        assertEquals(600, heavy.layerHeight)
        assertTrue(abs(expectedResidual * 0.25f - heavy.effectiveBlurPx) < 1e-4f)
    }

    @Test
    fun cascadedResidualBlurClampsToZeroWhenTargetNotGreaterThanBase() {
        assertEquals(0f, computeCascadedResidualBlurPx(baseBlurPx = 36f, targetBlurPx = 36f))
        assertEquals(0f, computeCascadedResidualBlurPx(baseBlurPx = 40f, targetBlurPx = 20f))
    }

    @Test
    fun rimDrawCacheReusesClipPathAcrossIdenticalFrames() {
        val cache = GlassRimDrawCache()
        val density = Density(3f)
        val first = cache.obtain(Size(180f, 96f), LayoutDirection.Ltr, density, CircleShape, isDark = true, rimAlpha = 1f, strokePx = 3f)
        val second = cache.obtain(Size(180f, 96f), LayoutDirection.Ltr, density, CircleShape, isDark = true, rimAlpha = 1f, strokePx = 3f)
        assertSame(first.clipPath, second.clipPath)
    }
}
