package com.pebblify.ui.player

/**
 * The position the player reports, and nothing else.
 *
 * This is how ArchiveTune does its lyrics, and it is why its timing holds: no rate
 * is estimated, no run is extrapolated, no correction is glided in. The clock
 * cannot run fast or slow because it is not predicting anything — it is repeating
 * the number the player last gave it, advanced only by the time elapsed since that
 * sample, at exactly 1×.
 *
 * Pebblify's own clock and BitChord's both estimate a rate between readings and
 * steer toward it. That is right for a player whose position arrives unevenly, and
 * it is exactly what drifts when the estimate is wrong: a sheet that is correct at
 * the start of a line is a second out by the end of it.
 *
 * The cost is honesty about the sample interval. Between readings the words move
 * at 1× from the last known point, so a position that arrives late lands the words
 * slightly behind and then steps forward. That step is what the other two clocks
 * exist to hide; this one does not hide it.
 */
internal class DirectLyricClock(startMs: Long) : LyricClockEngine {

    private var anchorMs: Double = startMs.toDouble()
    private var sampledAtMs: Double = Double.NaN

    override fun restart() {
        sampledAtMs = Double.NaN
    }

    override fun hold(positionMs: Long, nowMs: Double) {
        anchorMs = positionMs.toDouble()
        sampledAtMs = Double.NaN
    }

    override fun frame(nowMs: Double, reportedMs: Long, sampledAtMs: Double, discontinuity: Long): Long {
        // A new reading is the truth, always. No smoothing, no rate.
        if (reportedMs.toDouble() != anchorMs || this.sampledAtMs.isNaN()) {
            anchorMs = reportedMs.toDouble()
            this.sampledAtMs = if (sampledAtMs.isNaN()) nowMs else sampledAtMs
        }
        val elapsed = if (this.sampledAtMs.isNaN()) 0.0 else (nowMs - this.sampledAtMs).coerceAtLeast(0.0)
        return (anchorMs + elapsed).toLong()
    }
}
