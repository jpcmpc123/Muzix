package com.maxrave.simpmusic.expect.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.DefaultCameraDistance
import androidx.compose.ui.graphics.DefaultShadowColor
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawTransform
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.maxrave.simpmusic.ui.component.GlassColorFilter
import com.maxrave.simpmusic.ui.theme.LocalLiquidGlassEnabled
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sqrt

internal const val SHARED_GLASS_BLUR_SCALE = 0.5f
internal const val SHARED_GLASS_STANDARD_BLUR_DP = 12f
internal const val SHARED_GLASS_HEAVY_BLUR_SCALE = 0.25f
internal const val SHARED_GLASS_HEAVY_BLUR_DP = 24f

internal data class SharedBlurLayerSpec(
    val sourceWidth: Float,
    val sourceHeight: Float,
    val scale: Float,
    val layerWidth: Int,
    val layerHeight: Int,
    val effectiveBlurPx: Float,
)

internal fun computeSharedBlurLayerSpec(
    sourceWidth: Float,
    sourceHeight: Float,
    scale: Float,
    targetBlurPx: Float,
): SharedBlurLayerSpec {
    val safeW = sourceWidth.coerceAtLeast(1f)
    val safeH = sourceHeight.coerceAtLeast(1f)
    val clampedScale = scale.coerceIn(0.1f, 1f)
    val layerW = ceil(safeW * clampedScale).toInt().coerceAtLeast(1)
    val layerH = ceil(safeH * clampedScale).toInt().coerceAtLeast(1)
    return SharedBlurLayerSpec(
        sourceWidth = safeW,
        sourceHeight = safeH,
        scale = clampedScale,
        layerWidth = layerW,
        layerHeight = layerH,
        effectiveBlurPx = (targetBlurPx * clampedScale).coerceAtLeast(0f),
    )
}

/**
 * Computes the residual Gaussian blur radius needed on top of [baseBlurPx] to achieve
 * [targetBlurPx] via cascaded blur ($\sigma_{extra} = \sqrt{\sigma_{target}^2 - \sigma_{base}^2}$).
 */
internal fun computeCascadedResidualBlurPx(
    baseBlurPx: Float,
    targetBlurPx: Float,
): Float {
    val diffSq = targetBlurPx * targetBlurPx - baseBlurPx * baseBlurPx
    return if (diffSq > 0f) sqrt(diffSq) else 0f
}

/**
 * Shared single-pass backdrop replacing Kyant's `LayerBackdrop` to eliminate per-widget full-screen
 * display-list replays and nested double-FBO flushes on mobile GPUs:
 *
 * 1. **1× CPU traversal:** [Modifier.layerBackdrop] records `drawContent()` once into
 *    [contentLayer] (`CompositingStrategy.Auto` — zero extra full-screen FBO, 100% compatible with
 *    `SurfaceView` / `MediaPlayerView`) and displays `drawLayer(contentLayer)` directly to screen.
 * 2. **1× shared `0.5x` GPU blur:** immediately rasterizes [contentLayer] with [backgroundColor]
 *    into a single `0.5x` [CompositingStrategy.Offscreen] [blurredLayer] with `BlurEffect`.
 *    Every glass consumer (`MiniPlayer`, `LiquidGlassTabBar`, `Search` FAB, top bars, chips)
 *    samples this already-blurred GPU texture instead of replaying the screen display list.
 * 3. **Lazy version-stamped derived layers:**
 *    - [tintedBlurredLayer] (`0.5x`, `Offscreen`): bakes [GlassColorFilter] once per frame only
 *      when Zero-FBO chips are drawn, so all `ChipGroup` chips draw as pure Zero-FBO textured quads.
 *    - [heavyBlurredLayer] (`0.25x`, `Offscreen`): cascades from [blurredLayer] only when a
 *      `24.dp` `tintedBackdropBarBlur` is drawn, preserving exact `24.dp` bar blur without
 *      replaying [contentLayer].
 * 4. **Explicit VRAM cleanup:** all created [GraphicsLayer]s are released via [release] when the
 *    owning composable leaves composition.
 */
