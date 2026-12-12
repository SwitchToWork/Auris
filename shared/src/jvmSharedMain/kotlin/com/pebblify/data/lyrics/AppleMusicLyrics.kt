package com.pebblify.data.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Apple Music's own lyric service — the catalogue every other Apple source here
 * is a copy of.
 *
 * The other four Apple sources ([LrcRed], [BiniLyrics], [BetterLyrics],
 * [PaxSenix]) all end up at documents that came out of this service, relayed by
 * a mirror. Asking Apple directly is the same timings without the relay: no
 * mirror to be down, no mirror to have an old copy, and no mirror that has
 * never heard of the track. What it costs is the one thing the mirrors exist to
 * hide — Apple's developer token, which is not issued to apps like this one.
 *
 * That token is scraped from Apple's own web player, exactly as [PaxSenix]
 * already does for its Apple route, and cached for the session. When Apple
 * changes the page the scrape comes back empty and this source is a miss like
 * any other; the mirrors behind it are what cover that.
 *
 * Two endpoints, because Apple has two:
 *
 *  - `/syllable-lyrics` — word-by-word TTML, the format this app draws best.
 *  - `/lyrics` — whole-line TTML, for a track Apple has timed by line only.
 *
 * The syllable one is asked first and only taken if it really carries word
 * timings; a sheet that parses to lines with no words inside them is the
 * line-timed document under a different name, and the second endpoint says so
 * more cheaply than trusting the first.
 */
object AppleMusicLyrics {

    /**
     * The storefront asked for. Matches [PaxSenix]'s search, which is where the
     * id comes from — asking one storefront to name a track and another to
     * time it is how a lookup ends up with no answer from either.
     */
    private const val STOREFRONT = "us"

    private const val SONG = "https://amp-api.music.apple.com/v1/catalog/$STOREFRONT/songs"

    /** `l[lyrics]` asks for the lyrics in a language; unasked, Apple picks. */
    private const val QUERY = "?l%5Blyrics%5D=en-US&extend=ttmlLocalizations"

    suspend fun lyrics(
        title: String,
        artist: String,
        durationMs: Long,
        album: String? = null,
    ): List<LyricLine>? = withContext(Dispatchers.IO) {
        val token = PaxSenix.appleToken() ?: return@withContext null
        val id = PaxSenix.searchAppleTrackId(title, artist, durationMs) ?: return@withContext null
        syllableLyrics(id, token) ?: lineLyrics(id, token)
    }

    /** Word-by-word, and only taken when it really has word timings. */
    private fun syllableLyrics(id: String, token: String): List<LyricLine>? {
        val body = lyricsGetAuthorized("$SONG/$id/syllable-lyrics$QUERY", token) ?: return null
        val ttml = ttmlOf(body) ?: return null
        return TtmlLyrics.parse(ttml).takeIf { lines -> lines.any { it.isWordSynced } }
    }

    /** Whole-line TTML: better a line that lights up in time than nothing. */
    private fun lineLyrics(id: String, token: String): List<LyricLine>? {
        val body = lyricsGetAuthorized("$SONG/$id/lyrics$QUERY", token) ?: return null
        val ttml = ttmlOf(body) ?: return null
        return TtmlLyrics.parse(ttml).takeIf { lines -> lines.any { it.text.isNotBlank() } }
    }

    /**
     * The TTML out of Apple's JSON envelope.
     *
     * The document sits under `data[0].attributes`, in `ttmlLocalizations` when
     * a localization was asked for and `ttml` when it was not — the same
     * document either way, and which field carries it depends on the request
     * as much as on the track.
     */
    private fun ttmlOf(body: String): String? {
        val root = runCatching { lyricsJson.parseToJsonElement(body) }.getOrNull() ?: return null
        val data = (root as? JsonObject)?.get("data") as? JsonArray ?: return null
        val attributes = (data.firstOrNull() as? JsonObject)?.get("attributes") as? JsonObject
            ?: return null
        return TTML_KEYS.asSequence()
            .mapNotNull { key -> (attributes[key] as? JsonPrimitive)?.contentOrNull }
            .firstOrNull { it.contains("<tt", ignoreCase = true) }
    }

    private val TTML_KEYS = listOf("ttmlLocalizations", "ttml", "syllableTTML")
}
