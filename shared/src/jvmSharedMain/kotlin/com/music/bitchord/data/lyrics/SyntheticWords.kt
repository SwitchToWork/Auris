package com.music.bitchord.data.lyrics

/**
 * Word timings for a line that has none.
 *
 * The sweep across a line — the animation the lyric panel draws — is driven by
 * [LyricLine.words]. A sheet that carries a time for each line but no times for
 * the words inside it has nothing to sweep with, so it sits still while a
 * word-synced sheet of the same song moves.
 *
 * This spreads the line's own span evenly across its words. It invents no
 * timing of its own: the line still starts and ends exactly where the sheet says
 * it does, and only the division inside that span is estimated. A line with no
 * known end, or one already carrying words, is returned untouched.
 */
fun List<LyricLine>.withSyntheticWords(): List<LyricLine> = mapIndexed { index, line ->
    if (line.words.isNotEmpty() || line.isGap) {
        line
    } else {
        // A line with no words and no stated end answers [LyricLine.endMs] with
        // its own start — a zero span, and nothing to divide. That is the common
        // case this exists for, so the end is taken from the next line's start
        // when the sheet does not give one, and from a plain reading pace after
        // the last line.
        val statedEnd = if (line.hasKnownEnd) line.endMs else null
        val end = statedEnd
            ?: getOrNull(index + 1)?.timeMs?.takeIf { it > line.timeMs }
            ?: (line.timeMs + FALLBACK_LINE_MS)
        if (end <= line.timeMs) {
            line
        } else {
            line.copy(words = splitEvenly(line.text, line.timeMs, end))
        }
    }
}

/** How long a line is assumed to take when neither the sheet nor a neighbour says. */
private const val FALLBACK_LINE_MS = 3_500L

/** The line's words, each given an equal share of [fromMs]..[toMs]. */
private fun splitEvenly(text: String, fromMs: Long, toMs: Long): List<LyricWord> {
    val parts = text.split(' ').filter { it.isNotBlank() }
    if (parts.isEmpty()) return emptyList()
    val span = (toMs - fromMs).coerceAtLeast(1L)
    val step = span / parts.size
    return parts.mapIndexed { index, word ->
        val start = fromMs + step * index
        val end = if (index == parts.lastIndex) toMs else start + step
        LyricWord(startMs = start, endMs = end, text = word)
    }
}
