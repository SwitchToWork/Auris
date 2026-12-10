package com.pebblify.data

import coil3.intercept.Interceptor
import coil3.network.HttpException
import coil3.request.ErrorResult
import coil3.request.ImageResult
import java.util.concurrent.ConcurrentHashMap

/**
 * Falls back to `hqdefault` when the larger cover asked for isn't there.
 *
 * The player and the big headers ask for `maxresdefault` or `sddefault`, which
 * only uploads made at that resolution have. An old or low-bitrate upload answers
 * 404 for both, and its cover went blank in exactly the places it is drawn
 * largest — the black tile with no artwork in it.
 *
 * Ported from BitChord, which had the same fault and solved it the same way: try
 * the size, and on a 404 ask for the one every video has. The 404 is remembered
 * for the process, so a cover that does not exist is not requested again on every
 * recomposition. Anything else — a dropped connection, a 500 — falls back for
 * that one request and leaves the large copy to be tried again later.
 */
class YouTubeThumbnailFallback : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val url = request.data as? String ?: return chain.proceed()
        val fallback = youTubeThumbnailFallback(url) ?: return chain.proceed()
        if (url !in missing) {
            val result = chain.proceed()
            if (result !is ErrorResult) return result
            if ((result.throwable as? HttpException)?.response?.code == 404) missing.add(url)
        }
        return chain.withRequest(request.newBuilder().data(fallback).build()).proceed()
    }

    private companion object {
        val missing: MutableSet<String> = ConcurrentHashMap.newKeySet()
    }
}

/** The renditions an old or low-resolution upload does not have. */
private val UPGRADED_RENDITIONS = setOf("sddefault", "hq720", "maxresdefault")

private val THUMB_NAME = Regex(
    "/(default|mqdefault|hqdefault|sddefault|hq720|maxresdefault)\\.([a-zA-Z0-9]+)",
)

/**
 * [url] naming `hqdefault` instead, or null when it is not one of ours to change.
 *
 * The query string is dropped: it signs the rendition the URL came with, and the
 * bare path serves any of them.
 */
fun youTubeThumbnailFallback(url: String): String? {
    if (!isYouTubeThumbnailHost(url)) return null
    val match = THUMB_NAME.find(url) ?: return null
    if (match.groupValues[1] !in UPGRADED_RENDITIONS) return null
    return (url.substring(0, match.range.first) + "/hqdefault." + match.groupValues[2] +
        url.substring(match.range.last + 1)).substringBefore('?')
}

private fun isYouTubeThumbnailHost(url: String): Boolean {
    val host = url.substringAfter("://", "")
        .ifEmpty { url.substringAfter("//", "") }
        .substringBefore('/')
        .substringBefore(':')
        .substringBefore('?')
        .lowercase()
    return host.endsWith("ytimg.com") || host.endsWith("ggpht.com")
}
