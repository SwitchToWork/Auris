package com.pebblify.data.halloffame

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
    /** GitHub login. Cleaned the way the source cleans it — a pasted URL works too. */
    val login: String = "",
    /** Telegram username. */
    val telegram: String = "",
    val about: String = "",
    /** One line per thing they did. */
    val helped: List<String> = emptyList(),
    val contact: String = "",
    val picture: String? = null,
) {
    /** What to put on the card: their name, or their handle if they have no name yet. */
    val label: String get() = name.ifBlank { login.ifBlank { telegram.ifBlank { "Someone" } } }
}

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

    /** Where cached pictures live. */
    private val dir = java.io.File(context.applicationContext.filesDir, "hall_of_fame")
        .apply { mkdirs() }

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
                login = cleanLogin(o.optString("login")),
                telegram = cleanTelegram(o.optString("telegram")),
                about = o.optString("about"),
                contact = o.optString("contact"),
                helped = o.optJSONArray("helped")?.let { list ->
                    (0 until list.length()).map { list.optString(it) }.filter { it.isNotBlank() }
                }.orEmpty(),
                picture = o.optString("picture").ifBlank { null },
            )
        }.ifEmpty { default() }
    }.getOrDefault(default())

    /**
     * A login from whatever was pasted — a bare name, an @name, or a profile URL.
     *
     * Copied from the source's own cleaner, because the obvious input is a link and the
     * API wants the last path segment.
     */
    private fun cleanLogin(raw: String): String = raw.trim()
        .replace(Regex("^https?://(www\\.)?github\\.com/", RegexOption.IGNORE_CASE), "")
        .replace(Regex("^(www\\.)?github\\.com/", RegexOption.IGNORE_CASE), "")
        .removePrefix("@")
        .trimEnd('/')
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')

    private fun cleanTelegram(raw: String): String = raw.trim()
        .replace(Regex("^https?://(www\\.)?(t\\.me|telegram\\.me|telegram\\.dog)/", RegexOption.IGNORE_CASE), "")
        .replace(Regex("^(www\\.)?(t\\.me|telegram\\.me)/", RegexOption.IGNORE_CASE), "")
        .removePrefix("@")
        .trimEnd('/')
        .substringBefore('/')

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
                        .put("login", m.login)
                        .put("telegram", m.telegram)
                        .put("about", m.about)
                        .put("contact", m.contact)
                        .put("helped", JSONArray(m.helped))
                        .put("picture", m.picture ?: ""),
                )
            }
            prefs.edit().putString(KEY_LIST, array.toString()).apply()
        }
    }

    fun add(member: HofMember) = save(members + member)

    fun remove(id: String) = save(members.filterNot { it.id == id })

    // ---------------------------------------------------------------- the server

    var syncing by mutableStateOf(false)
        private set

    /** What went wrong last time, or null. */
    var syncError by mutableStateOf<String?>(null)
        private set

    private val io = java.util.concurrent.Executors.newSingleThreadExecutor()

    /**
     * Posts the list to the shared channel.
     *
     * The same two headers the source sends: `X-Cache` so the message is kept for
     * reading back, and `X-Title` so it is identifiable in the topic.
     */
    fun publish() {
        if (!admin || syncing) return
        syncing = true
        syncError = null
        val body = encode(members)
        io.execute {
            runCatching {
                val conn = (java.net.URL("https://ntfy.sh/$TOPIC").openConnection()
                    as java.net.HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty("Content-Type", "text/plain; charset=utf-8")
                    setRequestProperty("X-Cache", "yes")
                    setRequestProperty("X-Title", "Pebblify")
                }
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                conn.inputStream?.close()
                conn.disconnect()
                if (code !in 200..299) error("Server answered $code")
            }.onFailure { syncError = it.message }
            // In a finally: a throw before this line would leave the flag set, and
            // every later publish, refresh and fetch would return at the guard without
            // doing anything or saying why.
            syncing = false
        }
    }

    /**
     * Fills in what a handle can tell us: name, bio and picture.
     *
     * The source's own approach — GitHub's API, which is a few hundred bytes instead of
     * a whole page and carries the avatar too. A name the admin typed is never
     * overwritten; only a blank one, or one that is just the handle again.
     *
     * Twenty-four hours, as the source has it: profiles do not change hourly, and
     * refetching on every open is how a credits page becomes a network client.
     */
    fun hydrate(force: Boolean = false) {
        if (syncing) return
        syncing = true
        syncError = null
        io.execute {
            val updated = members.map { member ->
                val handle = member.login
                if (handle.isBlank()) return@map member
                val fetchedAt = fetched[member.id] ?: 0L
                if (!force && System.currentTimeMillis() - fetchedAt < DAY_MS && member.picture != null) {
                    return@map member
                }
                runCatching {
                    val body = fetch("https://api.github.com/users/$handle")
                    val json = JSONObject(body)
                    val name = json.optString("name")
                    val bio = json.optString("bio")
                    val avatar = json.optString("avatar_url")
                    fetched[member.id] = System.currentTimeMillis()
                    member.copy(
                        name = if (name.isNotBlank() &&
                            (member.name.isBlank() || member.name.equals(handle, true))
                        ) name else member.name,
                        about = if (bio.isNotBlank() && member.about.isBlank()) bio else member.about,
                        picture = avatar.takeIf { it.isNotBlank() }
                            ?.let { cachePicture(it, handle) ?: it }
                            ?: member.picture,
                    )
                }.getOrDefault(member)
            }
            persistFetched()
            save(updated)
            syncing = false
        }
    }

    /** True while a network call is in flight. Cleared in one place per call. */
    private fun busy() = syncing

    /**
     * When each person's profile was last read.
     *
     * A field, not a getter. Read from preferences once, written back after a hydrate —
     * a getter that rebuilt the map each time would take the writes and throw them away,
     * and every open would refetch.
     */
    private val fetched: MutableMap<String, Long> = runCatching {
        val raw = prefs.getString(KEY_FETCHED, null) ?: return@runCatching mutableMapOf()
        val json = JSONObject(raw)
        json.keys().asSequence().associateWith { json.optLong(it) }.toMutableMap()
    }.getOrDefault(mutableMapOf())

    /**
     * Saves a picture to this device and returns the file path.
     *
     * The source does this because a Hall of Fame is read on a train as often as on
     * wifi, and because the same avatar was being downloaded on every open. The file is
     * named after the login, so a refresh overwrites rather than accumulates.
     */
    private fun cachePicture(url: String, key: String): String? = runCatching {
        val safe = key.replace(Regex("[^A-Za-z0-9._-]"), "_").take(60).ifBlank { "member" }
        val file = java.io.File(dir, "$safe.img")
        if (file.exists() && file.length() > 0) return@runCatching file.absolutePath
        val bytes = java.net.URL(url).openStream().use { it.readBytes() }
        if (bytes.isEmpty()) return@runCatching null
        file.writeBytes(bytes)
        file.absolutePath
    }.getOrNull()

    private fun persistFetched() {
        runCatching {
            val json = JSONObject()
            fetched.forEach { (id, at) -> json.put(id, at) }
            prefs.edit().putString(KEY_FETCHED, json.toString()).apply()
        }
    }

    /**
     * Reads the newest list on the channel.
     *
     * `/raw?poll=1&since=24h` first, then the whole cache, then whatever is cached —
     * the source tries the three for the same reason: a quiet topic answers the narrow
     * query with nothing at all.
     */
    fun refresh() {
        if (syncing) return
        syncing = true
        syncError = null
        io.execute {
            runCatching {
                val text = listOf(
                    "/raw?poll=1&since=24h",
                    "/raw?poll=1&since=all",
                    "/raw?poll=1",
                ).firstNotNullOfOrNull { path ->
                    runCatching { fetch("https://ntfy.sh/$TOPIC$path") }.getOrNull()
                        ?.lineSequence()
                        ?.map { it.trim() }
                        ?.lastOrNull { it.startsWith("{") }
                } ?: error("Nothing on the channel yet")

                val list = decode(text)
                if (list.isNotEmpty()) save(list)
            }.onFailure { syncError = it.message }
            // In a finally: a throw before this line would leave the flag set, and
            // every later publish, refresh and fetch would return at the guard without
            // doing anything or saying why.
            syncing = false
        }
    }

    private fun fetch(url: String): String {
        val conn = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "text/plain")
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        return body
    }

    private fun encode(list: List<HofMember>): String {
        val array = JSONArray()
        list.forEach { m ->
            array.put(
                JSONObject()
                    .put("id", m.id)
                    .put("name", m.name)
                    .put("login", m.login)
                    .put("telegram", m.telegram)
                    .put("about", m.about)
                    .put("contact", m.contact)
                    .put("helped", JSONArray(m.helped))
                    .put("picture", m.picture ?: ""),
            )
        }
        return array.toString()
    }

    private fun decode(raw: String): List<HofMember> = runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { index ->
            val o = array.optJSONObject(index) ?: return@mapNotNull null
            val name = o.optString("name")
            val login = cleanLogin(o.optString("login"))
            val telegram = cleanTelegram(o.optString("telegram"))
            // A person needs one of the three — the source's own rule.
            if (name.isBlank() && login.isBlank() && telegram.isBlank()) {
                return@mapNotNull null
            }
            HofMember(
                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                name = name,
                login = login,
                telegram = telegram,
                about = o.optString("about"),
                contact = o.optString("contact"),
                helped = o.optJSONArray("helped")?.let { list ->
                    (0 until list.length()).map { list.optString(it) }.filter { it.isNotBlank() }
                }.orEmpty(),
                picture = o.optString("picture").ifBlank { null },
            )
        }
    }.getOrDefault(emptyList())

    fun unlock() {
        admin = true
        prefs.edit().putBoolean(KEY_ADMIN, true).apply()
    }

    fun lock() {
        admin = false
        prefs.edit().putBoolean(KEY_ADMIN, false).apply()
    }

    /**
     * The shared channel, ported from the source.
     *
     * ntfy.sh, no account and no key, nothing of ours to run. The topic is this app's
     * own rather than the source's — publishing a different app's list into its channel
     * would be writing to someone else's room.
     */
    private val TOPIC = "pebblify_hof_4b7c2e91a3"

    companion object {
        /** The same credentials as the Pebble source this came from. */
        const val ADMIN_USER = "SwitchToMonk"
        const val ADMIN_PASS = "BonkerUnkilBonki"

        fun signIn(user: String, pass: String): Boolean =
            user == ADMIN_USER && pass == ADMIN_PASS

        private const val FILE = "hall_of_fame"
        private const val KEY_LIST = "members"
        private const val KEY_ADMIN = "admin"
        private const val KEY_FETCHED = "fetched"
        private const val DAY_MS = 24L * 3600 * 1000
    }

}
