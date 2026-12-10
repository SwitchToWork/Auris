package com.music.bitchord.ui.player

import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeAlignment
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeLine
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeSyllable
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.lyrics.withSyntheticWords

/**
 * Our lyric sheet, in the shape the karaoke renderer draws.
 *
 * The renderer — the word-by-word fill, the soft glow, the nudge — is
 * `com.mocharealm.accompanist:lyrics-ui`, the same one ArchiveTune builds its
 * lyrics around. It wants syllables with a start and an end each; our model has
 * words, which is the same thing one level up.
 *
 * The one thing that needs care is the lines with no word timings at all. The
 * renderer sweeps between syllable times, so a line with none of them would sit
 * still — [withSyntheticWords] spreads the line's own span across its words
 * first, which invents no timing, only the division inside a span the sheet
 * already states.
 *
 * A line's end is taken from its last syllable. Where a sheet gives no end, the
 * next line's start is used, and a floor keeps a zero-length syllable from
 * making the sweep jump.
 */
internal fun List<LyricLine>.toKaraokeLines(): List<KaraokeLine> {
    val timed = withSyntheticWords()
    return timed.mapIndexedNotNull { index, line ->
        if (line.isGap) {
            null
        } else {
            val start = line.timeMs.toInt()
            val nextStart = timed.getOrNull(index + 1)?.timeMs
            val end = (line.endMs.takeIf { it > line.timeMs }
                ?: nextStart
                ?: (line.timeMs + DEFAULT_LINE_MS))
                .toInt()
                .coerceAtLeast(start + MIN_SYLLABLE_MS)
            KaraokeLine.MainKaraokeLine(
                syllables = line.toSyllables(start, end),
                translation = null,
                alignment = if (line.alignment == com.music.bitchord.data.lyrics.LyricAlignment.End) {
                    KaraokeAlignment.End
                } else {
                    KaraokeAlignment.Start
                },
                start = start,
                end = end,
            )
        }
    }
}

/** The line's words, or the line itself as one syllable when it has none. */
private fun LyricLine.toSyllables(start: Int, end: Int): List<KaraokeSyllable> {
    if (words.isEmpty()) {
        return listOf(KaraokeSyllable(content = text, start = start, end = end, phonetic = null))
    }
    return words.map { word ->
        val wordStart = word.startMs.toInt().coerceIn(start, end)
        val wordEnd = word.endMs.toInt().coerceIn(wordStart + MIN_SYLLABLE_MS, end)
        KaraokeSyllable(content = word.text, start = wordStart, end = wordEnd, phonetic = null)
    }
}

/** Short enough to stay in step with a fast vocal, long enough to be drawn. */
private const val MIN_SYLLABLE_MS = 60

/** What a line is assumed to take when neither the sheet nor a neighbour says. */
private const val DEFAULT_LINE_MS = 3_500L
