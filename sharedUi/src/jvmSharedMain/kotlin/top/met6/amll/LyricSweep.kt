package top.met6.amll

import kotlin.math.abs

internal data class LyricSweepEdge(val offsetMs: Double = 0.0, val radiusMs: Double = 0.0) {
    fun correction(distance: Double): Double {
        val remaining = radiusMs - abs(distance)
        return if (remaining > 0) remaining * remaining / (4 * radiusMs) else 0.0
    }
}

internal data class LyricSweepHandoff(
    val start: LyricSweepEdge = LyricSweepEdge(),
    val end: LyricSweepEdge = LyricSweepEdge(),
) {
    fun progress(word: LyricWord, timeMs: Long): Float {
        val duration = word.endTime - word.startTime + end.offsetMs - start.offsetMs
        if (duration <= 0) return wordProgress(word, timeMs)
        val elapsed = (timeMs - word.startTime) - start.offsetMs
        return ((elapsed.coerceIn(0.0, duration) + start.correction(elapsed) -
            end.correction(elapsed - duration)) / duration).toFloat()
    }
}

internal data class LyricCharacterSweep(
    val start: Double,
    val end: Double,
    val previousStart: Double?,
    val nextEnd: Double?,
) {
    fun phase(timeMs: Long): Float {
        val time = timeMs.toDouble()
        return when {
            time < start && previousStart != null -> ((time - start) / (start - previousStart)).coerceAtLeast(-1.0)
            time > end && nextEnd != null -> (1 + (time - end) / (nextEnd - end)).coerceAtMost(2.0)
            else -> ((time - start) / (end - start)).coerceIn(0.0, 1.0)
        }.toFloat()
    }

    fun maskHead(phase: Float, width: Float, fadeWidth: Float): Float {
        val entry = if (previousStart == null) (1f - 2f * phase).coerceAtLeast(0f) else 0f
        val exit = if (nextEnd == null) (2f * phase - 1f).coerceAtLeast(0f) else 0f
        return phase * width + (exit - entry) * fadeWidth / 2f
    }
}

internal data class LyricChunkSweep(
    val handoffs: List<LyricSweepHandoff>,
    val character: LyricCharacterSweep?,
)

internal fun lyricSweepHandoffs(words: List<LyricWord>): List<LyricSweepHandoff> {
    val handoffs = MutableList(words.size) { LyricSweepHandoff() }
    for (index in 1 until words.size) {
        val earlier = words[index - 1]
        val later = words[index]
        val shorter = minOf(earlier.endTime - earlier.startTime, later.endTime - later.startTime)
        val gap = later.startTime - earlier.endTime
        if (shorter > 0 && abs(gap) <= 80 && gap >= -shorter / 2.0) {
            val radius = minOf(45.0, (shorter + maxOf(0, gap)) / 4.0)
            handoffs[index - 1] = handoffs[index - 1].copy(end = LyricSweepEdge(gap / 2.0, radius))
            handoffs[index] = handoffs[index].copy(start = LyricSweepEdge(-gap / 2.0, radius))
        }
    }
    return handoffs
}

internal fun prepareLyricSweeps(chunks: List<LyricWordChunk>): List<LyricChunkSweep> {
    val sung = chunks.indices.filter { !chunks[it].isSpace }
    val handoffs = lyricSweepHandoffs(sung.flatMap { chunks[it].words })
    val characters = arrayOfNulls<LyricCharacterSweep>(chunks.size)
    val singleCharacters = sung.map { index ->
        chunks[index].words.singleOrNull()?.takeIf {
            isCjkText(it.word) && splitGraphemeClusters(it.word).size == 1
        }
    }
    fun gapAt(position: Int): Long? {
        val left = singleCharacters.getOrNull(position) ?: return null
        val right = singleCharacters.getOrNull(position + 1) ?: return null
        return right.startTime - left.endTime
    }

    var runStart = 0
    fun finishRun(endExclusive: Int) {
        val count = endExclusive - runStart
        if (count < 2) return
        val first = singleCharacters[runStart]!!
        val last = singleCharacters[endExclusive - 1]!!
        val boundaries = DoubleArray(count + 1)
        boundaries[0] = first.startTime.toDouble()
        boundaries[count] = last.endTime.toDouble()
        for (i in 1 until count) {
            val prior = singleCharacters[runStart + i - 1]!!
            boundaries[i] = prior.endTime + gapAt(runStart + i - 1)!! / 2.0
        }
        for (i in 0 until count) {
            characters[sung[runStart + i]] = LyricCharacterSweep(
                boundaries[i], boundaries[i + 1], boundaries.getOrNull(i - 1), boundaries.getOrNull(i + 2),
            )
        }
    }

    for ((position, word) in singleCharacters.withIndex()) {
        if (word == null || word.endTime <= word.startTime) {
            finishRun(position)
            runStart = position + 1
        } else if (position > runStart) {
            val prior = singleCharacters[position - 1]!!
            val gap = word.startTime - prior.endTime
            val shorter = minOf(prior.endTime - prior.startTime, word.endTime - word.startTime)
            val regular = gap <= 80 || listOfNotNull(gapAt(position - 2), gapAt(position))
                .any { abs(it - gap) <= gap / 3 }
            if (!regular || gap > minOf(200, maxOf(80, shorter / 2)) || gap < -minOf(80, shorter / 2)) {
                finishRun(position)
                runStart = position
            }
        }
    }
    finishRun(sung.size)

    var offset = 0
    return chunks.mapIndexed { index, chunk ->
        if (chunk.isSpace) {
            LyricChunkSweep(emptyList(), null)
        } else {
            val next = offset + chunk.words.size
            LyricChunkSweep(handoffs.subList(offset, next), characters[index]).also { offset = next }
        }
    }
}
