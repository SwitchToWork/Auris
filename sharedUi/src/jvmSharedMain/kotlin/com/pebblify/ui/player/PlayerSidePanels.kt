package com.pebblify.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.data.lyrics.LyricLine
import com.pebblify.data.lyrics.LyricsSource
import com.pebblify.data.model.Song
import com.pebblify.playback.PlaybackPosition
import com.pebblify.sharedui.resources.*
import com.pebblify.ui.LyricsProviderState
import com.pebblify.ui.haptics.rememberHaptics
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import com.pebblify.data.lyrics.withSyntheticWords

// The player's lyrics and queue, standing on their own outside it: what a
// window shows in a column beside the page, the way Apple Music's sidebar
// does, while the player itself stays closed. The same pieces the landscape
// player lays out in its right-hand pane, so a line lights, a row drags and a
// translation arrives exactly as they do in there.

/**
 * The lyric sheet with its provider line and its romanization and translation
 * toggles — the landscape player's lyrics pane, without the player around it.
 *
 * [position] is read only by the panel itself, for the same reason the player
 * passes it down as an object: a tick recomposes the lines, not this.
 */
@Composable
fun LyricsSidePanel(
    song: Song,
    isPlaying: Boolean,
    position: PlaybackPosition,
    lyrics: List<LyricLine>?,
    lyricsSource: LyricsSource?,
    lyricsProviderStates: Map<LyricsSource, LyricsProviderState>,
    onSelectLyricsProvider: (LyricsSource) -> Unit,
    lyricsUnavailable: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val lyricsOffsetMs by PlayerSettings.lyricsOffsetMs.collectAsStateWithLifecycle()
    // A sheet with word timings needs no lead; a line-synced one gets ArchiveTune's
    // 300ms so the line turns just before the singer starts.
    val lineSynced = remember(lyrics) { lyrics.orEmpty().none { it.words.isNotEmpty() } }

    // The sheet's own clock, scaled to the audio's.
    //
    // A slowed remix plays the same song slower, and a sheet timed against the studio
    // release therefore drifts further out every second. Scaling is the only thing
    // that corrects a rate; an offset corrects a shift.
    // The hand correction multiplies the automatic one, so a sheet that is right on
    // its own is untouched at 1.
    // Only the new engine scales its clock.
    //
    // The old panel keeps the timing it always had. Scaling was added for slowed
    // remixes and it changes when every line appears — on a normal track it should be
    // a no-op, but "should be" is not the same as unchanged, and the old panel is
    // meant to be exactly what it was.
    val appleEngine by PlayerSettings.appleLyrics.collectAsStateWithLifecycle()
    val manualSpeed by PlayerSettings.lyricsSpeed.collectAsStateWithLifecycle()
    val lyricRate = remember(lyrics, song.durationText, manualSpeed, appleEngine) {
        if (!appleEngine) {
            1f
        } else {
            lyricRate(
                audioDurationMs = durationTextMs(song.durationText),
                sheetLastMs = lyrics.orEmpty().lastOrNull()?.timeMs ?: 0L,
            ) * manualSpeed
        }
    }
    val lyricsPlayhead = rememberLyricPlayhead(position, lineSynced = lineSynced, rate = lyricRate)
    val seekToLyric: (Long) -> Unit = { lineTimeMs ->
        onSeek(adjustedLyricsSeekTarget(lineTimeMs, lyricsOffsetMs))
    }
    val lyricsLoadingLines = stringArrayResource(Res.array.lyrics_loading_lines)
    val lyricsLoadingText = remember(song.videoId, lyricsLoadingLines) {
        lyricsLoadingLines.randomOrNull().orEmpty()
    }
    val lyricsTranslation = rememberLyricsTranslation(
        trackId = song.videoId,
        lyrics = lyrics,
        lyricsSource = lyricsSource,
        lyricsUnavailable = lyricsUnavailable,
        loadingText = lyricsLoadingText,
        haptics = haptics,
    )
    // The provider drawer frosts this column, not the page beside it.
    val haze = remember { HazeState() }
    var showLyricsProviders by remember { mutableStateOf(false) }

    Box(modifier) {
        Box(Modifier.fillMaxSize().hazeSource(haze)) {
            LandscapeLyricsPane(
                hasLyrics = lyricsTranslation.displayedLyrics.isNotEmpty(),
                placeholder = if (lyricsUnavailable) {
                    stringResource(Res.string.lyrics_not_available)
                } else {
                    lyricsLoadingText
                },
                status = lyricsTranslation.status,
                onStatusClick = { showLyricsProviders = true },
                romanizationToggle = {
                    RomanizationToggleButton(
                        state = lyricsTranslation.romanizationState,
                        showingRomanization = lyricsTranslation.showingRomanization,
                        enabled = !lyrics.isNullOrEmpty(),
                        onClick = lyricsTranslation.toggleRomanization,
                    )
                },
                translationToggle = {
                    TranslationToggleButton(
                        state = lyricsTranslation.translationState,
                        showingTranslation = lyricsTranslation.showingTranslation,
                        enabled = !lyrics.isNullOrEmpty(),
                        onClick = lyricsTranslation.toggleTranslation,
                    )
                },
            ) { panelModifier ->
                LyricsTranslationMotion(
                    trigger = lyricsTranslation.transition,
                    reduceMotion = lyricsTranslation.reduceMotion,
                    modifier = panelModifier,
                ) { particleProgress ->
                    // Controls always open, as in the landscape player: there
                    // is no transport hidden behind these lines for a tap to
                    // bring back.
                    LyricsPanel(
                        lines = remember(lyrics.orEmpty()) { lyrics.orEmpty().withSyntheticWords() },
                        subLines = lyricsTranslation.subLines,
                        trackKey = song.videoId,
                        playhead = lyricsPlayhead,
                        looking = !lyricsUnavailable,
                        isPlaying = isPlaying && position.advancing,
                        onSeekToLine = seekToLyric,
                        controlsOpen = true,
                        onRevealControls = {},
                        onHideControls = {},
                        translationProgress = particleProgress,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        if (showLyricsProviders) {
            LyricsProviderSheet(
                hazeState = haze,
                currentSource = lyricsSource,
                states = lyricsProviderStates,
                onSelect = onSelectLyricsProvider,
                onDismiss = { showLyricsProviders = false },
            )
        }
    }
}

/** The live queue — the player's own, rows, drag and all — without the player. */
@Composable
fun QueueSidePanel(
    queue: List<Song>,
    queueIndex: Int,
    autoplayEnabled: Boolean,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InlineQueue(
        queue = queue,
        currentIndex = queueIndex,
        autoplayEnabled = autoplayEnabled,
        controlsLocked = rememberControlsLocked(),
        onJumpTo = onJumpTo,
        onRemove = onRemove,
        onMove = onMove,
        onClear = onClear,
        modifier = modifier,
    )
}

/**
 * A duration written as "m:ss" or "h:mm:ss", in milliseconds.
 *
 * The player does not report a duration on the position it publishes, and the row
 * that carried this song does. Zero means unknown, which [lyricRate] treats as "no
 * scaling".
 */
internal fun durationTextMs(text: String?): Long {
    val parts = text?.trim()?.split(':') ?: return 0L
    if (parts.size !in 2..3) return 0L
    val numbers = parts.map { it.toLongOrNull() ?: return 0L }
    return when (numbers.size) {
        2 -> (numbers[0] * 60 + numbers[1]) * 1_000
        else -> (numbers[0] * 3_600 + numbers[1] * 60 + numbers[2]) * 1_000
    }
}
