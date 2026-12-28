package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorFilter
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.maxrave.simpmusic.expect.ui.LocalRootBackdropOccluded
import com.maxrave.simpmusic.expect.ui.PlatformBackdrop
import com.maxrave.simpmusic.ui.theme.LocalIsDarkTheme
import com.maxrave.simpmusic.ui.theme.LocalLiquidGlassEnabled
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

internal const val GLASS_BLUR_DOWNSAMPLE_THRESHOLD_PX = 12f
internal const val GLASS_BLUR_DOWNSAMPLE_SCALE = 0.5f

/**
 * Exact 4×5 color matrix matching Kyant's `ColorFilterKt.colorControlsColorFilter`
 * (`brightness = 0.07f`, `contrast = 1.03f`, `saturation = 1.75f`). Precomputed once so
 * `effects { colorFilter(GlassColorFilter) }` allocates zero `FloatArray(20)` / `ColorFilter`
 * instances during scroll or press animations.
 */
internal fun buildGlassColorControlsMatrix(
    brightness: Float = 0.07f,
    contrast: Float = 1.03f,
    saturation: Float = 1.75f,
): FloatArray {
    val invSat = 1f - saturation
    val r = 0.213f * invSat
    val g = 0.715f * invSat
    val b = 0.072f * invSat
    val t = (0.5f - contrast * 0.5f + brightness) * 255f
    val cr = contrast * r
    val cg = contrast * g
    val cb = contrast * b
    val cs = contrast * saturation
    return floatArrayOf(
        cr + cs, cg, cb, 0f, t,
        cr, cg + cs, cb, 0f, t,
        cr, cg, cb + cs, 0f, t,
        0f, 0f, 0f, 1f, 0f,
    )
}

internal val GlassColorFilter: ColorFilter =
    ColorFilter.colorMatrix(ColorMatrix(buildGlassColorControlsMatrix()))

internal data class BlurDownsampleSpec(
    val isDownsampled: Boolean,
    val scale: Float,
    val layerWidth: Int,
    val layerHeight: Int,
    val effectiveBlurPx: Float,
)

internal fun computeBlurDownsampleSpec(
    widthPx: Float,
    heightPx: Float,
    blurPx: Float,
): BlurDownsampleSpec {
    val safeW = widthPx.coerceAtLeast(1f)
    val safeH = heightPx.coerceAtLeast(1f)
    if (blurPx >= GLASS_BLUR_DOWNSAMPLE_THRESHOLD_PX && safeW > 1f && safeH > 1f) {
        return BlurDownsampleSpec(
            isDownsampled = true,
            scale = GLASS_BLUR_DOWNSAMPLE_SCALE,
            layerWidth = ceil(safeW * GLASS_BLUR_DOWNSAMPLE_SCALE).toInt().coerceAtLeast(1),
            layerHeight = ceil(safeH * GLASS_BLUR_DOWNSAMPLE_SCALE).toInt().coerceAtLeast(1),
            effectiveBlurPx = blurPx * GLASS_BLUR_DOWNSAMPLE_SCALE,
        )
    }
    return BlurDownsampleSpec(
        isDownsampled = false,
        scale = 1f,
        layerWidth = ceil(safeW).toInt().coerceAtLeast(1),
        layerHeight = ceil(safeH).toInt().coerceAtLeast(1),
        effectiveBlurPx = blurPx,
    )
}

/**
 * Caches a [BlurEffect] instance for a remembered offscreen `blurLayer` so `RenderEffect` is only
 * rebuilt when the quantized blur radius actually changes.
 */
internal class GlassBlurEffectCache {
    private var lastRadiusPx: Float = -1f
    private var cachedEffect: BlurEffect? = null

    fun obtain(radiusPx: Float): BlurEffect? {
        if (radiusPx <= 0f) {
            lastRadiusPx = 0f
            cachedEffect = null
            return null
        }
        val existing = cachedEffect
        if (existing != null && abs(radiusPx - lastRadiusPx) < 0.01f) {
            return existing
        }
        val created = BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
        lastRadiusPx = radiusPx
        cachedEffect = created
        return created
    }
}