class SharedGlassBackdrop(
    private val graphicsContext: GraphicsContext,
    val backgroundColor: Color,
) : Backdrop {
    internal val contentLayer: GraphicsLayer =
        graphicsContext.createGraphicsLayer().apply {
            compositingStrategy = CompositingStrategy.Auto
        }

    internal val blurredLayer: GraphicsLayer =
        graphicsContext.createGraphicsLayer().apply {
            compositingStrategy = CompositingStrategy.Offscreen
        }

    private var tintedBlurredLayer: GraphicsLayer? = null
    private var heavyBlurredLayer: GraphicsLayer? = null

    private var lastStandardBlurPx: Float = -1f
    private var lastHeavyBlurPx: Float = -1f

    private var sourceWidth: Float = 0f
    private var sourceHeight: Float = 0f
    private var blurredWidth: Int = 0
    private var blurredHeight: Int = 0
    private var heavyWidth: Int = 0
    private var heavyHeight: Int = 0

    private var frameVersion: Long = 0L
    private var tintedVersion: Long = -1L
    private var heavyVersion: Long = -1L

    private var released: Boolean = false

    internal var layerCoordinates: LayoutCoordinates? = null

    private val inverseLayerScope = InverseGlassLayerScope()
    private val glassColorFilterPaint =
        Paint().apply {
            colorFilter = GlassColorFilter
        }

    override val isCoordinatesDependent: Boolean = true

    internal val hasValidFrame: Boolean
        get() = !released && frameVersion > 0L && sourceWidth > 0f && sourceHeight > 0f && blurredWidth > 0 && blurredHeight > 0

    internal fun recordFrame(
        scope: DrawScope,
        drawContentBlock: DrawScope.() -> Unit,
    ) {
        if (released) return
        val w = scope.size.width
        val h = scope.size.height
        if (w <= 0f || h <= 0f) return

        val contentIntSize = IntSize(ceil(w).toInt().coerceAtLeast(1), ceil(h).toInt().coerceAtLeast(1))
        contentLayer.record(
            density = scope,
            layoutDirection = scope.layoutDirection,
            size = contentIntSize,
        ) {
            drawContentBlock()
        }

        // Display the recorded content directly (CompositingStrategy.Auto => zero offscreen FBO,
        // preserving SurfaceView/MediaPlayerView hole-punch transparency).
        scope.drawLayer(contentLayer)

        val standardBlurPx = with(scope) { SHARED_GLASS_STANDARD_BLUR_DP.dp.toPx() }
        val spec = computeSharedBlurLayerSpec(w, h, SHARED_GLASS_BLUR_SCALE, standardBlurPx)
        if (abs(spec.effectiveBlurPx - lastStandardBlurPx) >= 0.01f) {
            blurredLayer.renderEffect =
                if (spec.effectiveBlurPx > 0f) {
                    BlurEffect(spec.effectiveBlurPx, spec.effectiveBlurPx, TileMode.Clamp)
                } else {
                    null
                }
            lastStandardBlurPx = spec.effectiveBlurPx
        }

        val sx = spec.layerWidth.toFloat() / w
        val sy = spec.layerHeight.toFloat() / h
        blurredLayer.record(
            density = scope,
            layoutDirection = scope.layoutDirection,
            size = IntSize(spec.layerWidth, spec.layerHeight),
        ) {
            drawRect(backgroundColor)
            scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
                drawLayer(contentLayer)
            }
        }

        sourceWidth = w
        sourceHeight = h
        blurredWidth = spec.layerWidth
        blurredHeight = spec.layerHeight
        frameVersion++
    }

    /**
     * Draws the shared pre-blurred `0.5x` texture (pre-[GlassColorFilter]) for Kyant's
     * `drawBackdrop` consumers (`MiniPlayer`, `LiquidGlassTabBar`, `Search` FAB, `CreateActions`)
     * and luminance sampling.
     */
    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        if (!hasValidFrame) return
        val offset = resolveOffset(coordinates) ?: return
        drawAlignedLayer(
            layer = blurredLayer,
            layerWidth = blurredWidth,
            layerHeight = blurredHeight,
            offset = offset,
            density = density,
            layerBlock = layerBlock,
        )
    }

    /**
     * Zero-FBO direct draw of the shared blurred texture for frosted top bars
     * (`ultraThinBackdropBarBlur` at `12.dp` and `tintedBackdropBarBlur` at `24.dp`),
     * without [GlassColorFilter].
     */
    internal fun DrawScope.drawBlurredSlice(
        coordinates: LayoutCoordinates?,
        heavyBlur: Boolean,
    ) {
        if (!hasValidFrame) return
        val offset = resolveOffset(coordinates) ?: return
        if (heavyBlur) {
            val layer = obtainHeavyBlurredLayer(this) ?: return
            drawAlignedLayer(
                layer = layer,
                layerWidth = heavyWidth,
                layerHeight = heavyHeight,
                offset = offset,
                density = this,
                layerBlock = null,
            )
        } else {
            drawAlignedLayer(
                layer = blurredLayer,
                layerWidth = blurredWidth,
                layerHeight = blurredHeight,
                offset = offset,
                density = this,
                layerBlock = null,
            )
        }
    }

    /**
     * Zero-FBO direct draw of the shared blurred texture with [GlassColorFilter] already baked in
     * once per frame, used by `ChipGroup` chips and other `refractAtRest = false` surfaces.
     */
    internal fun DrawScope.drawTintedBlurredSlice(
        coordinates: LayoutCoordinates?,
        pressedScale: Float = 1f,
    ) {
        if (!hasValidFrame) return
        val offset = resolveOffset(coordinates) ?: return
        val layer = obtainTintedBlurredLayer(this) ?: return
        withTransform({
            if (abs(pressedScale - 1f) > 0.0005f) {
                val invScale = 1f / pressedScale
                scale(
                    scaleX = invScale,
                    scaleY = invScale,
                    pivot = Offset(size.width / 2f, size.height / 2f),
                )
            }
            translate(-offset.x, -offset.y)
            scale(
                scaleX = sourceWidth / blurredWidth.toFloat(),
                scaleY = sourceHeight / blurredHeight.toFloat(),
                pivot = Offset.Zero,
            )
        }) {
            drawLayer(layer)
        }
    }

    private fun obtainTintedBlurredLayer(scope: DrawScope): GraphicsLayer? {
        if (released || !hasValidFrame) return null
        val layer =
            tintedBlurredLayer ?: graphicsContext.createGraphicsLayer().apply {
                compositingStrategy = CompositingStrategy.Offscreen
            }.also { tintedBlurredLayer = it }
        if (tintedVersion != frameVersion) {
            val bw = blurredWidth
            val bh = blurredHeight
            layer.record(
                density = scope,
                layoutDirection = scope.layoutDirection,
                size = IntSize(bw, bh),
            ) {
                drawIntoCanvas { canvas ->
                    canvas.saveLayer(Rect(0f, 0f, bw.toFloat(), bh.toFloat()), glassColorFilterPaint)
                    drawLayer(blurredLayer)
                    canvas.restore()
                }
            }
            tintedVersion = frameVersion
        }
        return layer
    }

    private fun obtainHeavyBlurredLayer(scope: DrawScope): GraphicsLayer? {
        if (released || !hasValidFrame) return null
        val layer =
            heavyBlurredLayer ?: graphicsContext.createGraphicsLayer().apply {
                compositingStrategy = CompositingStrategy.Offscreen
            }.also { heavyBlurredLayer = it }
        if (heavyVersion != frameVersion) {
            val baseBlurPx = with(scope) { SHARED_GLASS_STANDARD_BLUR_DP.dp.toPx() }
            val targetBlurPx = with(scope) { SHARED_GLASS_HEAVY_BLUR_DP.dp.toPx() }
            val residualBlurPx = computeCascadedResidualBlurPx(baseBlurPx, targetBlurPx)
            val spec =
                computeSharedBlurLayerSpec(
                    sourceWidth = sourceWidth,
                    sourceHeight = sourceHeight,
                    scale = SHARED_GLASS_HEAVY_BLUR_SCALE,
                    targetBlurPx = residualBlurPx,
                )
            if (abs(spec.effectiveBlurPx - lastHeavyBlurPx) >= 0.01f) {
                layer.renderEffect =
                    if (spec.effectiveBlurPx > 0f) {
                        BlurEffect(spec.effectiveBlurPx, spec.effectiveBlurPx, TileMode.Clamp)
                    } else {
                        null
                    }
                lastHeavyBlurPx = spec.effectiveBlurPx
            }
            val hsx = spec.layerWidth.toFloat() / blurredWidth.toFloat()
            val hsy = spec.layerHeight.toFloat() / blurredHeight.toFloat()
            layer.record(
                density = scope,
                layoutDirection = scope.layoutDirection,
                size = IntSize(spec.layerWidth, spec.layerHeight),
            ) {
                scale(scaleX = hsx, scaleY = hsy, pivot = Offset.Zero) {
                    drawLayer(blurredLayer)
                }
            }
            heavyWidth = spec.layerWidth
            heavyHeight = spec.layerHeight
            heavyVersion = frameVersion
        }
        return layer
    }

    private fun resolveOffset(coordinates: LayoutCoordinates?): Offset? {
        val target = coordinates ?: return null
        val source = layerCoordinates ?: return null
        if (!target.isAttached || !source.isAttached) return null
        return try {
            source.localPositionOf(target, Offset.Zero)
        } catch (_: Exception) {
            target.positionInWindow() - source.positionInWindow()
        }
    }

    private fun DrawScope.drawAlignedLayer(
        layer: GraphicsLayer,
        layerWidth: Int,
        layerHeight: Int,
        offset: Offset,
        density: Density,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        if (layerWidth <= 0 || layerHeight <= 0) return
        withTransform({
            if (layerBlock != null) {
                applyInverseLayerBlock(density, layerBlock)
            }
            translate(-offset.x, -offset.y)
            scale(
                scaleX = sourceWidth / layerWidth.toFloat(),
                scaleY = sourceHeight / layerHeight.toFloat(),
                pivot = Offset.Zero,
            )
        }) {
            drawLayer(layer)
        }
    }

    private fun DrawTransform.applyInverseLayerBlock(
        density: Density,
        layerBlock: GraphicsLayerScope.() -> Unit,
    ) {
        inverseLayerScope.reset(size = size, density = density)
        layerBlock(inverseLayerScope)

        val tx = inverseLayerScope.translationX
        val ty = inverseLayerScope.translationY
        if (tx != 0f || ty != 0f) {
            translate(-tx, -ty)
        }
        val pivot =
            Offset(
                inverseLayerScope.transformOrigin.pivotFractionX * size.width,
                inverseLayerScope.transformOrigin.pivotFractionY * size.height,
            )
        val rotZ = inverseLayerScope.rotationZ
        if (rotZ != 0f) {
            rotate(-rotZ, pivot)
        }
        val sx = inverseLayerScope.scaleX
        val sy = inverseLayerScope.scaleY
        if (sx != 0f && sy != 0f && (sx != 1f || sy != 1f)) {
            scale(1f / sx, 1f / sy, pivot)
        }
    }

    internal fun release() {
        if (released) return
        released = true
        layerCoordinates = null
        graphicsContext.releaseGraphicsLayer(contentLayer)
        graphicsContext.releaseGraphicsLayer(blurredLayer)
        tintedBlurredLayer?.let { graphicsContext.releaseGraphicsLayer(it) }
        tintedBlurredLayer = null
        heavyBlurredLayer?.let { graphicsContext.releaseGraphicsLayer(it) }
        heavyBlurredLayer = null
    }
}

