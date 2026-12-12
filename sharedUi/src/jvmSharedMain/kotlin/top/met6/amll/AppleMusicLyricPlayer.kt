package top.met6.amll

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.roundToInt

@Immutable
data class AppleMusicLyricPlayerStyle(
    val color: Color = Color.White,
    val fontSize: TextUnit = 32.sp,
    val lineWidthFraction: Float = 0.8f,
    val horizontalPadding: Dp = 16.dp,
    val lineSpacing: Dp = 6.dp,
    /** Vertical focus point of the playing line within the lyric viewport. */
    val alignPosition: Float = 0.2f,
    val activeMaskAlpha: Float = 1f,
    val inactiveMaskAlpha: Float = 0.2f,
    val activeDarkMaskAlpha: Float = 0.4f,
    val backgroundLineScale: Float = 0.7f,
    val wordFadeWidth: Float = 0.5f,
    val enableBlur: Boolean = true,
    val enableScale: Boolean = true,
    /** Interpolate coarse media-position samples at the display refresh rate. */
    val enableFrameInterpolation: Boolean = true,
    /** Playback speed used by frame interpolation. */
    val playbackRate: Float = 1f,
    val alwaysPostpositionBackground: Boolean = false,
    val hoverColor: Color = Color.White.copy(alpha = 0.08f),
    /** Delay before blur and automatic step-following resume after a user drag. */
    val userScrollResumeDelayMs: Long = 5_000,
    /** Anticipation for row focus. The karaoke mask continues to use media time. */
    val lineTransitionLeadMs: Long = 0L,
    val holdsAdjacentLines: Boolean = false,
    /** Advance this value when the media clock performs an explicit seek or reset. */
    val playbackDiscontinuityRevision: Long = 0L,
    /** True for whole-line lyrics such as LRC. Null infers timing from the song. */
    val lineTimedLyrics: Boolean? = null,
)

internal class LyricScrollMotion {
    val spring = AmllSpring(0.0)
    var consumedScroll: Double = 0.0
    var previousTarget: Int? = null

    fun snapToCurrentPosition() {
        spring.snapTo(consumedScroll)
    }
}

/**
 * Compose Multiplatform port of the original AMLL DOM lyric player.
 *
 * The public model mirrors AMLL's `LyricLine`/`LyricWord` interfaces, including
 * duet lines, background vocals, translations, line/word romanization and ruby.
 */
