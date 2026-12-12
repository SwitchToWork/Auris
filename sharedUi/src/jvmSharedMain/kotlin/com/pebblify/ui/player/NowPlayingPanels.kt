package com.pebblify.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.pebblify.data.lyrics.LyricLine
import com.pebblify.data.model.Song
import com.pebblify.playback.PlaybackPosition
import com.pebblify.data.settings.LastPlayerScreen
import com.pebblify.data.lyrics.withSyntheticWords
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.unit.sp

/**
 * Which surface the portrait player is showing — the sleeve, the lyrics or the
 * queue — and the state that travels with the two panels.
 *
 * One holder rather than a dozen loose states, so the pieces of the player
 * that open, close and follow the panels can be handed one object. Each field
 * is still a state of its own: a write invalidates only what reads that field.
 *
 * [restored] is the surface the player was last left on — read once when the
 * expanded player is created, so reopening it (and a process restart) returns
 * to the same surface.
 */
@Stable
internal class PlayerPanelState(restored: LastPlayerScreen) {
    var queueOpen by mutableStateOf(restored == LastPlayerScreen.QUEUE)
    var lyricsOpen by mutableStateOf(restored == LastPlayerScreen.LYRICS)

    /**
     * 0 = full sleeve, 1 = queue. Everything that moves reads off this.
     *
     * Plain state driven by an animation rather than an animated value,
     * because it has two drivers and only one of them is an animation: the
     * toggle at the foot of the player, which travels end to end, and a finger
     * dragging the sleeve upward, which sets it outright. An animation keyed on
     * [queueOpen] cannot be pushed around mid-flight by a drag — and a drag that
     * could only move the *target* would have nothing to show for itself until
     * it was released, then jump from wherever the animation had got to.
     *
     * Read only inside layout and draw lambdas and the player's thresholds,
     * never as a value in composition.
     */
    val queueSlide: MutableFloatState = mutableFloatStateOf(0f)

    /**
     * Whether the lyrics or queue list is actively mid-scroll. The player's own
     * swipe gestures — skip-by-drag and the dismiss band — are suppressed for
     * as long as either is true, so a scroll that grazes past a list's edge
     * can never be misread as a drag meant for the player underneath it. Reset
     * whenever the owning panel closes, since a list scrolled mid-transition
     * out never gets a matching "stopped scrolling" event of its own.
     */
    var lyricsScrolling by mutableStateOf(false)
    var queueScrolling by mutableStateOf(false)

    var lyricsControlsOpen by mutableStateOf(restored == LastPlayerScreen.LYRICS)
    var queueControlsOpen by mutableStateOf(true)

    /**
     * Whether a finger is on the sleeve right now. Parks the queue's settle
     * rather than leaving the two to write the same value on alternate frames.
     */
    var queueDragging by mutableStateOf(false)

    /**
     * Bumped when a drag hands the value back, so the settle runs again even
     * though [queueOpen] may not have moved: a swipe that gave up short of
     * [QUEUE_CARRY_FRACTION] has to fall back to 0 just as surely as one that
     * carried has to finish reaching 1.
     */
    var queueReleased by mutableIntStateOf(0)

    // Change the panel and its controls in the same snapshot. Driving the
    // controls from a LaunchedEffect left one composed frame where lyrics were
    // open but the half-player was not, so every trip into lyrics briefly
    // started an exit animation and reversed it on the following frame.
    val openLyrics: () -> Unit = {
        lyricsControlsOpen = true
        lyricsOpen = true
        queueOpen = false
    }
    val closeLyrics: () -> Unit = {
        lyricsControlsOpen = false
        lyricsOpen = false
    }
    val toggleLyrics: () -> Unit = {
        if (lyricsOpen) closeLyrics() else openLyrics()
    }
    val toggleQueue: () -> Unit = {
        val opening = !queueOpen
        if (opening && lyricsOpen) queueSlide.floatValue = 1f
        // With the queue rather than after it, for the reason [openLyrics]
        // gives: left to an effect, it was a second recomposition of the whole
        // player on the sleeve's first frame of moving.
        if (opening) queueControlsOpen = true
        queueOpen = opening
        if (opening) closeLyrics()
    }

    /** Back to the sleeve from either panel. */
    val closePanels: () -> Unit = {
        queueOpen = false
        closeLyrics()
    }
}

/**
 * How far the portrait sleeve has collapsed into the header, 0 to 1, and the
 * handful of thresholds composition is allowed to ask of it.
 *
 * A queue tap/drag already owns a 420ms progress value ([PlayerPanelState.queueSlide]).
 * Reusing it avoids driving this large layout from two independent animations
 * on every frame. Lyrics retain the ordinary collapse animation ([animated]);
 * switching queue -> lyrics stays at one because its target never changed.
 */