private class InverseGlassLayerScope : GraphicsLayerScope {
    override var size: Size = Size.Unspecified
    override var density: Float = 1f
    override var fontScale: Float = 1f
    override var scaleX: Float = 1f
    override var scaleY: Float = 1f
    override var alpha: Float = 1f
    override var translationX: Float = 0f
    override var translationY: Float = 0f
    override var shadowElevation: Float = 0f
    override var ambientShadowColor: Color = DefaultShadowColor
    override var spotShadowColor: Color = DefaultShadowColor
    override var rotationX: Float = 0f
    override var rotationY: Float = 0f
    override var rotationZ: Float = 0f
    override var cameraDistance: Float = DefaultCameraDistance
    override var transformOrigin: TransformOrigin = TransformOrigin.Center
    override var shape: Shape = RectangleShape
    override var clip: Boolean = false
    override var renderEffect: RenderEffect? = null
    override var compositingStrategy: androidx.compose.ui.graphics.CompositingStrategy =
        androidx.compose.ui.graphics.CompositingStrategy.Auto
    override var blendMode: BlendMode = BlendMode.SrcOver
    override var colorFilter: ColorFilter? = null

    fun reset(
        size: Size,
        density: Density,
    ) {
        this.size = size
        this.density = density.density
        this.fontScale = density.fontScale
        scaleX = 1f
        scaleY = 1f
        alpha = 1f
        translationX = 0f
        translationY = 0f
        shadowElevation = 0f
        ambientShadowColor = DefaultShadowColor
        spotShadowColor = DefaultShadowColor
        rotationX = 0f
        rotationY = 0f
        rotationZ = 0f
        cameraDistance = DefaultCameraDistance
        transformOrigin = TransformOrigin.Center
        shape = RectangleShape
        clip = false
        renderEffect = null
        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Auto
        blendMode = BlendMode.SrcOver
        colorFilter = null
    }
}