@Composable
fun AppleMusicLyricPlayer(
    lyricLines: List<LyricLine>,
    currentTimeMs: Long,
    /**
     * When [currentTimeMs] was read off the player, on [System.nanoTime]'s
     * nanoseconds, or 0 where the caller has no stamp.
     *
     * The engine fills the frames between readings itself, and it can only do
     * that honestly if it knows how old the reading already was when it arrived:
     * taken as true on arrival, a reading that waited half a second put the
     * words half a second behind the voice and kept them there. This is the one
     * number that turns a lagging sheet into a synchronised one.
     */
    currentTimeSampledAtNanos: Long = 0L,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    style: AppleMusicLyricPlayerStyle = AppleMusicLyricPlayerStyle(),
    fontFamily: FontFamily = FontFamily.Default,
    showTranslation: Boolean = true,
    showRomanization: Boolean = true,
    optimizeOptions: OptimizeLyricOptions = OptimizeLyricOptions(),
    onLineClick: (LyricLine) -> Unit = {},
    emptyContent: @Composable () -> Unit = {},
) {
    val playbackDiscontinuityRevision = style.playbackDiscontinuityRevision
    val playbackTimeMs = rememberInterpolatedPlaybackTime(
        sourceTimeMs = currentTimeMs,
        isPlaying = isPlaying,
        enabled = style.enableFrameInterpolation,
        playbackRate = style.playbackRate,
        discontinuityRevision = playbackDiscontinuityRevision,
        sourceSampledAtNanos = currentTimeSampledAtNanos,
    )
    val processedLines = remember(lyricLines, optimizeOptions) { optimizeLyricLines(lyricLines, optimizeOptions) }
    val groups = remember(processedLines) { groupLyrics(processedLines) }
    val bounds = remember(groups) { groups.map(LyricGroup::bounds) }
    val interludeGaps = remember(bounds) { lyricInterludeGaps(bounds) }
    val rapidTransitions = remember(bounds) {
        bounds.mapIndexed { index, bound ->
            val previous = bounds.getOrNull(index - 1)
            val next = bounds.getOrNull(index + 1)
            bound.endTime - bound.startTime in 1L..650L ||
                (previous != null && bound.startTime - previous.startTime in 1L..650L) ||
                (next != null && next.startTime - bound.startTime in 1L..650L)
        }
    }
    val timeline = remember(groups, style.lineTransitionLeadMs, style.holdsAdjacentLines) {
        LyricTimeline(bounds, style.lineTransitionLeadMs, style.holdsAdjacentLines)
    }
    val lastRevision = remember(timeline) { longArrayOf(playbackDiscontinuityRevision) }
    val timelineSnapshot = remember(timeline, playbackTimeMs, playbackDiscontinuityRevision) {
        val seeking = lastRevision[0] != playbackDiscontinuityRevision
        lastRevision[0] = playbackDiscontinuityRevision
        timeline.sync(playbackTimeMs, forceSeek = seeking)
    }
    val highlightedIndices = timelineSnapshot.highlightedIndices
    val scrollTargetIndex = timelineSnapshot.scrollTargetIndex
    val lastPlayingIndex by rememberUpdatedState(timelineSnapshot.playingIndices.maxOrNull())
    val inferredDynamic = remember(processedLines) { processedLines.any { it.words.size > 1 } }
    val dynamic = style.lineTimedLyrics?.not() ?: inferredDynamic
    val hasDuet = remember(processedLines) { processedLines.any(LyricLine::isDuet) }
    val onLineClickState = rememberUpdatedState(onLineClick)
    val alignPosition = style.alignPosition.coerceIn(0f, 1f)
    val listState = rememberLazyListState()
    var viewportHeight by remember { mutableIntStateOf(0) }
    fun distanceToFocus(index: Int): Int? =
        listState.layoutInfo.distanceToLyricFocus(index, lastPlayingIndex, alignPosition, viewportHeight)
    val scrollMotion = remember(listState, timeline, playbackDiscontinuityRevision) { LyricScrollMotion() }
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    var autoFollow by remember { mutableStateOf(true) }
    var lineTransition by remember(timeline, playbackDiscontinuityRevision) {
        mutableStateOf<LyricLineTransition?>(null)
    }
    var transitionFrameNanos by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lineTransition != null) {
        while (lineTransition != null) {
            val frame = withFrameNanos { it }
            transitionFrameNanos = frame
            if (lineTransition?.isFinished(frame) == true) lineTransition = null
        }
    }

    LaunchedEffect(isDragged) {
        if (isDragged) {
            lineTransition = lineTransition?.release(transitionFrameNanos)
            scrollMotion.previousTarget = null
            scrollMotion.snapToCurrentPosition()
            autoFollow = false
        } else if (!autoFollow) {
            delay(style.userScrollResumeDelayMs.coerceAtLeast(0L))
            autoFollow = true
        }
    }
    LaunchedEffect(scrollTargetIndex, autoFollow, timeline, alignPosition, playbackDiscontinuityRevision) {
        if (!autoFollow || scrollTargetIndex !in groups.indices) return@LaunchedEffect

        val target = scrollTargetIndex
        val seeking = timelineSnapshot.isSeeking
        val previousTarget = scrollMotion.previousTarget
        val rapid = rapidTransitions[target]
        val interlude = interludeGaps[target] != null
        if (!seeking && rapid) delay(32)

        val targetIsMeasured = distanceToFocus(target) != null
        val canStep = !seeking && !interlude && targetIsMeasured &&
            previousTarget != null && target - previousTarget in 1..3
        scrollMotion.previousTarget = target
        if (canStep) {
            // Commit the native scroll, then give the rows the displaced pose for this same frame.
            val frame = withFrameNanos { it }
            val displacement = distanceToFocus(target)
            if (displacement != null) {
                val consumed = listState.scrollBy(displacement.toFloat())
                scrollMotion.consumedScroll += consumed
                scrollMotion.snapToCurrentPosition()
                transitionFrameNanos = frame
                if (consumed != 0f) {
                    lineTransition = (lineTransition ?: LyricLineTransition()).append(target, frame, consumed, rapid)
                }
            } else {
                lineTransition = null
                listState.scrollToItem(target)
                scrollMotion.snapToCurrentPosition()
            }
        } else if (seeking || !targetIsMeasured) {
            lineTransition = null
            listState.scrollToItem(target)
            distanceToFocus(target)?.let { distance ->
                scrollMotion.consumedScroll += listState.scrollBy(distance.toFloat())
            }
            scrollMotion.snapToCurrentPosition()
        } else if (target != previousTarget) {
            lineTransition = null
        }

        val interval = bounds.getOrNull(target - 1)?.let { bounds[target].startTime - it.startTime }
        val policy = lyricScrollSpringPolicy(
            isSeeking = timelineSnapshot.isSeeking,
            isInterludeActive = interlude,
            intervalMs = interval,
        )
        var lastFrameNanos = withFrameNanos { it }

        while (isActive && autoFollow) {
            // Keep the native anchor aligned as an animated backing vocal changes row height.
            val distance = distanceToFocus(target) ?: break
            if (lineTransition != null && distance != 0) {
                val consumed = listState.scrollBy(distance.toFloat())
                scrollMotion.consumedScroll += consumed
                if (consumed != 0f) lineTransition = lineTransition?.reanchor(consumed)
                scrollMotion.snapToCurrentPosition()
                lastFrameNanos = withFrameNanos { it }
                continue
            }
            scrollMotion.spring.updateTarget(scrollMotion.consumedScroll + distance, policy)
            val frameNanos = withFrameNanos { it }
            val next = scrollMotion.spring.step((frameNanos - lastFrameNanos) / 1_000_000_000.0)
            lastFrameNanos = frameNanos
            val requested = (next - scrollMotion.consumedScroll).toFloat()
            val boundedRequest = if (requested > 0f && (lastPlayingIndex ?: target) > target) {
                // A spring carrying velocity from the previous target may pass the active rows' limit.
                requested.coerceAtMost((distanceToFocus(target) ?: 0).coerceAtLeast(0).toFloat())
            } else requested
            val consumed = listState.scrollBy(boundedRequest)
            scrollMotion.consumedScroll += consumed

            val settled = scrollMotion.spring.isSettled() && abs(distance) <= 1
            if (settled || abs(consumed - requested) > 0.5f) {
                scrollMotion.snapToCurrentPosition()
                // Backing vocals and interlude dots can change row heights after the spring settles.
                snapshotFlow { distanceToFocus(target) }.first { it != distance }
                lastFrameNanos = withFrameNanos { it }
            }
        }
    }

    BoxWithConstraints(modifier.clipToBounds().onSizeChanged { viewportHeight = it.height }) {
        if (groups.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { emptyContent() }
            return@BoxWithConstraints
        }
        val topPadding = maxHeight * alignPosition
        val bottomPadding = maxHeight - topPadding
        val overscan = maxHeight * 0.4f
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().layout { measurable, constraints ->
                // Positive step offsets can bring rows above the native viewport back into view.
                val extra = overscan.roundToPx()
                val list = measurable.measure(constraints.offset(vertical = extra))
                layout(list.width, list.height - extra) { list.place(0, -extra) }
            },
            contentPadding = PaddingValues(top = topPadding + overscan, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(style.lineSpacing),
        ) {
            itemsIndexed(groups, key = { index, group -> "${group.main.startTime}:$index" }) { index, group ->
                val highlighted = index in highlightedIndices
                val active = index in timelineSnapshot.playingIndices
                // Past/future rows receive a stable timestamp, so Compose can skip their
                // complete lyric subtree while the player clock keeps ticking.
                val beforeOnset = group.bounds.startTime.coerceAtLeast(Long.MIN_VALUE + 1) - 1
                val afterLift = group.bounds.endTime.coerceAtMost(Long.MAX_VALUE - 1_060L) + 1_060L
                val renderTimeMs = playbackTimeMs.coerceIn(beforeOnset, afterLift)
                val focusIndex = highlightedIndices.maxOrNull() ?: scrollTargetIndex
                val targetBlurRadius = if (style.enableBlur && autoFollow && !highlighted &&
                    playbackTimeMs < group.bounds.startTime
                ) {
                    val distance = (index - focusIndex).coerceAtLeast(0)
                    min(5f, (distance + 1) * (style.fontSize.value / 40f).coerceIn(0.8f, 1.2f)).dp
                } else 0.dp
                val blurRadius by animateDpAsState(
                    targetValue = targetBlurRadius,
                    animationSpec = tween(durationMillis = 400),
                    label = "amll-line-blur",
                )
                val clickHandler = remember(group.main) {
                    {
                        autoFollow = true
                        onLineClickState.value(group.main)
                    }
                }
                val gap = interludeGaps[index]
                Column(Modifier.graphicsLayer {
                    translationY = lineTransition?.offset(index, transitionFrameNanos) ?: 0f
                }) {
                    AnimatedVisibility(
                        visible = gap != null && timelineSnapshot.playingIndices.isEmpty() &&
                            playbackTimeMs >= gap.startTime && playbackTimeMs < gap.endTime,
                        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
                    ) {
                        if (gap != null) InterludeDots(
                            animation = calculateInterludeDotsAnimation(
                                elapsedMs = (playbackTimeMs - gap.startTime).coerceIn(0, gap.endTime - gap.startTime),
                                durationMs = gap.endTime - gap.startTime,
                            ),
                            color = style.color,
                            duet = group.main.isDuet,
                        )
                    }
                    LyricGroupView(
                        group = group,
                        currentTimeMs = renderTimeMs,
                        active = active,
                        highlighted = highlighted,
                        dynamic = dynamic,
                        rapid = rapidTransitions[index],
                        isUserScrolling = !autoFollow,
                        hasDuet = hasDuet,
                        isPlaying = isPlaying,
                        blurRadius = if (highlighted || !autoFollow) 0.dp else blurRadius,
                        style = style,
                        fontFamily = fontFamily,
                        showTranslation = showTranslation,
                        showRomanization = showRomanization,
                        onClick = clickHandler,
                        modifier = Modifier,
                    )
                }
            }
        }
    }
}

