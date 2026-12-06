/**
 * Convx Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.bitchord.ui.pebble

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import androidx.compose.runtime.remember

/**
 * Pebble's charts.
 *
 * Three shapes, no libraries, no gridlines: a ring, a row of bars, and a line.
 * Every one of them is drawn on the accent and quieted down with the panel
 * colour, because a chart is a sentence about a number and the number is already
 * written above it in type. Axis labels are set in Compose text under the canvas
 * rather than drawn into it, so they use the same face, size and colour as the
 * rest of the page.
 */

/**
 * The ring — a percentage as an arc.
 *
 * Drawn from the top, clockwise, with a round cap so the end of the arc reads as
 * a measurement rather than as a wedge. [progress] is 0..1 and is animated, so a
 * page that starts at zero and fills reads as a value arriving rather than as a
 * value that was always there.
 */
@Composable
fun PebbleRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    thickness: Dp = 12.dp,
    color: Color = pebble.accent,
    track: Color = pebble.hair,
    animate: Boolean = true,
    content: @Composable (() -> Unit)? = null,
) {
    val target = progress.coerceIn(0f, 1f)
    val shown by animateFloatAsState(if (animate) target else target, tween(700), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = thickness.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (shown > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * shown,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        content?.invoke()
    }
}

/**
 * A row of bars, one per bucket.
 *
 * Bars are square-shouldered at the bottom and rounded at the top, sitting on a
 * shared baseline, and the chosen one is the accent while the rest are quiet.
 * A bucket with no reading is drawn as an empty track rather than as a zero-height
 * bar, so "we did not measure this hour" and "nothing happened this hour" are not
 * the same picture.
 */
@Composable
fun PebbleBars(
    values: List<Float>,
    modifier: Modifier = Modifier,
    height: Dp = 110.dp,
    labels: List<String>? = null,
    selected: Int? = null,
    color: Color = pebble.accent,
    quiet: Color = pebble.hair,
    empty: Set<Int> = emptySet(),
) {
    val pal = pebble
    Column(modifier.fillMaxWidth()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height),
        ) {
            if (values.isEmpty()) return@Canvas
            val count = values.size
            val slot = size.width / count
            val barWidth = min(slot * 0.62f, slot - 4.dp.toPx())
            val radius = CornerRadius(barWidth / 2.4f, barWidth / 2.4f)
            val peak = max(values.maxOrNull() ?: 0f, 0.0001f)
            values.forEachIndexed { index, value ->
                val left = slot * index + (slot - barWidth) / 2f
                val filled = value / peak
                val barHeight = max(size.height * filled, if (index in empty) 0f else 3.dp.toPx())
                if (index in empty) {
                    drawRoundRect(
                        color = quiet.copy(alpha = 0.45f),
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = radius,
                    )
                } else {
                    drawRoundRect(
                        color = if (selected == null || selected == index) color else quiet,
                        topLeft = Offset(left, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = radius,
                    )
                }
            }
        }
        if (labels != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                labels.forEach { label ->
                    Text(label, style = PebbleType.caption, color = pal.muted)
                }
            }
        }
    }
}

/**
 * A line over its own fill.
 *
 * The area under the line is a fade of the line's own colour, which is what makes
 * a sparkline read as a volume rather than as a squiggle. [marker] puts a dot on
 * the last reading — the "now" of a live chart — and [guides] draws dashed rules
 * at given fractions with no labels, since the label belongs to the caller.
 */
@Composable
fun PebbleLine(
    values: List<Float>,
    modifier: Modifier = Modifier,
    height: Dp = 120.dp,
    color: Color = pebble.accent,
    marker: Boolean = true,
    guides: List<Float> = emptyList(),
) {
    val pal = pebble
    // One brush per colour, built in composition — a draw lambda cannot call
    // remember, and a gradient is an allocation.
    val areaBrush = remember(color) {
        Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), color.copy(alpha = 0.02f)))
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height),
    ) {
        if (values.size < 2) return@Canvas
        val low = values.min()
        val high = values.max()
        val span = max(high - low, 0.0001f)
        val stepX = size.width / (values.size - 1)
        fun y(v: Float) = size.height - ((v - low) / span) * size.height * 0.92f - size.height * 0.04f

        guides.forEach { at ->
            val gy = size.height - at * size.height
            drawLine(
                color = pal.muted.copy(alpha = 0.55f),
                start = Offset(0f, gy),
                end = Offset(size.width, gy),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val line = Path()
        val area = Path()
        values.forEachIndexed { index, value ->
            val x = stepX * index
            val py = y(value)
            if (index == 0) {
                line.moveTo(x, py)
                area.moveTo(x, size.height)
                area.lineTo(x, py)
            } else {
                line.lineTo(x, py)
                area.lineTo(x, py)
            }
        }
        area.lineTo(size.width, size.height)
        area.close()
        drawPath(path = area, brush = areaBrush)
        drawPath(path = line, color = color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        if (marker) {
            val last = Offset(size.width, y(values.last()))
            drawCircle(color = color.copy(alpha = 0.20f), radius = 8.dp.toPx(), center = last)
            drawCircle(color = color, radius = 4.dp.toPx(), center = last)
        }
    }
}

/**
 * A meter: one value against a whole, as a pill.
 *
 * The track is the hairline colour and the fill is the accent, both fully round,
 * so a row of meters at different values reads as a row of the same instrument at
 * different readings. This is what a volume, a quality or a progress bar is.
 */
@Composable
fun PebbleMeter(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    color: Color = pebble.accent,
    track: Color = pebble.hair,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(track),
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxSize()
                .clip(RoundedCornerShape(height / 2))
                .background(color),
        )
    }
}

/**
 * Several values sharing one bar — a day split between screen-on, awake and asleep.
 *
 * Segments are drawn in order with a hairline of the card colour between them, so
 * two adjacent segments of similar colour still read as two. A zero-width segment
 * draws nothing at all rather than a sliver.
 */
@Composable
fun PebbleStackedBar(
    segments: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    gap: Dp = 3.dp,
) {
    val pal = pebble
    val total = segments.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(0.0001f)
    Row(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(pal.hair),
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        segments.forEach { (value, color) ->
            val share = (value / total).coerceIn(0f, 1f)
            if (share <= 0f) return@forEach
            Box(
                Modifier
                    .weight(share)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(height / 2))
                    .background(color),
            )
        }
    }
}

/** A dot and a name — a chart's legend, set the way Pebble sets it: small, muted, in a row. */
@Composable
fun PebbleLegend(items: List<Pair<Color, String>>, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items.forEach { (color, label) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color),
                )
                Text(
                    text = label,
                    style = PebbleType.caption,
                    color = pebble.muted,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}
