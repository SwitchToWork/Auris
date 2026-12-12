package com.pebblify.ui.player

import com.pebblify.data.lyrics.LyricLine as OurLine
import com.pebblify.data.lyrics.withSyntheticWords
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
            val spaced = withSeparatingSpaces(line.words.map { it.text })
            line.words.mapIndexed { index, w ->
                val wordStart = w.startMs.coerceIn(start, end)
                val wordEnd = w.endMs.coerceIn(wordStart + MIN_WORD_MS, end)
                AppleWord(startTime = wordStart, endTime = wordEnd, word = spaced[index])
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

/**
 * The words of a line, each carrying the space that follows it.
 *
 * Apple Music's engine splits every word into its letters and the whitespace
 * between them, and its line breaker may only break at one of those spaces. Our
 * sheet stores words and not the gaps between them: a line that came through
 * [withSyntheticWords] is "O", "brown", "skin", and joined back with no
 * separator it lays out as `Obrownskin` — one unbreakable block, wider than the
 * phone, drawn off the right edge and over the words of the line beside it.
 *
 * The space is put back here rather than in the model, so the app's own
 * renderer — which measures each word against the line's own text and already
 * has the spaces in it — is left exactly as it was. A word that already carries
 * whitespace is not given a second one.
 */
private fun withSeparatingSpaces(texts: List<String>): List<String> =
    texts.mapIndexed { index, text ->
        val next = texts.getOrNull(index + 1)
        val needsSpace = index < texts.lastIndex &&
            text.isNotEmpty() && !text.last().isWhitespace() &&
            next != null && next.isNotEmpty() && !next.first().isWhitespace()
        if (needsSpace) "$text " else text
    }