private fun LazyListLayoutInfo.distanceToLyricFocus(
    firstPlayingIndex: Int,
    lastPlayingIndex: Int?,
    alignPosition: Float,
    viewportHeight: Int,
): Int? {
    val first = visibleItemsInfo.firstOrNull { it.index == firstPlayingIndex } ?: return null
    val preferred = first.offset + (first.size * alignPosition).roundToInt()
    if (lastPlayingIndex == null || lastPlayingIndex <= firstPlayingIndex || viewportHeight <= 0) return preferred

    val last = visibleItemsInfo.firstOrNull { it.index == lastPlayingIndex }
    return overlappingLyricFocusDistance(
        preferred = preferred,
        firstTop = first.offset,
        lastBottom = last?.let { it.offset + it.size },
        // LazyColumn extends above its clipped viewport to draw spring offsets.
        viewportTop = viewportEndOffset - viewportHeight,
        viewportBottom = viewportEndOffset,
    )
}

internal fun overlappingLyricFocusDistance(
    preferred: Int,
    firstTop: Int,
    lastBottom: Int?,
    viewportTop: Int,
    viewportBottom: Int,
): Int {
    val limit = firstTop - viewportTop
    // If the last row is still below the measured area, use the space above the first row to reveal it.
    val minimum = lastBottom?.minus(viewportBottom) ?: limit
    return maxOf(preferred, minimum).coerceAtMost(limit)
}

