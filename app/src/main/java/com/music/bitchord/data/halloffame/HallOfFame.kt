package com.music.bitchord.data.halloffame

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * One person who helped build this.
 *
 * A plain data class, not a JSON object read field by field while drawing. The version
 * this replaces kept members as `JSONObject` and asked them for strings inside the
 * list — every one of those calls was a place the screen could fail, and one did.
 */
data class HofMember(
    /** Stable, unique, never shown. The list is keyed by this and nothing else. */
    val id: String,
    val name: String,
    val handle: String = "",
    val about: String = "",
    /** One line per thing they did. */
    val helped: List<String> = emptyList(),
    val picture: String? = null,
)

/**
 * Everyone who helped, kept on this device.
 *
 * Local first: the list lives in the app's own preferences, so it opens instantly,
 * works offline, and cannot fail because a server was slow. Syncing it between devices
 * is a separate job and is not pretended here.
 */
class HallOfFame(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Never null. An unreadable store falls back to the default rather than throwing. */
    var members by mutableStateOf(read())
        private set

    var admin by mutableStateOf(prefs.getBoolean(KEY_ADMIN, false))
        private set

    private fun read(): List<HofMember> = runCatching {
        val raw = prefs.getString(KEY_LIST, null) ?: return@runCatching default()
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { index ->
            val o = array.optJSONObject(index) ?: return@mapNotNull null
            val name = o.optString("name")
            if (name.isBlank()) return@mapNotNull null
            HofMember(
                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                name = name,
                handle = o.optString("handle"),
                about = o.optString("about"),
                helped = o.optJSONArray("helped")?.let { list ->
                    (0 until list.length()).map { list.optString(it) }.filter { it.isNotBlank() }
                }.orEmpty(),
                picture = o.optString("picture").ifBlank { null },
            )
        }.ifEmpty { default() }
    }.getOrDefault(default())

    private fun default() = listOf(
        HofMember(
            id = "pebblify",
            name = "Pebblify",
            about = "A lossless-first music player for Android.",
            helped = listOf("Built on BitChord, by kushagra"),
        ),
    )

    fun save(list: List<HofMember>) {
        members = list
        runCatching {
            val array = JSONArray()
            list.forEach { m ->
                array.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("name", m.name)
                        .put("handle", m.handle)
                        .put("about", m.about)
                        .put("helped", JSONArray(m.helped))
                        .put("picture", m.picture ?: ""),
                )
            }
            prefs.edit().putString(KEY_LIST, array.toString()).apply()
        }
    }

    fun add(member: HofMember) = save(members + member)

    fun remove(id: String) = save(members.filterNot { it.id == id })

    fun unlock() {
        admin = true
        prefs.edit().putBoolean(KEY_ADMIN, true).apply()
    }

    fun lock() {
        admin = false
        prefs.edit().putBoolean(KEY_ADMIN, false).apply()
    }

    companion object {
        /** The same credentials as the Pebble source this came from. */
        const val ADMIN_USER = "SwitchToMonk"
        const val ADMIN_PASS = "BonkerUnkilBonki"

        fun signIn(user: String, pass: String): Boolean =
            user == ADMIN_USER && pass == ADMIN_PASS

        private const val FILE = "hall_of_fame"
        private const val KEY_LIST = "members"
        private const val KEY_ADMIN = "admin"
    }

}