/**
 * Zero-allocation draw-phase cache for the 45° diagonal specular glass rim drawn in `onDrawFront`.
 * Rebuilds `Outline`, `Brush.linearGradient`, and `Stroke` only when dimensions, shape, theme, or
 * rim styling change.
 */
internal class GlassRimDrawCache {
    internal data class CachedRim(
        val outline: Outline,
        val brush: Brush,
        val stroke: Stroke,
    )

    private var lastSize: Size = Size.Unspecified
    private var lastLayoutDirection: LayoutDirection? = null
    private var lastShape: Shape? = null
    private var lastIsDark: Boolean = false
    private var lastRimAlpha: Float = -1f
    private var lastStrokePx: Float = -1f
    private var cached: CachedRim? = null

    fun obtain(
        size: Size,
        layoutDirection: LayoutDirection,
        density: androidx.compose.ui.unit.Density,
        shape: Shape,
        isDark: Boolean,
        rimAlpha: Float,
        strokePx: Float,
    ): CachedRim {
        val current = cached
        if (current != null &&
            size == lastSize &&
            layoutDirection == lastLayoutDirection &&
            shape == lastShape &&
            isDark == lastIsDark &&
            abs(rimAlpha - lastRimAlpha) < 0.001f &&
            abs(strokePx - lastStrokePx) < 0.01f
        ) {
            return current
        }
        val outline = shape.createOutline(size, layoutDirection, density)
        val topColor = Color.White.copy(alpha = 0.44f * rimAlpha)
        val midColor = (if (isDark) Color.White else Color.Black).copy(alpha = (if (isDark) 0.12f else 0.08f) * rimAlpha)
        val bottomColor = Color.White.copy(alpha = 0.32f * rimAlpha)
        val brush =
            Brush.linearGradient(
                colorStops =
                    arrayOf(
                        0.0f to topColor,
                        0.38f to midColor,
                        0.68f to midColor,
                        1.0f to bottomColor,
                    ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
        val stroke = Stroke(width = strokePx)
        val created = CachedRim(outline = outline, brush = brush, stroke = stroke)
        lastSize = size
        lastLayoutDirection = layoutDirection
        lastShape = shape
        lastIsDark = isDark
        lastRimAlpha = rimAlpha
        lastStrokePx = strokePx
        cached = created
        return created
    }
}

internal class GlassTouchGlowCache {
    private var lastCenter: Offset = Offset.Unspecified
    private var lastRadius: Float = -1f
    private var lastQuantizedAlpha: Int = -1
    private var cachedBrush: Brush? = null

    fun obtain(
        center: Offset,
        radius: Float,
        press: Float,
    ): Brush {
        val alpha = 0.18f * press
        val quantizedAlpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
        val existing = cachedBrush
        if (existing != null &&
            center == lastCenter &&
            abs(radius - lastRadius) < 0.5f &&
            quantizedAlpha == lastQuantizedAlpha
        ) {
            return existing
        }
        val created =
            Brush.radialGradient(
                colors =
                    listOf(
                        Color.White.copy(alpha = quantizedAlpha / 255f),
                        Color.Transparent,
                    ),
                center = center,
                radius = radius.coerceAtLeast(1f),
            )
        lastCenter = center
        lastRadius = radius
        lastQuantizedAlpha = quantizedAlpha
        cachedBrush = created
        return created
    }
}

/**
 * Applies the SimpMusic liquid-glass effect to any element.
 *
 * This is the single primitive behind the glass buttons that used to be hand-wired
 * inline on every screen. It encapsulates the per-surface
 * [androidx.compose.ui.graphics.layer.GraphicsLayer], the Kyant `drawBackdrop`
 * effect stack and the press/hold "liquid" interaction (a slight scale-up, deeper
 * refraction and a radial glow that follows the pointer, springing back on release).
 * The press gesture is observe-only, so wrapped click handlers keep working.
 *
 * The element MUST be a sibling of the backdrop source (the box carrying
 * [com.maxrave.simpmusic.expect.ui.layerBackdrop]); nesting it inside the source
 * creates a render-feedback loop that crashes the RuntimeShader.
 *
 * Runs on Android and desktop alike: Kyant's backdrop is a KMP artifact whose desktop
 * variant renders through skiko. The press interaction is driven by `pointerInput`, so
 * a mouse button triggers it exactly like a finger.
 *
 * @param interactive set false for a static glass surface.
 * @param refractAtRest set false for small dense controls (e.g. filter chips) to run the AGSL
 *   lens refraction shader only while pressed, keeping scrolling at high FPS.
 */
@Composable
fun Modifier.liquidGlass(
    backdrop: PlatformBackdrop,
    shape: Shape = CircleShape,
    interactive: Boolean = true,
    highlight: Highlight = Highlight.Default,
    refractAtRest: Boolean = true,
): Modifier {
    // With the setting off, every glass surface falls back to the flat translucent pill the detail
    // screens used before the migration (surfaceContainerHighest @ 80%) — shape and hit target
    // unchanged, only the draw. Gated HERE, at the shared primitive, because none of the ~15 call
    // sites across Album/Playlist/Artist/LocalPlaylist/Analytics ever read the setting themselves:
    // the flag used to reach only the nav bar and the MiniPlayer, which branch before composing
    // glass at all. Desktop never takes this path — AppTheme provides true there unconditionally.
    if (!LocalLiquidGlassEnabled.current) {
        return this
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f))
    }
    val isDark = LocalIsDarkTheme.current
    val interaction = if (interactive) rememberGlassInteraction() else null
    return this.drawInteractiveGlass(
        isDark = isDark,
        backdrop = backdrop,
        layer = null,
        luminance = { 0.5f },
        shape = shape,
        interaction = interaction,
        highlight = highlight,
        refractAtRest = refractAtRest,
    )
}

