package com.pebblify.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pebblify.data.lyrics.LyricLine
import com.pebblify.ui.pebble.pebble
import kotlinx.coroutines.isActive

/**
 * One line at a time, read off the player every frame.
 *
 * Ported from Echo Music, and the reason its lyrics do not drift is the whole design:
 * there is no clock of this app's own. `positionProvider()` is read inside
 * `withFrameMillis`, so the line that is showing is the line the player says is playing —
 * sixty times a second, with nothing in between that could disagree.
 *
 * Every engine this app tried before this estimated: a clock that ran between readings, a
 * lead added on top, a rate scaling the estimate. Each one drifted by its own small
 * amount, and every fix was an adjustment to the estimate. Echo simply does not estimate.
 *
 * The interface is the other half. One line, large, animating in and out — not a column
 * of six lines scrolling. It is a different way to read lyrics, and on a phone in a
 * moving hand it is the calmer one.
 */
@Composable
internal fun EchoLyrics(
    lines: List<LyricLine>,
    positionProvider: () -> Long,
    modifier: Modifier = Modifier,
) {
    if (lines.isEmpty()) return

    var currentPosition by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (isActive) {
            withFrameMillis { currentPosition = positionProvider() }
        }
    }

    // A straight scan for the last line that has started. No state machine, no
    // interpolation — the same expression Echo uses.
    val currentLine = remember(currentPosition, lines) {
        val index = lines.indexOfLast { it.timeMs <= currentPosition }
        lines.getOrNull(if (index >= 0) index else 0)?.text.orEmpty()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        AnimatedContent(
            targetState = currentLine,
            transitionSpec = {
                (
                    fadeIn(tween(400, easing = FastOutSlowInEasing)) +
                        slideInVertically(
                            spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessLow,
                            ),
                        ) { height -> height / 2 }
                    ).togetherWith(
                    fadeOut(tween(250, easing = FastOutSlowInEasing)) +
                        slideOutVertically(tween(250, easing = FastOutSlowInEasing)) {
                            height -> -height / 2
                        },
                ).using(SizeTransform(clip = false))
            },
            label = "echoLyrics",
        ) { lineText ->
            Text(
                text = lineText,
                color = pebble.ink,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
