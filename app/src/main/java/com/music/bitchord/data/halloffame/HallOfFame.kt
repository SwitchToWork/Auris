package com.music.bitchord.data.halloffame

import android.app.Application
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/*
 * Hall of Fame: a one-to-one port of PackageMe's (HofSync.java + the Hall of Fame code in app.js).
 *
 * HOW IT WORKS
 *   - The list of people is one small JSON message on a public ntfy.sh topic (no account, no key, no server of ours). The owner posts it;
 *     every device reads the newest message. A device that cannot reach it keeps its cached copy, and a fresh install starts with DEFAULT.
 *   - A member only needs a GitHub username and / or a Telegram username. Their name, bio and picture are fetched from the public pages:
 *     GitHub's API (api.github.com/users/<login>), then github.com og tags; Telegram's t.me/<handle> og tags. Pictures are saved in the
 *     app's own folder (files/hof) and refreshed after 24 hours, or at once with the admin's Refresh.
 *   - HOW TO GET ADMIN ACCESS: open About and tap the version line seven times, then sign in with the code name and password below.
 *     Only the owner needs it. As admin you can Add a person, Edit, Remove and Refresh; every change is published to the topic straight away.
 *   - HOW TO ADD A MEMBER: Hall of Fame > Add a person > GitHub username and / or Telegram username (optional name, what they contributed,
 *     contact and links). Save. Name, picture and about fill themselves in.
 *
 * THINGS TO KNOW (same as PackageMe)
 *   - The login is checked on the phone. The code name and password are compiled into the app, so they keep casual users out of the editor but are
 *     not a secret. And ntfy topics are public: anyone who learns TOPIC could publish a list. Keep TOPIC unlisted. If you ever need real protection, sign the list.
 *   - ntfy.sh keeps messages about 12 hours, so the admin's phone republishes the list when it is more than five hours old (keepAlive).
 *   - ntfy messages are limited to 4 KB, so only the fields people typed are published (not pictures or fetched text).
 */
class HallOfFame(private val app: Application) {
    companion object {
        const val BASE = "https://ntfy.sh/"
        /** The shared channel. Change it (and keep it private) to start a different Hall of Fame. */
        const val TOPIC = "pebble_hof_3e8a51d9c7"
        const val ADMIN_USER = "SwitchToMonk"
        const val ADMIN_PASS = "BonkerUnkilBonki"
        const val UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
        private const val MAX_BYTES = 3900
    }

    private val prefs = app.getSharedPreferences("pebble_hof", Context.MODE_PRIVATE)
    private val main = Handler(Looper.getMainLooper())
    private val dir = File(app.filesDir, "hof").apply { mkdirs() }

    var members by mutableStateOf(listOf<JSONObject>()); private set
    var admin by mutableStateOf(prefs.getBoolean("admin", false)); private set
    var syncing by mutableStateOf(false); private set
    /** Admin-only progress text for publishing ("Sending to the server\u2026"), null when idle. */
    var upload by mutableStateOf<String?>(null); private set
    private var dirty = false
    private var taps = 0; private var tapAt = 0L

    init { members = loadCached() }

    // ------------------------------------------------------------ data
    private fun default(): List<JSONObject> = listOf(JSONObject().put("login", "SwitchToWork").put("name", "").put("helped", "Built Pebble and the PackageMe design language it uses."))

    private fun loadCached(): List<JSONObject> = runCatching {
        val a = JSONArray(prefs.getString("list", null) ?: return@runCatching default())
        (0 until a.length()).map { a.getJSONObject(it) }.ifEmpty { default() }
    }.getOrDefault(default())

    private fun saveList(l: List<JSONObject>) { members = l; prefs.edit().putString("list", JSONArray(l).toString()).apply() }