/**
 * Overload of [liquidGlass] for surfaces that sample their own background luminance
 * (e.g. the MiniPlayer and the bottom bar capsule): the caller owns the [layer] (or passes
 * null when sharing luminance with a sibling surface) and drives [luminance], so the glass keeps
 * adapting to the content behind it — unlike the [liquidGlass] above, which uses a fixed
 * mid-luminance.
 *
 * [blurScale], [minScrim] and [maxScrim] forward to [drawInteractiveGlass]; their
 * defaults reproduce the shared look, so only a caller that wants a denser pane
 * (the Desktop capsule) has to name them.
 */
@Composable
fun Modifier.liquidGlass(
    backdrop: PlatformBackdrop,
    layer: GraphicsLayer?,
    luminance: State<Float>,
    shape: Shape = CircleShape,
    interactive: Boolean = true,
    blurScale: Float = 1f,
    minScrim: Float = 0.12f,
    maxScrim: Float = 0.5f,
    shouldCaptureLayer: () -> Boolean = { true },
    interaction: GlassInteraction? = null,
    attachPointerInput: Boolean = true,
    active: () -> Boolean = { true },
): Modifier {
    if (!LocalLiquidGlassEnabled.current) {
        return this
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f))
    }
    val isDark = LocalIsDarkTheme.current
    val effectiveInteraction =
        when {
            !interactive -> null
            interaction != null -> interaction
            else -> rememberGlassInteraction()
        }
    return this.drawInteractiveGlass(
        isDark = isDark,
        backdrop = backdrop,
        layer = layer,
        luminance = { luminance.value },
        shape = shape,
        interaction = effectiveInteraction,
        // MiniPlayer (the only caller of this layer + luminance overload) is a wide surface, so the
        // shared 1.12 press scale bulges too hard; use a gentler scale here.
        pressedScale = 1.04f,
        blurScale = blurScale,
        minScrim = minScrim,
        maxScrim = maxScrim,
        shouldCaptureLayer = shouldCaptureLayer,
        attachPointerInput = attachPointerInput,
        active = active,
    )
}

/**
 * A liquid-glass surface wrapping arbitrary [content] (e.g. a pill of icon
 * buttons). Thin convenience over [liquidGlass].
 */
