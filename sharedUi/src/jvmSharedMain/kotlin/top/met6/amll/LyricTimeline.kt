package top.met6.amll

import kotlin.math.abs

data class LyricTimeBounds(val startTime: Long, val endTime: Long)

data class LyricTimelineSnapshot(
    val playingIndices: Set<Int>,
    val highlightedIndices: Set<Int>,
    val scrollTargetIndex: Int,
    val isSeeking: Boolean,
)

/** Stateful port of AMLL's overlapping-line playing/highlight timeline. */
class LyricTimeline(
    bounds: List<LyricTimeBounds>,
    lineTransitionLeadMs: Long = 0L,
    holdsAdjacentLines: Boolean = false,
) {
    private val bounds = lyricTransitionBounds(bounds, lineTransitionLeadMs, holdsAdjacentLines)
    private val startOrder = this.bounds.indices.sortedWith(compareBy({ this.bounds[it].startTime }, { it }))
    private val endOrder = this.bounds.indices.sortedWith(compareBy({ this.bounds[it].endTime }, { it }))
    private val playing = linkedSetOf<Int>()
    private val highlighted = linkedSetOf<Int>()
    private var scrollTarget = 0
    private var previousTime: Long? = null
    private var startCursor = 0
    private var endCursor = 0
    private var cachedSnapshot = createSnapshot(isSeeking = false)

    fun sync(timeMs: Long, forceSeek: Boolean = false): LyricTimelineSnapshot {
        val lastTime = previousTime
        val seeking = forceSeek || (lastTime != null && (timeMs < lastTime || abs(timeMs - lastTime) > 1_000))

        if (lastTime == null || seeking) {
            rebuildAt(timeMs)
        } else {
            var addedPlaying: MutableSet<Int>? = null
            var playingChanged = false

            // Normal playback only processes time boundaries crossed since the last tick.
            // No full-list scan and no Set allocation occurs on ordinary render frames.
            while (startCursor < startOrder.size && bounds[startOrder[startCursor]].startTime <= timeMs) {
                val index = startOrder[startCursor++]
                if (bounds[index].endTime > timeMs && playing.add(index)) {
                    if (addedPlaying == null) addedPlaying = linkedSetOf()
                    addedPlaying += index
                    playingChanged = true
                }
            }
            while (endCursor < endOrder.size && bounds[endOrder[endCursor]].endTime <= timeMs) {
                val index = endOrder[endCursor++]
                if (playing.remove(index)) playingChanged = true
            }

            if (playingChanged) {
                reconcileHighlights(addedPlaying.orEmpty())
                scrollTarget = playing.minOrNull() ?: scrollTarget
                cachedSnapshot = createSnapshot(isSeeking = false)
            } else if (cachedSnapshot.isSeeking) {
                cachedSnapshot = cachedSnapshot.copy(isSeeking = false)
            }
        }

        previousTime = timeMs
        if (lastTime == null || seeking) cachedSnapshot = createSnapshot(isSeeking = seeking)
        return cachedSnapshot
    }

    private fun rebuildAt(timeMs: Long) {
        playing.clear()
        bounds.indices.filterTo(playing) { index ->
            timeMs >= bounds[index].startTime && timeMs < bounds[index].endTime
        }
        highlighted.clear()
        highlighted += playing
        // Keep the uppermost singing row anchored on seeks as well as ordinary playback.
        scrollTarget = playing.minOrNull()
            ?: bounds.indexOfFirst { it.startTime >= timeMs }.takeIf { it >= 0 }
            ?: bounds.lastIndex

        startCursor = 0
        while (startCursor < startOrder.size && bounds[startOrder[startCursor]].startTime <= timeMs) startCursor++
        endCursor = 0
        while (endCursor < endOrder.size && bounds[endOrder[endCursor]].endTime <= timeMs) endCursor++
    }

    private fun reconcileHighlights(addedPlaying: Set<Int>) {
        val expiredHighlighted = highlighted.filterTo(linkedSetOf()) { it !in playing }
        if (addedPlaying.isNotEmpty()) highlighted += addedPlaying

        val allHighlightedFinished = expiredHighlighted.isNotEmpty() &&
            expiredHighlighted.size == highlighted.size
        if ((addedPlaying.isNotEmpty() || allHighlightedFinished) && expiredHighlighted.isNotEmpty()) {
            highlighted.removeAll(expiredHighlighted)
        }
    }

    private fun createSnapshot(isSeeking: Boolean) =
        LyricTimelineSnapshot(
            playingIndices = playing.toSet(),
            highlightedIndices = highlighted.toSet(),
            scrollTargetIndex = scrollTarget.coerceIn(0, bounds.lastIndex.coerceAtLeast(0)),
            isSeeking = isSeeking,
        )
}

internal const val LYRIC_INTERLUDE_MINIMUM_GAP_MS = 4_000L

internal fun lyricTransitionBounds(
    bounds: List<LyricTimeBounds>,
    lineTransitionLeadMs: Long,
    holdsAdjacentLines: Boolean,
): List<LyricTimeBounds> {
    val lead = lineTransitionLeadMs.coerceAtLeast(0L)
    if (lead == 0L && !holdsAdjacentLines) return bounds

    var previousEnd = 0L
    val result = ArrayList<LyricTimeBounds>(bounds.size)
    for (bound in bounds) {
        val gap = bound.startTime - previousEnd
        var start = minOf(bound.startTime, maxOf(previousEnd, bound.startTime - lead))
        val previous = result.lastOrNull()
        if (holdsAdjacentLines && gap in 1 until LYRIC_INTERLUDE_MINIMUM_GAP_MS &&
            previous != null && previous.endTime == previousEnd && previous.startTime < previousEnd
        ) {
            start = bound.startTime - minOf(lead, gap / 2L)
            result[result.lastIndex] = previous.copy(endTime = start)
        }
        result += bound.copy(startTime = start)
        previousEnd = maxOf(previousEnd, bound.endTime)
    }
    return result
}

internal fun lyricInterludeGaps(bounds: List<LyricTimeBounds>): List<LyricTimeBounds?> {
    var previousEnd = 0L
    return bounds.map { bound ->
        val gap = if (bound.startTime - previousEnd >= LYRIC_INTERLUDE_MINIMUM_GAP_MS) {
            LyricTimeBounds(previousEnd, bound.startTime)
        } else null
        previousEnd = maxOf(previousEnd, bound.endTime)
        gap
    }
}
