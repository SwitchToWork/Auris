package com.music.bitchord.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.sharedui.resources.*
import com.pebblify.ui.utils.containSheetGestures
import com.pebblify.ui.components.liveMenuFrost
import com.pebblify.ui.components.optimizedHazeEffect
import com.pebblify.ui.haptics.Haptic
import com.pebblify.ui.haptics.rememberHaptics
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import java.util.Locale
import kotlin.math.roundToInt
import com.pebblify.ui.pebble.PebbleType
import com.pebblify.ui.pebble.PebbleDim
import androidx.compose.foundation.layout.Alignment
import androidx.compose.material3.TextButton

private val ControlShape = RoundedCornerShape(22.dp)
private const val StepMs = 100
private const val DismissDragFraction = 0.25f

/** A player drawer for shifting all synced lyrics against the playback clock. */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
internal fun LyricsOffsetSheet(
    hazeState: HazeState,
    onDismiss: () -> Unit,
    /** The track whose offset is being edited; blank edits the shared value. */
    trackId: String = "",
    modifier: Modifier = Modifier,
) {
    val offsetMs by PlayerSettings.lyricsOffsetMs.collectAsStateWithLifecycle()
    // A sheet's timestamps come from whichever source answered, and sources do
    // not agree: one song is half a second behind for its whole length while the
    // next is exact. So the correction is remembered per track — a global offset
    // could only ever fix one song by breaking the rest.
    LaunchedEffect(trackId) { PlayerSettings.loadLyricsOffsetForTrack(trackId) }
    LaunchedEffect(offsetMs, trackId) { PlayerSettings.saveLyricsOffsetForTrack(trackId) }
    val haptics = rememberHaptics()
    // The player's own drawer: its frame, drag, scrim and exit, rather than a
    // hand copy of them (UI 12, stage 6). The description follows the title
    // directly, so no gap.
    PlayerDrawer(
        hazeState = hazeState,
        title = stringResource(Res.string.lyrics_offset),
        onDismiss = onDismiss,
        modifier = modifier,
        titleGap = 0.dp,
    ) {
        Text(
            text = stringResource(Res.string.lyrics_offset_description),
            style = PebbleType.caption,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, top = 3.dp, bottom = 14.dp),
        )

        // How fast the sheet runs, next to how far it is shifted.
        //
        // Two different errors: an offset moves every line by the same amount, and a
        // speed changes how fast they advance. A slowed remix needs the second, and
        // the automatic ratio cannot always tell — a sheet with no length has nothing
        // to measure.
        val speed by PlayerSettings.lyricsSpeed.collectAsStateWithLifecycle()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Lyrics speed",
                style = PebbleType.caption,
                color = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { PlayerSettings.setLyricsSpeed(speed - 0.05f) }) {
                Text("\u2212")
            }
            Text(
                String.format("%.2f\u00d7", speed),
                style = PebbleType.row,
                color = Color.White,
            )
            TextButton(onClick = { PlayerSettings.setLyricsSpeed(speed + 0.05f) }) {
                Text("+")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ControlShape)
                .background(Color.White.copy(alpha = 0.05f))
                .padding(horizontal = PebbleDim.gutter, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = formatOffset(offsetMs),
                style = PebbleType.section.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OffsetButton(
                    label = "−",
                    contentDescription = stringResource(Res.string.decrease_lyrics_offset),
                    enabled = offsetMs > MIN_LYRICS_OFFSET_MS,
                ) {
                    haptics.play(Haptic.Select)
                    PlayerSettings.setLyricsOffsetMs(offsetMs - StepMs)
                }
                ThinSlider(
                    value = offsetToFraction(offsetMs),
                    onValueChange = { PlayerSettings.setLyricsOffsetMs(fractionToOffset(it)) },
                    idleHeight = 6.dp,
                    activeHeight = 10.dp,
                    modifier = Modifier.weight(1f),
                )
                OffsetButton(
                    label = "+",
                    contentDescription = stringResource(Res.string.increase_lyrics_offset),
                    enabled = offsetMs < MAX_LYRICS_OFFSET_MS,
                ) {
                    haptics.play(Haptic.Select)
                    PlayerSettings.setLyricsOffsetMs(offsetMs + StepMs)
                }
            }
        }

        Text(
            text = stringResource(Res.string.lyrics_offset_reset),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = if (offsetMs == 0) 0.35f else 0.8f),
            modifier = Modifier
                .padding(top = 12.dp)
                .clip(CircleShape)
                .clickable(enabled = offsetMs != 0) {
                    haptics.play(Haptic.Tap)
                    PlayerSettings.setLyricsOffsetMs(0)
                }
                .padding(horizontal = PebbleDim.gutter, vertical = 9.dp),
        )
    }
}

@Composable
private fun OffsetButton(
    label: String,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.semantics { this.contentDescription = contentDescription },
    ) {
        Text(
            text = label,
            style = PebbleType.row,
            color = Color.White.copy(alpha = if (enabled) 0.85f else 0.25f),
        )
    }
}

private fun offsetToFraction(offsetMs: Int): Float =
    (offsetMs - MIN_LYRICS_OFFSET_MS).toFloat() /
        (MAX_LYRICS_OFFSET_MS - MIN_LYRICS_OFFSET_MS)

private fun fractionToOffset(fraction: Float): Int {
    val raw = MIN_LYRICS_OFFSET_MS +
        fraction.coerceIn(0f, 1f) *
        (MAX_LYRICS_OFFSET_MS - MIN_LYRICS_OFFSET_MS)
    return (raw / StepMs).roundToInt() * StepMs
}

private fun formatOffset(offsetMs: Int): String = String.format(
    Locale.getDefault(),
    "%+.1f s",
    offsetMs / 1_000f,
)
