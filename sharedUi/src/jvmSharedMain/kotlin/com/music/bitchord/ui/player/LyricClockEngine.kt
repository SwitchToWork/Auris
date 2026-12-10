package com.music.bitchord.ui.player

/**
 * What the lyric panel asks of a clock, whichever clock it is given.
 *
 * Two exist. [LyricClock] is Pebblify's: it infers whether the song is moving
 * from the readings themselves. [BitChordLyricClock] is the one this app is
 * forked from: it is told, on every reading, whether the transport is playing,
 * and knows the difference between a resume and a seek.
 *
 * They are kept side by side rather than replaced, because which one reads better
 * depends on the sheet and on the recording — a constant offset suits one, a
 * clock that knows about pauses suits another. The setting picks.
 */
internal interface LyricClockEngine {
    /** Forget the run; the next frame anchors afresh. */
    fun restart()

    /** Playback is standing still at [positionMs], as of [nowMs]. */
    fun hold(positionMs: Long, nowMs: Double)

    /** Where the lyrics should be drawn at [nowMs]. */
    fun frame(nowMs: Double, reportedMs: Long, sampledAtMs: Double, discontinuity: Long): Long
}
