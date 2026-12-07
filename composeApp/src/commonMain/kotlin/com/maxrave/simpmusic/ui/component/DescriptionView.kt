package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.ui.theme.typo
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.less
import simpmusic.composeapp.generated.resources.more
import kotlin.math.roundToInt

internal fun shouldShowDescriptionExpandButton(
    lineCount: Int,
    limitLine: Int,
    fullHeightPx: Int,
    collapsedHeightPx: Int,
): Boolean = lineCount > limitLine && fullHeightPx > collapsedHeightPx

internal fun isLikedMusicPlaylistId(playlistId: String): Boolean = playlistId.removePrefix("VL") == "LM"

@Composable
fun DescriptionView(
    modifier: Modifier = Modifier,
    text: String,
    limitLine: Int = 3,
    /** Unspecified keeps the body colour typo() carries; comments pass their primary text colour. */
    color: Color = Color.Unspecified,
    /**
     * Kept for call-site compatibility. Expansion button visibility is computed synchronously
     * from [TextMeasurer] on every width/text layout pass so non-overflowing descriptions never
     * flash or show a stale "More" button.
     */
    @Suppress("UNUSED_PARAMETER")
    showMoreOnlyWhenOverflowing: Boolean = false,
    textAlign: TextAlign = TextAlign.Start,
    expandButtonAlignment: Alignment.Horizontal = Alignment.Start,
    expandButtonColor: Color = Color.LightGray,
    onTimeClicked: (time: String) -> Unit,
    onURLClicked: (url: String) -> Unit,
) {
    var expanded by rememberSaveable(text) {
        mutableStateOf(false)
    }
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    val builtAnnotatedString =
        remember(text) {
            val builder = AnnotatedString.Builder()
            var lastEnd = 0
            for (matchResult in DESCRIPTION_COMBINED_REGEX.findAll(text)) {
                if (matchResult.range.first > lastEnd) {
                    builder.append(text.substring(lastEnd, matchResult.range.first))
                }
                builder.withStyle(DESCRIPTION_LINK_STYLE) {
                    if (TIMESTAMP_REGEX.matches(matchResult.value)) {
                        pushStringAnnotation("CLICKABLE_USER_TIME", matchResult.value)
                        append(matchResult.value)
                        pop()
                    } else if (DESCRIPTION_URL_REGEX.matches(matchResult.value)) {
                        pushStringAnnotation("CLICKABLE_USER_URL", matchResult.value)
                        append(matchResult.value)
                        pop()
                    }
                }
                lastEnd = matchResult.range.last + 1
            }
            if (lastEnd < text.length) {
                builder.append(text.substring(lastEnd))
            }
            builder.toAnnotatedString()
        }

    val textMeasurer = rememberTextMeasurer()
    val textStyle =
        typo().bodyMedium.copy(textAlign = textAlign).let {
            if (color.isSpecified) it.copy(color = color) else it
        }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val maxWidthPx = constraints.maxWidth
        val (fullHeightPx, collapsedHeightPx, canExpand) =
            remember(builtAnnotatedString, maxWidthPx, textStyle, limitLine) {
                val layout =
                    textMeasurer.measure(
                        builtAnnotatedString,
                        textStyle,
                        constraints = Constraints(maxWidth = maxWidthPx),
                    )
                val collapsed =
                    if (layout.lineCount > limitLine) {
                        layout.getLineBottom(limitLine - 1).roundToInt()
                    } else {
                        layout.size.height
                    }
                val showButton =
                    shouldShowDescriptionExpandButton(
                        lineCount = layout.lineCount,
                        limitLine = limitLine,
                        fullHeightPx = layout.size.height,
                        collapsedHeightPx = collapsed,
                    )
                Triple(layout.size.height, collapsed, showButton)
            }
        LaunchedEffect(canExpand) {
            if (!canExpand && expanded) {
                expanded = false
            }
        }
        val heightPx by animateIntAsState(
            targetValue = if (expanded) fullHeightPx else collapsedHeightPx,
            animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        )
        Column(Modifier.fillMaxWidth()) {
            Text(
                text = builtAnnotatedString,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(with(LocalDensity.current) { heightPx.toDp() })
                        .clipToBounds()
                        .pointerInput(builtAnnotatedString, canExpand) {
                            detectTapGestures { offset ->
                                var handledLink = false
                                layoutResult?.let { result ->
                                    val position = result.getOffsetForPosition(offset)
                                    Logger.w("DescriptionView", "Position: $position")
                                    builtAnnotatedString
                                        .getStringAnnotations(
                                            start = position,
                                            end = position,
                                        ).firstOrNull { annotation ->
                                            Logger.w("DescriptionView", "Annotation: ${annotation.tag}")
                                            annotation.tag.startsWith("CLICKABLE_USER_")
                                        }?.let { annotation ->
                                            when (annotation.tag) {
                                                "CLICKABLE_USER_TIME" -> {
                                                    Logger.w("DescriptionView", "Time clicked: ${annotation.item}")
                                                    onTimeClicked(annotation.item)
                                                    handledLink = true
                                                }

                                                "CLICKABLE_USER_URL" -> {
                                                    Logger.w("DescriptionView", "URL clicked: ${annotation.item}")
                                                    onURLClicked(annotation.item)
                                                    handledLink = true
                                                }
                                            }
                                        }
                                }
                                if (!handledLink && canExpand) {
                                    expanded = !expanded
                                }
                            }
                        },
                onTextLayout = { layoutResult = it },
                style = textStyle,
            )
            AnimatedVisibility(visible = canExpand) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = expandButtonAlignment,
                ) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (expanded) stringResource(Res.string.less) else stringResource(Res.string.more),
                        color = expandButtonColor,
                        modifier =
                            Modifier.clickable {
                                expanded = !expanded
                            },
                        style = typo().labelSmall,
                    )
                }
            }
        }
    }
}

/**
 * A moment written into text, "m:ss" or "h:mm:ss". Descriptions and comments turn it into a seek link,
 * and the SoundCloud style places a comment at it, so both read a moment by the same rule.
 */
internal val TIMESTAMP_REGEX = Regex("""(\d+):(\d+)(?::(\d+))?""")

// Parentheses count only as a pair: descriptions wrap links in them — "From Wikipedia
// (https://…/Ariana_Grande)" — and `\S+` swallowed the closing one into the URL, while
// "…/Queen_(band)" must keep its own.
private val DESCRIPTION_URL_REGEX = Regex("""https?://(?:[^\s()]|\([^\s()]*\))+""")
private val DESCRIPTION_COMBINED_REGEX = Regex("${TIMESTAMP_REGEX.pattern}|${DESCRIPTION_URL_REGEX.pattern}")
private val DESCRIPTION_LINK_STYLE =
    SpanStyle(
        color = Color(0xFF00B0FF),
        fontWeight = FontWeight.Normal,
    )