@Composable
fun LiquidGlassContainer(
    backdrop: PlatformBackdrop,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    interactive: Boolean = true,
    highlight: Highlight = Highlight.Default,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.liquidGlass(backdrop, shape, interactive, highlight),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/**
 * Convenience wrapper around [LiquidGlassContainer] for the common single-icon
 * case (e.g. the circular back button shared by the detail screens).
 */
@Composable
fun LiquidGlassIconButton(
    backdrop: PlatformBackdrop,
    imageVector: ImageVector,
    modifier: Modifier = Modifier.size(48.dp),
    shape: Shape = CircleShape,
    tint: Color = Color.White,
    interactive: Boolean = true,
    highlight: Highlight = Highlight.Default,
    onClick: () -> Unit,
) {
    LiquidGlassContainer(
        backdrop = backdrop,
        modifier = modifier,
        shape = shape,
        interactive = interactive,
        highlight = highlight,
    ) {
        RippleIconButton(
            imageVector = imageVector,
            tint = tint,
            onClick = onClick,
        )
    }
}

/**
 * Press/hold state holder for a single liquid-glass surface.
 *
 * Project-local, dependency-light reimplementation of Kyant's catalog
 * `InteractiveHighlight`: instead of the library-internal AGSL highlight shader
 * (whose public helpers are not exposed in backdrop 2.0.0) we drive a plain
 * [Brush.radialGradient] from [touchPosition] and a spring-animated
 * [pressProgress]. The drag detection is observe-only so wrapped buttons keep
 * receiving their own clicks.
 */
class GlassInteraction(
    private val animationScope: CoroutineScope,
) {
    private val pressSpec = spring(dampingRatio = 0.5f, stiffness = 300f, visibilityThreshold = 0.001f)
    private val pressAnimation = Animatable(0f, 0.001f)

    /** 0f at rest, animating to 1f while pressed. Read in draw/effect/layer blocks. */
    val pressProgress: Float get() = pressAnimation.value

    /** Local-space touch point used as the centre of the press glow. */
    var touchPosition by mutableStateOf(Offset.Zero)
        private set

    suspend fun detectPress(pointer: PointerInputScope) =
        with(pointer) {
            inspectDragGestures(
                onDragStart = { down ->
                    touchPosition = down.position
                    animationScope.launch { pressAnimation.animateTo(1f, pressSpec) }
                },
                onDragEnd = { animationScope.launch { pressAnimation.animateTo(0f, pressSpec) } },
                onDragCancel = { animationScope.launch { pressAnimation.animateTo(0f, pressSpec) } },
            ) { change, _ ->
                touchPosition = change.position
            }
        }
}

@Composable
fun rememberGlassInteraction(): GlassInteraction {
    val scope = rememberCoroutineScope()
    return remember(scope) { GlassInteraction(scope) }
}

/**
 * Draws the liquid-glass effect plus an optional press response driven by
 * [interaction]: the surface scales up a touch, the refraction/blur deepen and a
 * radial glow follows the pointer. Pass `interaction = null` for a static surface.
 *
 * GPU optimization notes (zero visual design changes):
 * - Blur runs at `0.5x` resolution inside a remembered [blurLayer] when `blurPx >= 12f` (4× lower
 *   GPU fill-rate), then upsamples bilinearly into `1:1` where [GlassColorFilter], AGSL [lens]
 *   refraction, specular rim, rounded corners, and child icons/labels stay at native `1:1`.
 * - [layer] luminance sampling reuses the pre-colorFilter [blurLayer] without replaying
 *   `drawBackdrop()` twice or shifting luminance by the `+7%` brightness / `1.03x` contrast matrix.
 * - `clipRect` on [onDrawBackdrop] enables HWUI `quickReject` for out-of-band backdrop display-list items.
 * - When [LocalRootBackdropOccluded] is true or [active] returns false, backdrop replay and blur
 *   recording pause immediately with zero layer churn.
 * - [GlassColorFilter], [GlassRimDrawCache], and [GlassTouchGlowCache] eliminate per-frame
 *   `FloatArray(20)`, `Outline`, `Brush`, and `Stroke` allocations.
 */
@Composable
fun Modifier.drawInteractiveGlass(
    isDark: Boolean,
    backdrop: PlatformBackdrop,
    layer: GraphicsLayer?,
    luminance: () -> Float,
    shape: Shape,
    interaction: GlassInteraction?,
    pressedScale: Float = 1.12f,
    highlight: Highlight = Highlight.Default,
    blurScale: Float = 1f,
    minScrim: Float = 0.12f,
    maxScrim: Float = 0.5f,
    shouldCaptureLayer: () -> Boolean = { true },
    refractAtRest: Boolean = true,
    attachPointerInput: Boolean = true,
    active: () -> Boolean = { true },
): Modifier {
    val blurLayer = rememberGraphicsLayer()
    val blurEffectCache = remember { GlassBlurEffectCache() }
    val rimCache = remember { GlassRimDrawCache() }
    val glowCache = remember { GlassTouchGlowCache() }
    val isOccluded = LocalRootBackdropOccluded.current
    return this
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            highlight = { null },
            shadow = { null },
            effects = {
                val press = interaction?.pressProgress ?: 0f
                val blurDp =
                    quantizedGlassBlurDp(
                        luminance = luminance(),
                        blurScale = blurScale,
                        extraDp = 2f * press,
                        maxDp = 24f,
                        stepDp = 1f,
                    )
                val blurPx = blurDp.dp.toPx()
                val spec = computeBlurDownsampleSpec(size.width, size.height, blurPx)
                if (!spec.isDownsampled) {
                    // Blur FIRST while renderEffect == null so BlurKt keeps padding = 0f.
                    blur(blurPx)
                }
                // Precomputed fused ColorMatrix pass (zero FloatArray(20) allocation).
                colorFilter(GlassColorFilter)
                // refractionHeight stays below the stadium inradius (minDimension / 2) so the
                // top and bottom refraction never meet at the medial axis. Small dense controls
                // (refractAtRest = false) run the AGSL lens shader only when pressed.
                if (refractAtRest || press > 0.001f) {
                    lens(size.minDimension / 4f + 2f.dp.toPx() * press, size.minDimension / 2f, false)
                }
            },
            onDrawBackdrop = { drawBackdrop ->
                if (isOccluded || !active()) return@drawBackdrop
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@drawBackdrop
                val press = interaction?.pressProgress ?: 0f
                val blurDp =
                    quantizedGlassBlurDp(
                        luminance = luminance(),
                        blurScale = blurScale,
                        extraDp = 2f * press,
                        maxDp = 24f,
                        stepDp = 1f,
                    )
                val blurPx = blurDp.dp.toPx()
                val spec = computeBlurDownsampleSpec(w, h, blurPx)
                if (spec.isDownsampled) {
                    blurLayer.renderEffect = blurEffectCache.obtain(spec.effectiveBlurPx)
                    val sx = spec.layerWidth.toFloat() / w
                    val sy = spec.layerHeight.toFloat() / h
                    blurLayer.record(IntSize(spec.layerWidth, spec.layerHeight)) {
                        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
                            clipRect(0f, 0f, w, h) {
                                drawBackdrop()
                            }
                        }
                    }
                    scale(scaleX = w / spec.layerWidth.toFloat(), scaleY = h / spec.layerHeight.toFloat(), pivot = Offset.Zero) {
                        drawLayer(blurLayer)
                    }
                    if (layer != null && shouldCaptureLayer()) {
                        // Reuse the pre-colorFilter blurLayer so luminance sampling avoids a 2nd
                        // drawBackdrop() replay and is unaffected by the +7% brightness / 1.03x contrast filter.
                        layer.record(IntSize(spec.layerWidth, spec.layerHeight)) {
                            drawLayer(blurLayer)
                        }
                    }
                } else {
                    clipRect(0f, 0f, w, h) {
                        drawBackdrop()
                    }
                    if (layer != null && shouldCaptureLayer()) {
                        layer.record {
                            clipRect(0f, 0f, w, h) {
                                drawBackdrop()
                            }
                        }
                    }
                }
            },
            onDrawSurface = {
                if (isOccluded || !active()) return@drawBackdrop
                // Stay "đục đen": darken more as the background brightens so the glass never washes
                // out to white (shared by the bottom bar capsule, search FAB and detail-screen pills).
                val darken = lerp(minScrim, maxScrim, ((luminance() - 0.3f) / 0.5f).coerceIn(0f, 1f))
                drawRect((if (isDark) Color.Black else Color.White).copy(alpha = darken))
                val press = interaction?.pressProgress ?: 0f
                if (press > 0f) {
                    val center = interaction?.touchPosition ?: Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension * 1.2f
                    drawRect(
                        brush = glowCache.obtain(center = center, radius = radius, press = press),
                        blendMode = BlendMode.Plus,
                    )
                }
            },
            onDrawFront = {
                if (isOccluded || !active()) return@drawBackdrop
                val rimAlpha = highlight.alpha
                if (rimAlpha > 0.001f && highlight.width > 0.dp && size.width > 0f && size.height > 0f) {
                    val strokePx = highlight.width.toPx().coerceAtLeast(1f)
                    val rim =
                        rimCache.obtain(
                            size = size,
                            layoutDirection = layoutDirection,
                            density = this,
                            shape = shape,
                            isDark = isDark,
                            rimAlpha = rimAlpha,
                            strokePx = strokePx,
                        )
                    drawOutline(
                        outline = rim.outline,
                        brush = rim.brush,
                        style = rim.stroke,
                    )
                }
            },
            layerBlock =
                if (interaction != null) {
                    {
                        val scale = lerp(1f, pressedScale, interaction.pressProgress)
                        scaleX = scale
                        scaleY = scale
                    }
                } else {
                    null
                },
        ).then(
            if (interaction != null && attachPointerInput) {
                Modifier.pointerInput(interaction) { interaction.detectPress(this) }
            } else {
                Modifier
            },
        )
}