@Composable
private fun LyricGroupView(
    group: LyricGroup,
    currentTimeMs: Long,
    active: Boolean,
    highlighted: Boolean,
    dynamic: Boolean,
    rapid: Boolean,
    isUserScrolling: Boolean,
    hasDuet: Boolean,
    isPlaying: Boolean,
    blurRadius: Dp,
    style: AppleMusicLyricPlayerStyle,
    fontFamily: FontFamily,
    showTranslation: Boolean,
    showRomanization: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val targetOpacity = when {
        highlighted -> 0.85f
        dynamic -> 1f
        else -> 0.2f
    }
    val releasedOpacity by animateFloatAsState(
        targetValue = targetOpacity,
        animationSpec = tween(durationMillis = 400),
        label = "amll-line-opacity",
    )
    val alignment = if (group.main.isDuet) Alignment.End else Alignment.Start
    val backgroundFirst = !style.alwaysPostpositionBackground &&
        (group.background?.words?.firstOrNull()?.startTime ?: Long.MAX_VALUE) <
        (group.main.words.firstOrNull()?.startTime ?: group.main.startTime)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val targetScale = when {
        !style.enableScale -> 1f
        pressed -> 0.98f
        !highlighted && isPlaying && !isUserScrolling && !hovered -> 0.97f
        else -> 1f
    }
    val scale = remember { Animatable(targetScale) }
    LaunchedEffect(targetScale, rapid, pressed, style.enableScale) {
        if (!style.enableScale) scale.snapTo(1f)
        else if (pressed) scale.animateTo(targetScale, tween(160))
        else {
            if (rapid) delay(60)
            scale.animateTo(targetScale, spring(dampingRatio = 0.9f, stiffness = 130.5f))
        }
    }
    val interactionColor by animateColorAsState(
        when {
            pressed -> style.color.copy(alpha = 0.12f)
            hovered -> style.hoverColor
            else -> Color.Transparent
        },
        label = "amll-line-interaction",
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = if (group.main.isDuet) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(style.lineWidthFraction.coerceIn(0.1f, 1f))
                .then(
                    if (hasDuet) {
                        if (group.main.isDuet) Modifier.padding(start = style.horizontalPadding * 2)
                        else Modifier.padding(end = style.horizontalPadding * 2)
                    } else Modifier
                )
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    transformOrigin = if (group.main.isDuet) TransformOrigin(1f, 0.5f) else TransformOrigin(0f, 0.5f)
                    alpha = if (highlighted) targetOpacity else releasedOpacity
                }
                .then(if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier)
                .semantics { selected = active }
                .background(interactionColor, RoundedCornerShape(style.fontSize.value.dp * 0.25f))
                .hoverable(interactionSource)
                .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
                .padding(horizontal = style.horizontalPadding, vertical = style.fontSize.value.dp * 0.4f),
            horizontalAlignment = alignment,
            verticalArrangement = Arrangement.spacedBy(style.fontSize.value.dp * 0.3f),
        ) {
            if (backgroundFirst) BackgroundLine(
                group.background,
                currentTimeMs,
                active,
                isPlaying,
                isUserScrolling,
                dynamic,
                rapid,
                true,
                style,
                fontFamily,
                showTranslation,
                showRomanization,
            )
            LyricLineView(group.main, currentTimeMs, active, dynamic, rapid, style, fontFamily, showTranslation, showRomanization)
            if (!backgroundFirst) BackgroundLine(
                group.background,
                currentTimeMs,
                active,
                isPlaying,
                isUserScrolling,
                dynamic,
                rapid,
                false,
                style,
                fontFamily,
                showTranslation,
                showRomanization,
            )
        }
    }
}

