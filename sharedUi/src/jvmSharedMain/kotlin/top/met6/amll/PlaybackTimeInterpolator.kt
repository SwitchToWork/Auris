package top.met6.amll

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Reconstructs a display-rate playback clock from a potentially low-frequency
 * media-position source. Fresh source samples remain authoritative; ordinary
 * clock jitter is corrected gradually while seeks snap immediately.
 */
internal class PlaybackTimeInterpolator(initialSourceTimeMs: Long) {
    private var visualTimeMs = initialSourceTimeMs.toDouble()
    private var lastFrameNanos: Long? = null
    private var anchorSourceTimeMs = initialSourceTimeMs.toDouble()
    private var anchorFrameNanos = 0L
    private var observedSourceTimeMs = initialSourceTimeMs
    private var observedSourceFrameNanos = 0L
    private var observedSampleNanos = 0L

    fun update(
        sourceTimeMs: Long,
        frameNanos: Long,
        /**
         * When [sourceTimeMs] was read off the player, on the frame clock's own
         * nanoseconds, or 0 where nobody said.
         *
         * A media position is a value *and* a moment. Handed over without its
         * moment, it is taken as true now, and the words are drawn as the song
         * was one reporting interval ago — half a second behind the voice, and
         * held there, because every new reading is taken the same way. Given
         * the moment, the interpolator carries the reading forward to now and
         * the words sit where the song actually is.
         */
        sampleNanos: Long = 0L,
        isPlaying: Boolean,
        playbackRate: Float = 1f,
    ): Long {
        val rate = playbackRate.takeIf(Float::isFinite)?.coerceAtLeast(0f)?.toDouble() ?: 1.0
        if (!isPlaying || rate == 0.0) {
            reset(sourceTimeMs, frameNanos)
            return sourceTimeMs
        }

        val previousFrameNanos = lastFrameNanos
        if (previousFrameNanos == null) {
            val start = correctedSourceMs(sourceTimeMs, frameNanos, sampleNanos, rate)
            reset(start, frameNanos)
            return start.roundToLong()
        }

        if (sourceTimeMs != observedSourceTimeMs) {
            // How old this reading already was when it reached us, and how far
            // the song moved between this reading and the one before it.
            //
            // Both are only believed while they are plausible. A stamp from a
            // clock other than the frame clock's — or one taken minutes ago on
            // a screen that was left open — is not an age, and reading it as
            // one would throw the words across the line. Outside the window the
            // reading is taken at face value, which is what this did before it
            // was given a stamp at all.
            val intervalMs = if (sampleNanos > 0L && observedSampleNanos > 0L) {
                ((sampleNanos - observedSampleNanos) / 1_000_000.0)
                    .takeIf { it in 0.0..MAX_SAMPLE_AGE_MS }
                    ?: (frameNanos - observedSourceFrameNanos).coerceAtLeast(0L) / 1_000_000.0
            } else {
                (frameNanos - observedSourceFrameNanos).coerceAtLeast(0L) / 1_000_000.0
            }
            val expectedSourceTimeMs = observedSourceTimeMs + intervalMs * rate
            val isDiscontinuity = abs(sourceTimeMs - expectedSourceTimeMs) > SEEK_DISCONTINUITY_MS
            // Where the song is *now*, not where it was when it was read.
            val nowSourceTimeMs = correctedSourceMs(sourceTimeMs, frameNanos, sampleNanos, rate)
            anchorSourceTimeMs = nowSourceTimeMs
            anchorFrameNanos = frameNanos
            observedSourceTimeMs = sourceTimeMs
            observedSourceFrameNanos = frameNanos
            observedSampleNanos = sampleNanos
            if (isDiscontinuity) {
                reset(nowSourceTimeMs, frameNanos)
                return nowSourceTimeMs.roundToLong()
            }
        }

        val rawTimeMs = anchorSourceTimeMs +
            (frameNanos - anchorFrameNanos).coerceAtLeast(0L) / 1_000_000.0 * rate
        val frameDeltaMs = (frameNanos - previousFrameNanos).coerceAtLeast(0L) / 1_000_000.0
        val predictedTimeMs = visualTimeMs + frameDeltaMs * rate
        val errorMs = rawTimeMs - predictedTimeMs
        visualTimeMs = if (abs(errorMs) > SNAP_ERROR_MS) {
            rawTimeMs
        } else {
            val maxCorrectionMs = max(MIN_CORRECTION_MS, frameDeltaMs.coerceAtMost(MAX_CORRECTION_FRAME_MS) * CORRECTION_RATIO)
            predictedTimeMs + errorMs.coerceIn(-maxCorrectionMs, maxCorrectionMs)
        }
        lastFrameNanos = frameNanos
        return visualTimeMs.roundToLong()
    }

