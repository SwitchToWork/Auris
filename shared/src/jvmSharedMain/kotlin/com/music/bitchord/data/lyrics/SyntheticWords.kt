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
fun List<LyricLine>.withSyntheticWords(): List<LyricLine> = map { line ->
    if (line.words.isNotEmpty() || line.isGap) {
        line
    } else {
        val end = line.endMs
        if (end <= line.timeMs) {
            line
        } else {
            line.copy(words = splitEvenly(line.text, line.timeMs, end))
        }
    }
}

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