/**
 * Observe-only drag/press recogniser ported from Kyant's catalog
 * `DragGestureInspector`. It never consumes events, so a glass surface can react
 * to a press while the buttons it wraps still handle their own taps.
 */
internal suspend fun PointerInputScope.inspectDragGestures(
    onDragStart: (down: PointerInputChange) -> Unit = {},
    onDragEnd: (change: PointerInputChange) -> Unit = {},
    onDragCancel: () -> Unit = {},
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit,
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)

        val down = awaitFirstDown(requireUnconsumed = false)

        onDragStart(down)
        onDrag(down, Offset.Zero)
        val upEvent =
            drag(
                pointerId = down.id,
                onDrag = { onDrag(it, it.positionChange()) },
            )
        if (upEvent == null) {
            onDragCancel()
        } else {
            onDragEnd(upEvent)
        }
    }
}

private suspend inline fun AwaitPointerEventScope.drag(
    pointerId: PointerId,
    onDrag: (PointerInputChange) -> Unit,
): PointerInputChange? {
    val isPointerUp = currentEvent.changes.fastFirstOrNull { it.id == pointerId }?.pressed != true
    if (isPointerUp) {
        return null
    }
    var pointer = pointerId
    while (true) {
        val change = awaitDragOrUp(pointer) ?: return null
        if (change.isConsumed) {
            return null
        }
        if (change.changedToUpIgnoreConsumed()) {
            return change
        }
        onDrag(change)
        pointer = change.id
    }
}

private suspend inline fun AwaitPointerEventScope.awaitDragOrUp(pointerId: PointerId): PointerInputChange? {
    var pointer = pointerId
    while (true) {
        val event = awaitPointerEvent()
        val dragEvent = event.changes.fastFirstOrNull { it.id == pointer } ?: return null
        if (dragEvent.changedToUpIgnoreConsumed()) {
            val otherDown = event.changes.fastFirstOrNull { it.pressed }
            if (otherDown == null) {
                return dragEvent
            } else {
                pointer = otherDown.id
            }
        } else {
            val hasDragged = dragEvent.previousPosition != dragEvent.position
            if (hasDragged) {
                return dragEvent
            }
        }
    }
}