    /**
     * Start over from a reading: where the song is now, not where it was when
     * the reading was taken.
     *
     * What a seek and a new run both need — the alternative is gliding into a
     * jump the listener made on purpose, which reads as the words lagging for
     * the half second it takes to catch up.
     */
    fun snapTo(sourceTimeMs: Long, frameNanos: Long, sampleNanos: Long = 0L): Long {
        val start = correctedSourceMs(sourceTimeMs, frameNanos, sampleNanos, 1.0)
        reset(start, frameNanos)
        return start.roundToLong()
    }

    /**
     * The reading, carried forward to [frameNanos] from the moment it was taken.
     *
     * Zero where there is no stamp, where the stamp is from another clock, or
     * where it is older than [MAX_SAMPLE_AGE_MS] — an age that is not plausible
     * is not an age.
     */
    private fun correctedSourceMs(
        sourceTimeMs: Long,
        frameNanos: Long,
        sampleNanos: Long,
        rate: Double,
    ): Double {
        val ageMs = if (sampleNanos > 0L) {
            ((frameNanos - sampleNanos) / 1_000_000.0).takeIf { it in 0.0..MAX_SAMPLE_AGE_MS } ?: 0.0
        } else {
            0.0
        }
        return sourceTimeMs + ageMs * rate
    }

    private fun reset(sourceTimeMs: Long, frameNanos: Long) {
        reset(sourceTimeMs.toDouble(), frameNanos)
    }

    private fun reset(sourceTimeMs: Double, frameNanos: Long) {
        visualTimeMs = sourceTimeMs
        lastFrameNanos = frameNanos
        anchorSourceTimeMs = sourceTimeMs
        anchorFrameNanos = frameNanos
        observedSourceTimeMs = sourceTimeMs.roundToLong()
        observedSourceFrameNanos = frameNanos
        observedSampleNanos = 0L
    }

    private companion object {
        const val SEEK_DISCONTINUITY_MS = 120.0
        const val SNAP_ERROR_MS = 250.0
        const val MAX_CORRECTION_FRAME_MS = 64.0
        const val MIN_CORRECTION_MS = 0.25
        const val CORRECTION_RATIO = 0.25

        /** The oldest a reading may be and still be carried forward from its own stamp. */
        const val MAX_SAMPLE_AGE_MS = 3_000.0
    }
}

@Composable
internal fun rememberInterpolatedPlaybackTime(
    sourceTimeMs: Long,
    isPlaying: Boolean,
    enabled: Boolean,
    playbackRate: Float,
    discontinuityRevision: Long,
    /** When [sourceTimeMs] was read, or 0 where nobody said; see the interpolator. */
    sourceSampledAtNanos: Long = 0L,
): Long {
    var visualTimeMs by remember(discontinuityRevision) { mutableLongStateOf(sourceTimeMs) }
    val latestSourceTimeMs by rememberUpdatedState(sourceTimeMs)
    val latestSampledAtNanos by rememberUpdatedState(sourceSampledAtNanos)

    LaunchedEffect(sourceTimeMs, isPlaying, enabled, playbackRate, discontinuityRevision) {
        if (!enabled || !isPlaying || !playbackRate.isFinite() || playbackRate <= 0f) {
            visualTimeMs = sourceTimeMs
        }
    }
    LaunchedEffect(isPlaying, enabled, playbackRate, discontinuityRevision) {
        if (!enabled || !isPlaying || !playbackRate.isFinite() || playbackRate <= 0f) return@LaunchedEffect
        val interpolator = PlaybackTimeInterpolator(latestSourceTimeMs)
        while (isActive) {
            val frameNanos = withFrameNanos { it }
            val nextTimeMs = interpolator.update(
                sourceTimeMs = latestSourceTimeMs,
                frameNanos = frameNanos,
                sampleNanos = latestSampledAtNanos,
                isPlaying = true,
                playbackRate = playbackRate,
            )
            if (nextTimeMs != visualTimeMs) visualTimeMs = nextTimeMs
        }
    }
    return if (enabled && isPlaying) visualTimeMs else sourceTimeMs
}