/**
 * The backdrop a glass surface samples from.
 */
typealias PlatformBackdrop = SharedGlassBackdrop

/**
 * Root phone backdrop owned by `App.kt` and sampled by the floating bottom bar and MiniPlayer.
 * Screens with their own floating top bar / chips (Home, Library, Search) record their scrolling
 * content directly into this backdrop so the entire screen is captured ONCE per frame instead of
 * nesting two full-screen backdrop recordings.
 */
val LocalRootBackdrop = compositionLocalOf<PlatformBackdrop?> { null }

/**
 * True when an opaque full-screen overlay (such as the fully settled [NowPlayingScreen] sheet
 * or a fullscreen video/reel destination) completely covers the underlying app shell.
 * While true, root backdrop recordings, glass shaders, and luminance readbacks pause automatically.
 */
val LocalRootBackdropOccluded = compositionLocalOf { false }

/**
 * Marks a composable as the source layer that sibling glass surfaces refract.
 * Automatically no-ops when [enabled] is false (defaulting to [LocalLiquidGlassEnabled] and
 * `!LocalRootBackdropOccluded`) so screens never pay the offscreen recording cost while Liquid
 * Glass is disabled or completely covered by an opaque full-screen overlay.
 */
@Composable
fun Modifier.layerBackdrop(
    backdrop: PlatformBackdrop,
    enabled: Boolean = LocalLiquidGlassEnabled.current && !LocalRootBackdropOccluded.current,
): Modifier {
    if (!enabled) return this
    return this
        .onGloballyPositioned { coordinates ->
            backdrop.layerCoordinates = coordinates
        }.drawWithContent {
            backdrop.recordFrame(this) {
                this@drawWithContent.drawContent()
            }
        }
}

/**
 * Wraps a destination route that does not manage its own scrolling backdrop so the root
 * bottom bar and MiniPlayer can still refract its content without wrapping sibling routes
 * (Home, Library, Search) in an outer nested [layerBackdrop].
 */
@Composable
fun RootBackdropSurface(content: @Composable () -> Unit) {
    val rootBackdrop = LocalRootBackdrop.current
    if (rootBackdrop != null) {
        Box(Modifier.fillMaxSize().layerBackdrop(rootBackdrop)) {
            content()
        }
    } else {
        content()
    }
}

@Composable
fun rememberBackdrop(color: Color): PlatformBackdrop {
    val graphicsContext = LocalGraphicsContext.current
    val backdrop =
        remember(graphicsContext, color) {
            SharedGlassBackdrop(
                graphicsContext = graphicsContext,
                backgroundColor = color,
            )
        }
    DisposableEffect(backdrop) {
        onDispose {
            backdrop.release()
        }
    }
    return backdrop
}