@Composable
private fun BackgroundLine(
    line: LyricLine?,
    currentTimeMs: Long,
    active: Boolean,
    isPlaying: Boolean,
    isUserScrolling: Boolean,
    dynamic: Boolean,
    rapid: Boolean,
    isBeforeMain: Boolean,
    style: AppleMusicLyricPlayerStyle,
    fontFamily: FontFamily,
    showTranslation: Boolean,
    showRomanization: Boolean,
) {
    if (line == null) return
    val collapseEdge = if (isBeforeMain) Alignment.Bottom else Alignment.Top
    val backgroundStyle = remember(style) {
        style.copy(fontSize = style.fontSize * style.backgroundLineScale)
    }
    AnimatedVisibility(
        visible = active || !isPlaying || isUserScrolling,
        enter = fadeIn(lyricRevealSpring()) +
            expandVertically(lyricRevealSpring(), expandFrom = collapseEdge, clip = false),
        exit = fadeOut(lyricRevealSpring()) +
            shrinkVertically(lyricRevealSpring(), shrinkTowards = collapseEdge, clip = false),
    ) {
        val reveal by transition.animateFloat(
            transitionSpec = { lyricRevealSpring() },
            label = "amll-backup-vocal-pose",
        ) { if (it == EnterExitState.Visible) 1f else 0f }
        Box(
            Modifier.graphicsLayer {
                val progress = reveal.coerceIn(0f, 1f)
                scaleX = 0.9f + 0.1f * progress
                scaleY = 0.72f + 0.28f * progress
                translationY = 10.dp.toPx() * (1f - progress) * (if (isBeforeMain) 1f else -1f)
                alpha = 0.4f
                transformOrigin = TransformOrigin(0.5f, if (isBeforeMain) 1f else 0f)
            }
        ) {
            LyricLineView(
                line = line,
                currentTimeMs = currentTimeMs,
                active = active,
                dynamic = dynamic,
                rapid = rapid,
                style = backgroundStyle,
                fontFamily = fontFamily,
                showTranslation = showTranslation,
                showRomanization = showRomanization,
            )
        }
    }
}

private fun <T> lyricRevealSpring(): FiniteAnimationSpec<T> =
    spring(dampingRatio = 0.7864f, stiffness = 127.78f)

@Composable
private fun LyricLineView(
    line: LyricLine,
    currentTimeMs: Long,
    active: Boolean,
    dynamic: Boolean,
    rapid: Boolean,
    style: AppleMusicLyricPlayerStyle,
    fontFamily: FontFamily,
    showTranslation: Boolean,
    showRomanization: Boolean,
) {
    val alignment = if (line.isDuet) Alignment.End else Alignment.Start
    val animatedDarkColor by animateColorAsState(
        targetValue = style.color.copy(
            alpha = if (active) style.activeDarkMaskAlpha else style.inactiveMaskAlpha,
        ),
        animationSpec = tween(durationMillis = if (active) 300 else 450),
        label = "amll-line-dark-mask",
    )
    val animatedBrightColor by animateColorAsState(
        targetValue = style.color.copy(
            alpha = if (active) style.activeMaskAlpha else style.inactiveMaskAlpha,
        ),
        animationSpec = tween(durationMillis = if (active) 300 else 450),
        label = "amll-line-bright-mask",
    )
    Column(horizontalAlignment = alignment) {
        BalancedLyricWords(
            words = line.words,
            currentTimeMs = currentTimeMs,
            active = active,
            duet = line.isDuet,
            dynamic = dynamic,
            rapid = rapid,
            backgroundVocal = line.isBG,
            style = style,
            fontFamily = fontFamily,
            darkColor = if (active) style.color.copy(alpha = style.activeDarkMaskAlpha) else animatedDarkColor,
            brightColor = if (active) style.color.copy(alpha = style.activeMaskAlpha) else animatedBrightColor,
        )
        val subStyle = remember(style, fontFamily, line.isDuet) {
            TextStyle(
                color = style.color.copy(alpha = 0.3f),
                fontSize = maxTextUnit(style.fontSize * 0.5f, 10.sp),
                lineHeight = maxTextUnit(style.fontSize * 0.75f, 15.sp),
                fontWeight = FontWeight.SemiBold,
                fontFamily = fontFamily,
                textAlign = if (line.isDuet) TextAlign.End else TextAlign.Start,
            )
        }
        if (showTranslation && line.translatedLyric.isNotBlank()) BasicText(
            text = line.translatedLyric,
            modifier = Modifier.fillMaxWidth(),
            style = subStyle,
        )
        if (showRomanization && line.romanLyric.isNotBlank()) BasicText(
            text = line.romanLyric,
            modifier = Modifier.fillMaxWidth(),
            style = subStyle,
        )
    }
}

