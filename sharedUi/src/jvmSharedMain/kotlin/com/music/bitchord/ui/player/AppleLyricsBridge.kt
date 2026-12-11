package com.music.bitchord.ui.player

import com.music.bitchord.data.lyrics.LyricLine as OurLine
import com.music.bitchord.data.lyrics.withSyntheticWords
import top.met6.amll.LyricLine as AppleLine
import top.met6.amll.LyricWord as AppleWord

/**
 * Our lyric sheet, in the shape Apple Music's engine draws.
 *
 * The two models say the same things with different names, so the conversion is a
 * rename and nothing more — except for one case that matters.
 *
 * The engine fills each word between its own start and end. A sheet with no word
 * timings has one span for the whole line and nothing inside it, so [withSyntheticWords]
 * spreads the line's own span across its words first. No timing is invented: only the
 * division inside a span the sheet already states.
 *
 * A line's end comes from the next line's start, because the engine needs an end and
 * our model usually does not carry one.
 */
internal fun List<OurLine>.toAppleLines(
    /** The translation strip, when one is showing. Same order, same length. */
    subLines: List<OurLine>? = null,
): List<AppleLine> {
    val timed = withSyntheticWords()
    return timed.mapIndexedNotNull { index, line ->
        if (line.isGap) return@mapIndexedNotNull null
        val start = line.timeMs
        val next = timed.getOrNull(index + 1)?.timeMs
        val end = (line.endMs.takeIf { it > start } ?: next ?: (start + DEFAULT_LINE_MS))
            .coerceAtLeast(start + MIN_LINE_MS)

        val words = if (line.words.isEmpty()) {
            listOf(AppleWord(startTime = start, endTime = end, word = line.text))
        } else {
            line.words.map { w ->
                val wordStart = w.startMs.coerceIn(start, end)
                val wordEnd = w.endMs.coerceIn(wordStart + MIN_WORD_MS, end)
                AppleWord(startTime = wordStart, endTime = wordEnd, word = w.text)
            }
        }

        AppleLine(
            words = words,
            // The engine draws a translation under its own line, so ours goes in
            // rather than being lost with the panel it used to live in.
            translatedLyric = subLines?.getOrNull(index)?.text?.takeIf { it.isNotBlank() }.orEmpty(),
            romanLyric = "",
            startTime = start,
            endTime = end,
            isBG = line.background != null,
            isDuet = false,
        )
    }
}

/** Short enough to follow a fast vocal, long enough to be drawn. */
private const val MIN_WORD_MS = 60L

/** What a line is assumed to take when neither the sheet nor a neighbour says. */
private const val MIN_LINE_MS = 200L
private const val DEFAULT_LINE_MS = 3_500L
