package com.pebblify.ui.player

import top.met6.amll.PlaybackTimeInterpolator

/**
 * Apple Music's clock: the reading, carried forward at the display's own rate.
 *
 * This is the clock Apple Music's lyric engine runs on, and the fourth one this
 * app offers. It is not [DirectLyricClock] and it is not [LyricClock] either:
 *
 *  - The reading is the truth, as with the direct clock. Nothing is predicted
 *    from a learned rate, so it cannot run fast or slow over a song.
 *  - But between readings the words are carried forward at 1× on the frame
 *    clock, and a reading that disagrees by a little is closed up gradually
 *    rather than stepped to. The direct clock steps; this one glides. That
 *    glide is what a phone player needs, because its readings arrive about
 *    twice a second and a step twice a second is what reads as a stutter.
 *  - A jump — a seek, or the offset slider being moved — is snapped to at once,
 *    never glided into, which is the difference between a lyric that lands in
 *    the right place after a seek and one that spends a second walking there.
 *
 * The carrying-forward is [PlaybackTimeInterpolator], the same one the Apple
 * Music renderer fills its frames with, so the panel and the renderer agree
 * about where the song is to the millisecond instead of each keeping its own
 * clock and drifting apart by a frame or two.
 */
internal class AppleMusicLyricClock(startMs: Long) : LyricClockEngine {

    private val interpolator = PlaybackTimeInterpolator(startMs)

    /** The last discontinuity seen, so a jump is told from a late reading. */
    private var lastDiscontinuity: Long? = null

    /** A run that has not drawn a frame yet starts from its reading, not a glide. */
    private var fresh = true

    override fun restart() {
        fresh = true
    }

    override fun hold(positionMs: Long, nowMs: Double) {
        interpolator.snapTo(sourceTimeMs = positionMs, frameNanos = nowMs.toFrameNanos())
        lastDiscontinuity = null
        fresh = true
    }

    override fun frame(nowMs: Double, reportedMs: Long, sampledAtMs: Double, discontinuity: Long): Long {
        val frameNanos = nowMs.toFrameNanos()
        // When the reading was taken, not when it was seen. The interpolator
        // carries it forward from there, so a reading that reached us half a
        // second late does not put the words half a second behind.
        val sampleNanos = if (sampledAtMs.isNaN()) 0L else sampledAtMs.toFrameNanos()
        val jumped = lastDiscontinuity != discontinuity
        lastDiscontinuity = discontinuity

        if (fresh || jumped) {
            fresh = false
            // A reset rather than a glide: both a new run and a seek start from
            // the reading itself, carried forward to this frame.
            return interpolator.snapTo(
                sourceTimeMs = reportedMs,
                frameNanos = frameNanos,
                sampleNanos = sampleNanos,
            )
        }
        return interpolator.update(
            sourceTimeMs = reportedMs,
            frameNanos = frameNanos,
            sampleNanos = sampleNanos,
            isPlaying = true,
        )
    }
}

/** The frame clock's milliseconds, as the nanoseconds the interpolator takes. */
private fun Double.toFrameNanos(): Long = (this * 1_000_000.0).toLong()
