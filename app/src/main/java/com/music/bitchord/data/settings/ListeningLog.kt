package com.music.bitchord.data.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * What this device has played, newest first.
 *
 * The You tab needs a history, and the only history the app had was YouTube's —
 * fetched from the account and therefore absent for anyone signed out, which is
 * most people on a first install. This is the local one: written as playback
 * starts, kept on disk, and never sent anywhere.
 *
 * A row holds what the tab draws — title, artist, cover — rather than only an id,
 * because the tab must render before anything has been fetched. The same track
 * played again moves to the front rather than appearing twice.
 */
object ListeningLog {

    private const val FILE = "bitchord_listening_log"
    private const val KEY = "entries"
    private const val LIMIT = 300

    data class Entry(
        val id: String,
        val title: String,
        val artist: String,
        val artwork: String?,
        val atMs: Long,
    )

    private lateinit var prefs: SharedPreferences
    private val _entries = MutableStateFlow<List<Entry>>(emptyList())
    val entries: StateFlow<List<Entry>> = _entries.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        _entries.value = read()
    }

    /** Record a play. Called when a track becomes the one playing. */
    fun record(id: String, title: String, artist: String, artwork: String?) {
        if (id.isBlank()) return
        val next = buildList {
            add(Entry(id, title, artist, artwork, System.currentTimeMillis()))
            addAll(_entries.value.filterNot { it.id == id })
        }.take(LIMIT)
        _entries.value = next
        write(next)
    }

    private fun read(): List<Entry> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Entry(
                    id = o.getString("id"),
                    title = o.optString("title"),
                    artist = o.optString("artist"),
                    artwork = o.optString("artwork").ifBlank { null },
                    atMs = o.optLong("at"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun write(list: List<Entry>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("title", e.title)
                    .put("artist", e.artist)
                    .put("artwork", e.artwork ?: "")
                    .put("at", e.atMs),
            )
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }
}