@Composable
internal fun LyricChunkView(
    words: List<LyricWord>,
    sweep: LyricChunkSweep,
    currentTimeMs: Long,
    active: Boolean,
    rapid: Boolean,
    backgroundVocal: Boolean,
    style: AppleMusicLyricPlayerStyle,
    fontFamily: FontFamily,
    darkColor: Color,
    brightColor: Color,
    hasRubyLine: Boolean,
    hasRomanLine: Boolean,
) {
    val text = remember(words) { words.joinToString("") { maskObscene(it) } }
    val characters = remember(text) { splitGraphemeClusters(text) }
    val characterWeights = remember(words) { lyricChunkCharacterWeights(words) }
    val onset = words.first().startTime
    val duration = words.last().endTime - onset
    val emphasizes = remember(text, duration) { shouldEmphasize(text, duration) }
    val amount = remember(duration) { lyricEmphasisAmount(duration) }
    val highlightProgress = if (active) {
        sweep.character?.phase(currentTimeMs)
            ?: calculateLyricChunkProgress(words, currentTimeMs, characterWeights, sweep.handoffs)
    } else 0f
    val emphasisProgress = when {
        !active || currentTimeMs < onset -> 0f
        duration <= 0L -> 1f
        else -> ((currentTimeMs - onset).toFloat() / duration).coerceIn(0f, 1f)
    }
    val poses = if (emphasizes) characters.indices.map { index ->
        calculateEmphasisCharacterMotion(emphasisProgress, index, characters.size, amount)
    } else emptyList()

    val lift = lyricWordLift(words, currentTimeMs - if (rapid) 60L else 0L)
    val lastActiveLift = remember(words) { floatArrayOf(0f) }
    SideEffect { if (active) lastActiveLift[0] = lift }
    val targetLift = if (active) lift else lastActiveLift[0]
    val activation by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(350, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)),
        label = "amll-word-lift",
    )
    val frameLift = if (style.enableFrameInterpolation) targetLift else {
        val animated by animateFloatAsState(targetLift, tween(100, easing = LinearEasing), label = "amll-sampled-word-lift")
        animated
    }
    val fontSizePx = with(LocalDensity.current) { style.fontSize.toPx() }
    val haloAlpha = if (active) lyricWordGlow(highlightProgress, amount) else 0f
    val haloRadius = fontSizePx * if (emphasizes) 0.22f else 0.14f
    val haloBlur = remember(haloRadius) { BlurEffect(haloRadius, haloRadius, TileMode.Decal) }
    val annotationStyle = TextStyle(
        color = darkColor,
        fontSize = style.fontSize * 0.5f,
        lineHeight = style.fontSize * 0.5f,
        fontWeight = FontWeight.Bold,
        fontFamily = fontFamily,
    )
    val glyphStyle = annotationStyle.copy(fontSize = style.fontSize, lineHeight = style.fontSize * 1.2f)
    val ruby = remember(words) { words.flatMap(LyricWord::ruby).joinToString("") { it.word } }
    val roman = remember(words) { words.joinToString("") { it.romanWord } }
    val bleed = (fontSizePx * (0.9f + 0.009f * (characters.size - 1).coerceAtLeast(0))).roundToInt()

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (hasRubyLine) BasicText(ruby.ifEmpty { "\u00a0" }, style = annotationStyle, maxLines = 1)
        Box(Modifier.graphicsLayer {
            translationY = -fontSizePx * (if (backgroundVocal) 0.1f else 0.05f) * frameLift * activation
        }) {
            LyricGlyphs(text, characters, poses, glyphStyle)
            if (active) {
                val mask = Modifier.lyricMask(highlightProgress, sweep.character, fontSizePx * style.wordFadeWidth, bleed)
                if (haloBlur.isSupported()) {
                    LyricGlyphs(
                        text, characters, poses, glyphStyle.copy(color = style.color),
                        Modifier.clearAndSetSemantics {}
                            .lyricInset(-bleed)
                            .graphicsLayer {
                                alpha = haloAlpha
                                renderEffect = haloBlur
                            }
                            .then(mask)
                            .lyricInset(bleed),
                    )
                }
                val fallbackShadow = if (haloAlpha > 0 && !haloBlur.isSupported()) {
                    Shadow(style.color.copy(alpha = haloAlpha), blurRadius = haloRadius)
                } else null
                LyricGlyphs(
                    text, characters, poses, glyphStyle.copy(color = brightColor, shadow = fallbackShadow),
                    Modifier.clearAndSetSemantics {}
                        .lyricInset(-bleed)
                        .then(mask)
                        .lyricInset(bleed),
                )
            }
        }
        if (hasRomanLine) BasicText(roman.ifBlank { "\u00a0" }, style = annotationStyle, maxLines = 1)
    }
}