    fun clean(v: String?): String = (v ?: "").replace(Regex("^https?://(www\\.)?(github\\.com|t\\.me|telegram\\.me)/"), "").removePrefix("@").trimEnd('/').split(Regex("[/?#]"))[0].trim()
    fun key(m: JSONObject) = (clean(m.optString("login")).ifBlank { clean(m.optString("telegram")) }.ifBlank { m.optString("name") }).lowercase()
    fun handle(m: JSONObject) = clean(m.optString("login")).ifBlank { clean(m.optString("telegram")) }

    /** Display name: the real name once fetched, else the handle. */
    fun label(m: JSONObject): String { val n = m.optString("name"); val h = handle(m); return if (n.isNotBlank() && !n.equals(h, true) && !n.equals("@$h", true)) n else if (h.isNotBlank()) "@$h" else "Someone" }
    fun about(m: JSONObject) = m.optString("bio")
    fun contribution(m: JSONObject) = m.optString("helped")

    // ------------------------------------------------------------ admin
    fun versionTap(): String? {
        val now = System.currentTimeMillis()
        if (now - tapAt > 2500) taps = 0
        tapAt = now; taps++
        if (taps < 7) return if (taps >= 4) "${7 - taps} more taps" else null
        taps = 0
        return if (admin) "Admin access is already on" else "login"
    }
    fun signIn(user: String, pass: String): Boolean {
        if (user.trim().equals(ADMIN_USER, true) && pass.trim() == ADMIN_PASS) { admin = true; prefs.edit().putBoolean("admin", true).apply(); return true }
        return false
    }
    fun signOut() { admin = false; prefs.edit().putBoolean("admin", false).apply() }

