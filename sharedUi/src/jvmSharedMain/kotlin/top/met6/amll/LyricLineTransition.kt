package top.met6.amll

import kotlin.math.exp

/** Staggered render offsets for rows that have already reached their native scroll anchor. */
internal class LyricLineTransition private constructor(
    private val steps: List<Step>,
    private val releaseNanos: Long? = null,
) {
    constructor() : this(emptyList())

    private data class Step(
        val focusIndex: Int,
        val startedNanos: Long,
        val displacement: Float,
        val rapid: Boolean,
    )

    fun append(index: Int, frameNanos: Long, displacement: Float, rapid: Boolean): LyricLineTransition {
        val current = if (releaseNanos == null) steps.filter { frameNanos - it.startedNanos < STEP_NANOS } else emptyList()
        return LyricLineTransition(current + Step(index, frameNanos, displacement, rapid))
    }

    fun reanchor(displacement: Float): LyricLineTransition {
        val last = steps.last()
        return LyricLineTransition(steps.dropLast(1) + last.copy(displacement = last.displacement + displacement))
    }

    fun release(frameNanos: Long): LyricLineTransition = LyricLineTransition(steps, releaseNanos ?: frameNanos)

    fun isFinished(frameNanos: Long): Boolean = releaseNanos?.let { frameNanos - it >= RELEASE_NANOS }
        ?: steps.all { frameNanos - it.startedNanos >= STEP_NANOS }

    fun offset(index: Int, frameNanos: Long): Float {
        val poseNanos = releaseNanos ?: frameNanos
        var result = 0.0
        for (step in steps) {
            val elapsedNanos = (poseNanos - step.startedNanos).coerceAtLeast(0L)
            if (elapsedNanos >= STEP_NANOS) continue
            val rowsAfterFocus = (index - step.focusIndex).coerceAtLeast(0)
            val delay = if (step.displacement > 0) {
                if (step.rapid) (rowsAfterFocus * 0.018).coerceAtMost(0.072)
                else (rowsAfterFocus * 0.055).coerceAtMost(0.22)
            } else 0.0
            val frequency = if (step.rapid) 18.0 else 12.0
            val phase = frequency * (elapsedNanos / 1_000_000_000.0 - delay).coerceAtLeast(0.0)
            result += step.displacement * (1 + phase) * exp(-phase)
        }
        if (releaseNanos != null) {
            val phase = ((frameNanos - releaseNanos).toDouble() / RELEASE_NANOS).coerceIn(0.0, 1.0)
            result *= 1 - phase * phase * (3 - 2 * phase)
        }
        return result.toFloat()
    }

    private companion object {
        const val STEP_NANOS = 1_400_000_000L
        const val RELEASE_NANOS = 160_000_000L
    }
}
