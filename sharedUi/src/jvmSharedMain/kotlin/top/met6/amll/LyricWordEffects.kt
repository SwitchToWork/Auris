package top.met6.amll

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sqrt

internal data class EmphasisCharacterMotion(
    val wave: Float,
    val scale: Float,
    val verticalScale: Float,
    val translationYEm: Float,
)

internal fun calculateEmphasisCharacterMotion(
    progress: Float,
    characterIndex: Int,
    characterCount: Int,
    amount: Float,
): EmphasisCharacterMotion {
    val count = characterCount.coerceAtLeast(1)
    val ratio = if (count == 1) 0f else characterIndex.coerceIn(0, count - 1).toFloat() / (count - 1)
    val phase = ((progress.coerceIn(0f, 1f) - ratio * 0.22f) / 0.78f).coerceIn(0f, 1f)
    fun smoothstep(value: Float): Float {
        val x = value.coerceIn(0f, 1f)
        return x * x * x * (x * (x * 6f - 15f) + 10f)
    }
    val wave = smoothstep(phase / 0.38f) * (1f - smoothstep((phase - 0.58f) / 0.42f))
    if (wave <= 0f) return EmphasisCharacterMotion(0f, 1f, 1f, 0f)
    val strength = wave * amount.coerceIn(0f, 1.2f)
    return EmphasisCharacterMotion(wave, 1f + strength * 0.065f, 1f + strength * 0.18f, -strength * 0.035f)
}

/** Spreads the scaled glyphs evenly around the resting word, without changing its measured width. */
internal fun emphasisGlyphOffsets(widths: List<Int>, scales: List<Float>): List<Float> {
    val growth = widths.zip(scales) { width, scale -> width * (scale - 1f) }
    var preceding = -growth.sum() / 2f
    return growth.map { extra ->
        val offset = preceding + extra / 2f
        preceding += extra
        offset
    }
}

internal fun lyricEmphasisAmount(durationMs: Long): Float {
    val ratio = durationMs.coerceAtLeast(1) / 2_000f
    return ((if (ratio > 1f) sqrt(ratio) else ratio.pow(3)) * 0.6f).coerceAtMost(1.2f)
}

internal fun lyricWordLift(words: List<LyricWord>, timeMs: Long): Float {
    val start = words.firstOrNull()?.startTime ?: return 0f
    val duration = (words.last().endTime - start).coerceAtLeast(1_000)
    val progress = ((timeMs - start).toFloat() / duration).coerceIn(0f, 1f)
    return progress * progress * (3f - 2f * progress)
}

internal fun lyricWordGlow(progress: Float, amount: Float): Float {
    if (progress <= 0f || progress >= 1f) return 0f
    return ((1.0 - cos(2.0 * PI * progress)) / 2.0).toFloat() * amount.coerceIn(0.12f, 0.65f)
}

internal data class LyricMaskBand(val opaqueEnd: Float, val clearStart: Float)

/** The band travels over the resting glyph width, with room around it for the expanded glyphs. */
internal fun lyricProgressMaskBand(progress: Float, width: Float, fadeWidth: Float): LyricMaskBand {
    val band = minOf(width * 0.5f, fadeWidth.coerceAtLeast(0f))
    val head = progress.coerceIn(0f, 1f) * (width + band) - band / 2f
    return LyricMaskBand(head - band / 2f, head + band / 2f)
}