/** A negative inset lets the drawing layer extend beyond the resting glyph bounds. */
private fun Modifier.lyricInset(inset: Int): Modifier = layout { measurable, constraints ->
    val child = measurable.measure(constraints.offset(-inset * 2, -inset * 2))
    layout(child.width + inset * 2, child.height + inset * 2) {
        child.place(inset, inset)
    }
}

private fun Modifier.lyricMask(
    progress: Float,
    sweep: LyricCharacterSweep?,
    fadeWidth: Float,
    inset: Int,
): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
    val width = (size.width - inset * 2).coerceAtLeast(1f)
    val bandWidth = fadeWidth.coerceIn(0f, width / 2f)
    val normalizedProgress = if (sweep == null) progress else {
        ((sweep.maskHead(progress, width, bandWidth) + bandWidth / 2f) / (width + bandWidth)).coerceIn(0f, 1f)
    }
    val band = lyricProgressMaskBand(normalizedProgress, width, bandWidth)
    val start = inset + band.opaqueEnd
    val end = inset + band.clearStart
    val mask = Brush.horizontalGradient(
        0f to Color.White,
        0.25f to Color.White.copy(alpha = 0.84f),
        0.5f to Color.White.copy(alpha = 0.5f),
        0.75f to Color.White.copy(alpha = 0.16f),
        1f to Color.Transparent,
        startX = start,
        endX = end.coerceAtLeast(start + 0.01f),
    )
    onDrawWithContent {
        if (normalizedProgress > 0f) {
            drawContent()
            drawRect(mask, blendMode = BlendMode.DstIn)
        }
    }
}

@Composable
private fun LyricGlyphs(
    text: String,
    characters: List<String>,
    poses: List<EmphasisCharacterMotion>,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    if (poses.isEmpty()) {
        BasicText(text, modifier, style = style)
        return
    }

    val fontSizePx = with(LocalDensity.current) { style.fontSize.toPx() }
    Layout(
        modifier = modifier,
        content = { characters.forEach { BasicText(it, style = style) } },
    ) { measurables, constraints ->
        val glyphs = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val width = glyphs.sumOf { it.width }.coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = (glyphs.maxOfOrNull { it.height } ?: 0).coerceIn(constraints.minHeight, constraints.maxHeight)
        val offsets = emphasisGlyphOffsets(glyphs.map { it.width }, poses.map { it.scale })
        layout(width, height) {
            var x = 0
            glyphs.forEachIndexed { index, glyph ->
                val pose = poses[index]
                glyph.placeWithLayer(x, height - glyph.height) {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    scaleX = pose.scale
                    scaleY = pose.verticalScale
                    translationX = offsets[index]
                    translationY = pose.translationYEm * fontSizePx
                }
                x += glyph.width
            }
        }
    }
}

/**
 * Maps independently timed syllables to one monotonic visual progress value.
 * Each syllable keeps its own timing, while the mask travels only once across
 * the complete unbroken word instead of restarting at every syllable boundary.
 */
internal fun calculateLyricChunkProgress(
    words: List<LyricWord>,
    timeMs: Long,
    characterWeights: IntArray = lyricChunkCharacterWeights(words),
    handoffs: List<LyricSweepHandoff> = lyricSweepHandoffs(words),
): Float {
    if (words.isEmpty()) return 0f
    var totalWeight = 0
    var completedWeight = 0f
    words.forEachIndexed { index, word ->
        val weight = characterWeights.getOrElse(index) { 1 }.coerceAtLeast(1)
        totalWeight += weight
        completedWeight += weight * handoffs[index].progress(word, timeMs)
    }
    return (completedWeight / totalWeight.coerceAtLeast(1)).coerceIn(0f, 1f)
}

internal fun lyricChunkCharacterWeights(words: List<LyricWord>): IntArray =
    IntArray(words.size) { index ->
        splitGraphemeClusters(maskObscene(words[index])).size.coerceAtLeast(1)
    }

@Composable
private fun InterludeDots(animation: InterludeDotsAnimation, color: Color, duet: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .graphicsLayer {
                scaleX = animation.scale
                scaleY = animation.scale
                transformOrigin = if (duet) TransformOrigin(1f, 0.5f) else TransformOrigin(0f, 0.5f)
            },
        horizontalArrangement = if (duet) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            Canvas(Modifier.padding(2.dp).size(16.dp).graphicsLayer { alpha = animation.opacities[index] }) {
                drawCircle(color)
            }
        }
    }
}

private data class LyricGroup(val main: LyricLine, val background: LyricLine? = null) {
    val bounds = lyricGroupRenderBounds(main, background)
}

internal fun lyricGroupRenderBounds(main: LyricLine, background: LyricLine?): LyricTimeBounds {
    var earliest = Long.MAX_VALUE
    var latest = Long.MIN_VALUE
    fun include(startTime: Long, endTime: Long) {
        earliest = min(earliest, min(startTime, endTime))
        latest = max(latest, max(startTime, endTime))
    }
    fun includeLine(line: LyricLine) {
        val sung = line.words.filter { it.word.isNotBlank() }.ifEmpty { line.words }
        if (sung.isEmpty()) include(line.startTime, line.endTime)
        sung.forEach { include(it.startTime, it.endTime) }
        latest = max(latest, line.endTime)
    }
    includeLine(main)
    background?.let(::includeLine)
    return LyricTimeBounds(earliest, latest)
}