@Stable
internal class PlayerCollapse(panels: PlayerPanelState, animated: State<Float>) {
    /**
     * A function rather than a value. It moves on every frame of a 420ms
     * collapse and of a finger dragging the queue, and read as a value it
     * recomposed the whole player on each of those frames — the sleeve, the
     * credits, both panels and the controls, just to move a few of them. Layout
     * and draw lambdas call it where they place or paint; composition only asks
     * the thresholds below, each of which changes once per collapse.
     */
    val p: () -> Float = {
        val queueOwnsCollapse = !panels.lyricsOpen &&
            (panels.queueOpen || panels.queueDragging || panels.queueSlide.floatValue > 0.001f)
        if (queueOwnsCollapse) panels.queueSlide.floatValue else animated.value
    }
    val started by derivedStateOf { p() > 0f }
    val atRest by derivedStateOf { p() == 0f }
    val pastSettling by derivedStateOf { p() >= 0.01f }
    val pastHalf by derivedStateOf { p() >= 0.5f }
    val almostDone by derivedStateOf { p() >= 0.999f }
    val done by derivedStateOf { p() >= 1f }
    val queueShowing by derivedStateOf { panels.queueSlide.floatValue > 0.01f }
}

/**
 * The full lyrics panel of the portrait player, with its translation,
 * romanisation and Sing controls and the bar that shares a pick.
 *
 * Kept composed but off screen while [visible] is false once the player has
 * prewarmed it, so opening it does not lay out every line on the frame the
 * sleeve starts moving.
 */