    // ------------------------------------------------------------ network
    private fun text(url: String, max: Int = 2 * 1024 * 1024): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15000; c.readTimeout = 20000; c.setRequestProperty("User-Agent", UA); c.setRequestProperty("Accept", "text/html,application/json;q=0.9,*/*;q=0.8")
            if (c.responseCode !in 200..299) throw IllegalStateException("HTTP ${c.responseCode}")
            return c.inputStream.use { it.readBytes() }.let { if (it.size > max) it.copyOf(max) else it }.toString(Charsets.UTF_8)
        } finally { c.disconnect() }
    }

    private fun pullOnce(path: String): String {
        val c = URL(BASE + TOPIC + path).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15000; c.readTimeout = 20000; c.setRequestProperty("Accept", "text/plain")
            if (c.responseCode !in 200..299) throw IllegalStateException("Server answered ${c.responseCode}")
            return c.inputStream.bufferedReader().readText()
        } finally { c.disconnect() }
    }

    /** The newest message on the topic, or "" if none. Asks for the last day only (the whole cache is what made it slow), then falls back. */
    private fun pull(): String {
        var body = ""
        for (p in listOf("/raw?poll=1&since=24h", "/raw?poll=1&since=all", "/raw?poll=1")) { if (body.isEmpty()) body = runCatching { pullOnce(p) }.getOrDefault("") }
        var last = ""
        body.split("\n").forEach { l -> val t = l.trim(); if (t.startsWith("{")) last = t }
        return last
    }

    /** Publish the list. [done] gets null on success, or a short reason. Only typed fields travel: pictures and fetched text stay on each phone. */
    fun publish(done: (String?) -> Unit = {}) {
        if (!admin) { done("Admin access is off"); return }
        upload = "Preparing the list\u2026"
        Thread {
            val err = try {
                fun strip(drop: Set<String>) = JSONObject().put("members", JSONArray(members.map { m -> JSONObject().also { o -> m.keys().forEach { k -> if (k !in drop && m.optString(k).isNotEmpty() || (k == "links" && m.has(k))) o.put(k, m.get(k)) } } }))
                var drop = setOf("picLocal", "fetchedAt", "ghAvatar", "tgAvatar")
                var body = strip(drop).toString()
                if (body.toByteArray().size > MAX_BYTES) { drop = drop + "bio"; body = strip(drop).toString() }
                if (body.toByteArray().size > MAX_BYTES) throw IllegalStateException("The list is too long for the channel (4 KB). Remove someone or shorten the text.")
                main.post { upload = "Sending to the server\u2026" }
                val c = URL(BASE + TOPIC).openConnection() as HttpURLConnection
                try {
                    c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 15000; c.readTimeout = 20000
                    c.setRequestProperty("Content-Type", "text/plain; charset=utf-8"); c.setRequestProperty("X-Cache", "yes"); c.setRequestProperty("X-Title", "Pebble")
                    c.outputStream.use { it.write(body.toByteArray()) }
                    if (c.responseCode !in 200..299) throw IllegalStateException("Server answered ${c.responseCode}")
                } finally { c.disconnect() }
                null
            } catch (e: Exception) { e.message ?: "no answer" }
            main.post {
                if (err == null) { dirty = false; prefs.edit().putLong("pushedAt", System.currentTimeMillis()).apply(); upload = "Published to every device" } else upload = "Could not publish: $err"
                main.postDelayed({ upload = null }, if (err == null) 1500 else 3500)
                done(err)
            }
        }.start()
    }

    /** The admin's phone refreshes the topic when it is getting old, because ntfy.sh forgets messages after about 12 hours. */
    fun keepAlive() { if (admin && System.currentTimeMillis() - prefs.getLong("pushedAt", 0) > 5 * 3600_000L) publish() }

    // ------------------------------------------------------------ profiles (the same trick PackageMe uses)
    private fun meta(html: String, prop: String): String {
        val m = Regex("<meta[^>]*?(?:property|name)=[\"']" + Regex.escape(prop) + "[\"'][^>]*?>", RegexOption.IGNORE_CASE).find(html) ?: return ""
        return Regex("content=[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE).find(m.value)?.groupValues?.get(1)?.let { decode(it) } ?: ""
    }
    fun decode(s: String) = s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&#x27;", "'").replace("&lt;", "<").replace("&gt;", ">").replace("&#064;", "@")

    private fun fillGithub(m: JSONObject, login: String): Boolean = try {
        val u = JSONObject(text("https://api.github.com/users/$login", 512 * 1024))
        val name = u.optString("name", ""); val bio = u.optString("bio", ""); val avatar = u.optString("avatar_url", "")
        val cur = m.optString("name", "")
        if (name.isNotEmpty() && (cur.isEmpty() || cur.equals(login, true) || cur.equals("@$login", true))) m.put("name", name)
        if (bio.isNotEmpty() && m.optString("bio").isEmpty()) m.put("bio", bio)
        if (avatar.isNotEmpty()) m.put("ghAvatar", avatar)
        name.isNotEmpty() || avatar.isNotEmpty()
    } catch (e: Exception) { false }

    private fun fill(m: JSONObject, url: String, picKey: String, handle: String) {
        try {
            val html = text(url)
            val title = meta(html, "og:title"); val desc = meta(html, "og:description"); val image = meta(html, "og:image")
            if (title.isNotEmpty()) {
                val nm = title.replace(Regex("\\s*[\u00b7|]\\s*GitHub.*$"), "").replace(Regex("^GitHub\\s*[-\u2013]\\s*"), "").replace(Regex("\\s*[\u00b7|]\\s*Telegram.*$"), "").replace(Regex("^Telegram\\s*[-\u2013:]\\s*(Contact\\s*)?"), "").trim()
                val cur = m.optString("name", "")
                if (nm.isNotEmpty() && (cur.isEmpty() || cur.equals(handle, true) || cur.equals("@$handle", true))) m.put("name", nm)
            }
            if (desc.isNotEmpty() && m.optString("bio").isEmpty()) m.put("bio", desc.replace(Regex("\\s+"), " ").trim())
            if (image.isNotEmpty() && !image.contains("telegram.org/img/")) m.put(picKey, image)
        } catch (e: Exception) { /* the handle may be private or the page unreachable: the row just shows the letter */ }
    }

    private fun small(u: String) = when {
        u.contains("avatars.githubusercontent.com") -> u + (if (u.contains("?")) "&" else "?") + "s=120"
        u.contains("t.me/i/userpic/") -> u.replace("/userpic/320/", "/userpic/160/")
        else -> u
    }

    private fun cachePicture(url: String): String {
        val f = File(dir, "hof-" + Integer.toHexString(url.hashCode()) + (if (url.lowercase().endsWith(".png")) ".png" else ".jpg"))
        if (f.exists() && f.length() > 0) return f.path
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15000; c.readTimeout = 20000; c.setRequestProperty("User-Agent", UA); c.setRequestProperty("Accept", "image/avif,image/webp,image/*,*/*;q=0.8"); c.setRequestProperty("Referer", "https://t.me/")
            if (c.responseCode != 200) throw IllegalStateException("picture refused")
            c.inputStream.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
        } finally { c.disconnect() }
        return f.path
    }

    private fun enrich(m: JSONObject, force: Boolean) {
        try {
            val login = clean(m.optString("login")); val tg = clean(m.optString("telegram"))
            val fetched = m.optLong("fetchedAt", 0)
            val complete = m.optString("name").isNotEmpty() && m.optString("bio").isNotEmpty() && m.optString("picLocal").isNotEmpty() && fetched > 0
            if (!force && complete && System.currentTimeMillis() - fetched < 24 * 3600_000L) return
            if (force) m.put("picLocal", "")
            if (login.isNotEmpty() && !fillGithub(m, login)) fill(m, "https://github.com/$login", "ghAvatar", login)
            if (tg.isNotEmpty()) fill(m, "https://t.me/$tg", "tgAvatar", tg)
            val pic = m.optString("ghAvatar").ifEmpty { m.optString("tgAvatar") }
            if (pic.isNotEmpty() && m.optString("picLocal").isEmpty()) m.put("picLocal", cachePicture(small(pic)))
            val done = m.optString("name").isNotEmpty() && (m.optString("picLocal").isNotEmpty() || m.optString("ghAvatar").isNotEmpty() || m.optString("tgAvatar").isNotEmpty())
            m.put("fetchedAt", if (done) System.currentTimeMillis() else 0)
        } catch (e: Exception) { /* leave the member as it is */ }
    }

    /** The whole refresh in the background: the shared list, then every member's profile and picture at once (four at a time). */
    fun refresh(force: Boolean = false) {
        if (syncing) return
        syncing = true
        Thread {
            try {
                val body = runCatching { pull() }.getOrDefault("")
                val local = members
                val remote = if (body.isNotEmpty() && !(admin && dirty)) runCatching { JSONObject(body).optJSONArray("members") }.getOrNull() else null
                val base = if (remote != null) (0 until remote.length()).map { remote.getJSONObject(it) } else local
                // keep what this phone already fetched (pictures, bios) for people who are still in the list
                val cached = local.associateBy { key(it) }
                val list = base.map { b ->
                    val m = JSONObject(b.toString())
                    cached[key(m)]?.let { c -> listOf("picLocal", "fetchedAt", "ghAvatar", "tgAvatar", "bio", "name").forEach { k -> if (m.optString(k).isEmpty() && c.optString(k).isNotEmpty()) m.put(k, c.get(k)) } }
                    m
                }
                val pool = Executors.newFixedThreadPool(4)
                try { list.map { m -> pool.submit { enrich(m, force) } }.forEach { runCatching { it.get(25, TimeUnit.SECONDS) } } } finally { pool.shutdownNow() }
                main.post { saveList(list); syncing = false }
            } catch (e: Exception) { main.post { syncing = false } }
        }.start()
    }

    // ------------------------------------------------------------ admin edits
    fun upsert(old: JSONObject?, m: JSONObject) {
        val l = members.toMutableList()
        val i = if (old != null) l.indexOfFirst { key(it) == key(old) } else -1
        if (i >= 0) l[i] = m else l.add(m)
        dirty = true; saveList(l); publish { refresh(false) }
    }
    fun remove(m: JSONObject) { dirty = true; saveList(members.filter { key(it) != key(m) }); publish() }
}
