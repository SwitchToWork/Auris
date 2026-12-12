package com.pebblify.data

import java.net.HttpURLConnection
import java.net.URL

/** The support channel, as Telegram's own preview page describes it. */
data class TelegramChannel(
    val title: String,
    val photoUrl: String?,
    val members: String?,
)

internal const val TELEGRAM_CHANNEL = "WorkFluentlySupport"
internal const val TELEGRAM_CHANNEL_URL = "https://t.me/$TELEGRAM_CHANNEL"

private val Title = Regex("""<meta property="og:title" content="([^"]+)"""")
private val Photo = Regex("""<meta property="og:image" content="([^"]+)"""")
private val Members = Regex("""tgme_page_extra">([^<]+)<""")

/**
 * Reads the channel's public preview page.
 *
 * Telegram offers no open API for a channel's member count, so the page it serves to a
 * browser is the source — it carries the title, the picture and the member line. Ported
 * from the source this app was modelled on, which does exactly the same thing.
 *
 * A failure returns null and the card falls back to the name and handle, which never
 * need the network. Nothing is cached: the number is only shown when it was just read,
 * because a member count that is a day old is worse than no count.
 */
fun fetchTelegramChannel(): TelegramChannel? = runCatching {
    val conn = (URL(TELEGRAM_CHANNEL_URL).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8_000
        readTimeout = 8_000
        setRequestProperty("Accept-Language", "en")
    }
    val html = conn.inputStream.bufferedReader().use { it.readText() }
    conn.disconnect()
    val title = Title.find(html)?.groupValues?.get(1)?.trim() ?: return@runCatching null
    TelegramChannel(
        title = title,
        photoUrl = Photo.find(html)?.groupValues?.get(1),
        // Telegram's own wording — "1 234 members" — shown as it arrives rather than
        // reformatted into a number this app guessed at.
        members = Members.find(html)?.groupValues?.get(1)?.trim(),
    )
}.getOrNull()