@Composable
internal fun BoxScope.PortraitLyricsPane(
    visible: Boolean,
    /** The panel's own fade-up after the sleeve has settled. Read in draw. */
    fade: () -> Float,
    panels: PlayerPanelState,
    lyrics: List<LyricLine>?,
    lyricsTranslation: LyricsTranslationUi,
    song: Song,
    lyricsPlayhead: LyricPlayhead,
    lyricsUnavailable: Boolean,
    isPlaying: Boolean,
    position: PlaybackPosition,
    onSeekToLine: (Long) -> Unit,
    canPick: Boolean,
    lyricPicker: LyricsPicker,
    singActive: Boolean,
    onOpenSing: () -> Unit,
) {
    LyricsTranslationMotion(
        trigger = lyricsTranslation.transition,
        reduceMotion = lyricsTranslation.reduceMotion,
        modifier = Modifier
            .fillMaxSize()
            .padding(top = HEADER_HEIGHT)
            // Keep the prepared list measured but completely
            // outside hit-testing/drawing until it is needed.
            .offset {
                if (visible) IntOffset.Zero else IntOffset(100_000, 0)
            }
            // Arrives after the sleeve has finished collapsing
            // into the header rather than during — see
            // [collapseDone]. Fading lyrics in over a sleeve
            // still mid-collapse doubled the same movement in
            // two places on screen at once, and composing them
            // there was what made the collapse stutter.
            .graphicsLayer { alpha = if (visible) fade() else 0f },
    ) { particleProgress ->
        // Apple Music's engine, when it is on.
        //
        // A branch at the call site rather than a rewrite of the panel: the panel
        // carries this app's translation, offset, picking and controls, and replacing
        // it wholesale to gain a renderer would lose all of them. The engine draws;
        // everything around it stays ours.
        // Echo first: it needs no clock, so there is nothing to get wrong.
        val useEcho by PlayerSettings.echoLyrics.collectAsStateWithLifecycle()
        if (useEcho) {
            EchoLyrics(
                lines = lyrics.orEmpty(),
                // Read straight off the player, every frame.
                // The player's own reading, unmodified — that is the point. Any
                // offset the listener set is applied to the sheet, not to the clock.
                positionProvider = { position.positionMs },
                modifier = Modifier.fillMaxSize(),
            )
            return@LyricsTranslationMotion
        }

        val useApple by PlayerSettings.appleLyrics.collectAsStateWithLifecycle()
        if (useApple) {
            val appleLines = remember(lyrics, lyricsTranslation.subLines) {
                lyrics.orEmpty().toAppleLines(lyricsTranslation.subLines)
            }

            // The hand control only — not the automatic ratio.
            //
            // The automatic one is derived from where the sheet's last line lands
            // against the track's length, and that is a poor estimate: a last lyric
            // several seconds before the outro makes the sheet look short and the
            // ratio too strong, so the words run ahead; a trailing blank line makes it
            // look long and they lag. That is the "sometimes faster, sometimes slower"
            // — the correction was varying per song, not the sync.
            //
            // The slider is the honest version: one number, set by the listener, doing
            // the same thing every time.
            val manualSpeed by PlayerSettings.lyricsSpeed.collectAsStateWithLifecycle()
            val engineRate = manualSpeed
            top.met6.amll.AppleMusicLyricPlayer(
                lyricLines = appleLines,
                currentTimeMs = lyricsPlayhead.positionMs,
                // When that reading was taken. Without it the engine dated the
                // reading by the frame it arrived on, which put the words a
                // reporting interval behind the voice — the lag that stayed
                // after every other part of the sync had been fixed.
                currentTimeSampledAtNanos = position.sampledAtNanos,
                // Inset from the edges, and narrower than the panel.
                //
                // Full bleed, the lines ran from glass to glass and the page read as
                // a wall of text rather than lyrics on a phone. A lyric line wants a
                // margin on both sides — that is most of what makes Apple's own screen
                // feel calm at this width.
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                isPlaying = isPlaying && position.advancing,
                style = top.met6.amll.AppleMusicLyricPlayerStyle(
                    // Sized for a phone, now that a line can wrap.
                    //
                    // These were 22sp at 98% width only because a line had
                    // nowhere to break: the sheet's words arrived with no
                    // spaces between them, so every line was one unbreakable
                    // block that had to be shrunk until it fit, and even then
                    // ran off the right edge. The spaces are put back in the
                    // bridge now, so the engine's own line breaker can do its
                    // job and the type can be the size a lyric wants to be.
                    // 27sp, and almost the full width.
                    //
                    // 22sp inside 26dp margins left the lyrics a narrow column of
                    // small type that broke every line in two — nothing like the other
                    // engines, which use the width they have. A lyric line should be
                    // as large as the panel allows and break only when it must.
                    fontSize = 27.sp,
                    lineWidthFraction = 1f,
                    // More air between lines. They were sitting close enough to read
                    // as paragraphs, which is the clutter.
                    lineSpacing = 14.dp,
                    // The active line sits further down than the engine's default, so
                    // it clears the player's header instead of scrolling up into it.
                    alignPosition = 0.30f,
                    // Fills the frames between position readings — the stepping no
                    // clock in this app managed to hide.
                    enableFrameInterpolation = true,
                    // Told when the playhead jumps on purpose.
                    //
                    // The interpolator carries its own clock forward between readings,
                    // and without this it cannot tell a seek from a late reading — so
                    // after a seek it kept advancing from where it had been, and the
                    // words sat off by however much was skipped until something else
                    // corrected them. That is the sync that came and went.
                    //
                    // The playhead's revision, not the player's: it changes for the
                    // lyrics offset as well, so moving the slider lands the words at
                    // once instead of walking them there a quarter of a frame at a
                    // time.
                    playbackDiscontinuityRevision = lyricsPlayhead.discontinuity,
                    // A line turns just before the singer starts, which is what the eye
                    // expects when it reads ahead of the ear.
                    lineTransitionLeadMs = 300L,
                    // Scales the lyric clock, which is the correct answer for a
                    // slowed remix rather than an offset that cannot follow one.
                    playbackRate = engineRate,
                ),
                // Our own switches, not the engine's defaults.
                showTranslation = lyricsTranslation.showingTranslation,
                showRomanization = lyricsTranslation.showingRomanization,
                onLineClick = { line -> onSeekToLine(line.startTime) },
            )
            return@LyricsTranslationMotion
        }

        LyricsPanel(
            lines = remember(lyrics.orEmpty()) { lyrics.orEmpty().withSyntheticWords() },
            subLines = lyricsTranslation.subLines,
            trackKey = song.videoId,
            playhead = lyricsPlayhead,
            looking = !lyricsUnavailable,
            isPlaying = isPlaying && position.advancing,
            active = visible,
            onSeekToLine = onSeekToLine,
            controlsOpen = panels.lyricsControlsOpen,
            onRevealControls = { panels.lyricsControlsOpen = true },
            onHideControls = { panels.lyricsControlsOpen = false },
            translationProgress = particleProgress,
            onScrollingChange = { panels.lyricsScrolling = it },
            canPick = canPick,
            picking = lyricPicker.picking,
            picked = lyricPicker.picks,
            onPickLine = lyricPicker.pick,
            onTogglePick = lyricPicker.toggle,
            discsFloatOver = true,
            modifier = Modifier.fillMaxSize(),
        )
    }

    // Floated over the foot of the lyrics rather than placed in
    // the controls below them. In the controls it was a row of
    // layout like any other, and the bottom block is measured at
    // its natural height — so the button's 34dp came straight
    // off the panel above it and the lyrics lost a line. Drawn
    // here it costs the panel nothing and still reads as sitting
    // on top of the half player, because that is where it is.
    //
    // Arrives and leaves on the controls' own fade: the panel is
    // for reading, and a control parked over the words when
    // nobody asked for the controls is one more thing between
    // the reader and them.
    val translateShown = visible && panels.lyricsControlsOpen
    val translateFade by animateFloatAsState(
        targetValue = if (translateShown) 1f else 0f,
        animationSpec = tween(if (translateShown) 220 else 160),
        label = "translateFade",
    )
    // Whether the toggles are composed at all, through derived state: read as
    // a value, the fade recomposed this whole pane on every frame of it, and
    // the controls fade every time they stand down or come back. The alpha is
    // read in the layers below, in draw.
    val translateDrawn by remember { derivedStateOf { translateFade > 0.01f } }
    if (translateDrawn && !lyricPicker.picking) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .graphicsLayer { alpha = translateFade },
        ) {
            RomanizationToggleButton(
                state = lyricsTranslation.romanizationState,
                showingRomanization = lyricsTranslation.showingRomanization,
                enabled = translateShown && !lyrics.isNullOrEmpty(),
                onClick = lyricsTranslation.toggleRomanization,
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .graphicsLayer { alpha = translateFade },
        ) {
            TranslationToggleButton(
                state = lyricsTranslation.translationState,
                showingTranslation = lyricsTranslation.showingTranslation,
                // Not tappable on the way out: a disc at 20%
                // opacity is on its way to gone, not a target.
                enabled = translateShown && !lyrics.isNullOrEmpty(),
                onClick = lyricsTranslation.toggleTranslation,
            )
        }
    }
    // The bar arrives and leaves without a transition of its own:
    // it is an instruction over the words, and one that has to
    // be legible the instant it is on. Anything that animated
    // would be over the reader's first pick anyway.
    //
    // Only while the panel it belongs to is open: the pick is cancelled
    // once the panel closes, and this keeps the bar off the sleeve for the
    // frame that takes. Asked of the panel rather than of [visible], which
    // also waits on the collapse, so the bar can never hide while a pick
    // is still live.
    if (panels.lyricsOpen && lyricPicker.picking) {
        LyricsPickBar(
            shareEnabled = lyricPicker.picks.isNotEmpty() &&
                !lyricPicker.overBudget,
            onCancel = lyricPicker.cancel,
            onShare = lyricPicker.share,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/**
 * The queue panel of the portrait player.
 *
 * Kept composed but off screen while [visible] is false once the player has
 * prewarmed it, for the same reason as [PortraitLyricsPane].
 */
@Composable
internal fun PortraitQueuePane(
    visible: Boolean,
    /** The panel's own fade-up after the sleeve has settled. Read in draw. */
    fade: () -> Float,
    panels: PlayerPanelState,
    queue: List<Song>,
    queueIndex: Int,
    autoplayEnabled: Boolean,
    controlsLocked: Boolean,
    onJumpTo: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveInQueue: (Int, Int) -> Unit,
    onClearQueue: () -> Unit,
    onQueueDragActiveChange: (Boolean) -> Unit,
    onOpenSearch: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = HEADER_HEIGHT)
            .offset {
                if (visible) IntOffset.Zero else IntOffset(100_000, 0)
            }
            .graphicsLayer {
                alpha = if (!visible) {
                    0f
                } else if (panels.queueDragging) {
                    ((panels.queueSlide.floatValue - 0.45f) / 0.55f).coerceIn(0f, 1f)
                } else {
                    fade()
                }
                translationY = if (visible) {
                    (1f - panels.queueSlide.floatValue) * 26.dp.toPx()
                } else {
                    0f
                }
            },
    ) {
        InlineQueue(
            queue = queue,
            currentIndex = queueIndex,
            autoplayEnabled = autoplayEnabled,
            controlsLocked = controlsLocked,
            onJumpTo = onJumpTo,
            onRemove = onRemoveFromQueue,
            onMove = onMoveInQueue,
            onClear = onClearQueue,
            onScrollingChange = { panels.queueScrolling = it },
            onDragActiveChange = onQueueDragActiveChange,
            collapsePlayerOnScroll = true,
            onRevealPlayer = { panels.queueControlsOpen = true },
            onHidePlayer = { panels.queueControlsOpen = false },
            onOpenSearch = onOpenSearch,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * The lyrics panel's half player stands down after [LYRICS_CONTROLS_IDLE_MS]
 * left alone, and never while a finger is on the scrubber or the volume bar.
 *
 * A composable of its own so the states it is keyed on are read here: a
 * scrub or a volume drag starting or ending re-keys this effect and recomposes
 * nothing else.
 */
@Composable
internal fun LyricsControlsIdleEffect(
    panels: PlayerPanelState,
    scrub: PlayerScrub,
    volume: PlayerVolume,
) {
    LaunchedEffect(panels.lyricsOpen, panels.lyricsControlsOpen, scrub.scrubbing, volume.dragging) {
        if (panels.lyricsOpen && panels.lyricsControlsOpen && !scrub.scrubbing && !volume.dragging) {
            delay(LYRICS_CONTROLS_IDLE_MS)
            panels.lyricsControlsOpen = false
        }
    }
}