internal data class InterludeDotsAnimation(
    val scale: Float,
    val opacities: List<Float>,
)

/** Time-anchored port of AMLL's breathing and staggered interlude dots. */
internal fun calculateInterludeDotsAnimation(elapsedMs: Long, durationMs: Long): InterludeDotsAnimation {
    if (durationMs <= 0L || elapsedMs !in 0..durationMs) {
        return InterludeDotsAnimation(0f, listOf(0f, 0f, 0f))
    }
    val current = elapsedMs.toDouble()
    val duration = durationMs.toDouble()
    val breatheDuration = duration / ceil(duration / 1_500.0).coerceAtLeast(1.0)
    var scale = sin(1.5 * PI - current / breatheDuration * 2.0) / 20.0 + 1.0
    var opacity = when {
        current < 500.0 -> 0.0
        current < 1_000.0 -> (current - 500.0) / 500.0
        else -> 1.0
    }
    if (current < 2_000.0) scale *= easeOutExpo(current / 2_000.0)

    val remaining = duration - current
    if (remaining < 750.0) {
        scale *= 1.0 - easeInOutBack((750.0 - remaining) / 1_500.0)
    }
    if (remaining < 375.0) opacity *= (remaining / 375.0).coerceIn(0.0, 1.0)

    val dotsDuration = (duration - 750.0).coerceAtLeast(1.0)
    val opacities = List(3) { index ->
        val delayed = current - dotsDuration / 3.0 * index
        val local = ((delayed * 3.0 / dotsDuration) * 0.75).coerceIn(0.25, 1.0)
        (opacity * local).coerceIn(0.0, 1.0).toFloat()
    }
    return InterludeDotsAnimation(
        scale = (scale.coerceAtLeast(0.0) * 0.7).toFloat(),
        opacities = opacities,
    )
}

private fun easeOutExpo(value: Double): Double =
    if (value >= 1.0) 1.0 else 1.0 - 2.0.pow(-10.0 * value.coerceAtLeast(0.0))

private fun easeInOutBack(value: Double): Double {
    val x = value.coerceIn(0.0, 1.0)
    val c1 = 1.70158
    val c2 = c1 * 1.525
    return if (x < 0.5) {
        (2.0 * x).pow(2) * ((c2 + 1.0) * 2.0 * x - c2) / 2.0
    } else {
        ((2.0 * x - 2.0).pow(2) * ((c2 + 1.0) * (x * 2.0 - 2.0) + c2) + 2.0) / 2.0
    }
}

private fun groupLyrics(lines: List<LyricLine>): List<LyricGroup> {
    val groups = mutableListOf<LyricGroup>()
    lines.forEach { line ->
        if (line.isBG && groups.isNotEmpty() && groups.last().background == null) {
            groups[groups.lastIndex] = groups.last().copy(background = line)
        } else {
            groups += LyricGroup(line)
        }
    }
    return groups
}

fun findActiveLyricIndex(lines: List<LyricLine>, timeMs: Long): Int {
    if (lines.isEmpty() || timeMs < lines.first().startTime) return -1
    return lines.indexOfLast { timeMs >= it.startTime }.coerceAtLeast(0)
}

fun findPlayingLyricIndices(lines: List<LyricLine>, timeMs: Long): Set<Int> =
    lines.indices.filterTo(linkedSetOf()) { index ->
        timeMs >= lines[index].startTime && timeMs < lines[index].endTime
    }

fun wordProgress(word: LyricWord, timeMs: Long): Float {
    if (word.endTime <= word.startTime) return if (timeMs >= word.startTime) 1f else 0f
    return ((timeMs - word.startTime).toFloat() / (word.endTime - word.startTime)).coerceIn(0f, 1f)
}

fun shouldEmphasize(word: LyricWord): Boolean =
    shouldEmphasize(maskObscene(word), word.endTime - word.startTime)

private fun shouldEmphasize(text: String, durationMs: Long): Boolean {
    val trimmed = text.trim()
    val characters = splitGraphemeClusters(trimmed)
    return durationMs >= 1_000 && (!trimmed.all { it.isLetter() } || characters.size in 2..7)
}

internal fun maskObscene(word: LyricWord): String = if (!word.obscene) word.word else {
    val text = word.word
    when {
        text.length <= 2 -> "*".repeat(text.length)
        else -> text.first() + "*".repeat(text.length - 2) + text.last()
    }
}

private fun maxTextUnit(a: TextUnit, b: TextUnit): TextUnit = if (a.value >= b.value) a else b
