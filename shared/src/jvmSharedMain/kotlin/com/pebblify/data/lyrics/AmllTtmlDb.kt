package com.pebblify.data.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The AMLL TTML archive: Apple's own lyric documents, collected and kept.
 *
 * `amll-ttml-db` is a community repository of TTML files — the same format
 * Apple serves, word by word — filed under the id the track has on each
 * platform, with `am-lyrics/` holding the Apple ones. It exists because Apple's
 * catalogue is not reachable without a token: a file that was saved once is a
 * file any player can fetch, from a plain raw URL, for as long as GitHub serves
 * it.
 *
 * So this is the same timings as [AppleMusicLyrics] with none of its
 * fragility, and it is the one source here that can answer when Apple's token
 * scrape has stopped working — as long as the track is one somebody has already
 * contributed. The id is Apple's, and comes from the same search the other
 * Apple sources use, so nothing is matched twice.
 *
 * A miss is a 404 and costs one request. The repository's own index is
 * deliberately not downloaded: it is 1.6 MB of JSONL covering every platform,
 * which is a lot to parse on a phone for a lookup that a direct hit answers
 * without it. What that costs is the ability to find a file that was filed
 * under a *different* Apple id than the search settled on — rare, and the
 * sources either side of this one cover it.
 */
object AmllTtmlDb {

    private const val BASE = "https://raw.githubusercontent.com/amll-dev/amll-ttml-db/refs/heads/main"

    suspend fun lyrics(
        title: String,
        artist: String,
        durationMs: Long,
    ): List<LyricLine>? = withContext(Dispatchers.IO) {
        val id = PaxSenix.searchAppleTrackId(title, artist, durationMs) ?: return@withContext null
        val ttml = lyricsGet("$BASE/am-lyrics/$id.ttml") ?: return@withContext null
        TtmlLyrics.parse(ttml).takeIf { lines -> lines.any { it.text.isNotBlank() } }
    }
}
