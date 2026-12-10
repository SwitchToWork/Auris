package com.music.bitchord.data.backup

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * A whole-app backup: every preference file the app keeps, as one JSON document.
 *
 * The stores are not enumerated one by one — playlists, favourites, podcasts,
 * flow, listening progress, downloads, onboarding, settings — because a list like
 * that goes stale the moment somebody adds a store. Every preference file the app
 * owns is read generically, with its keys and their types, and written back the
 * same way. A store added tomorrow is backed up without this file changing.
 *
 * Credentials are deliberately left out. An export is a file the listener can
 * copy anywhere, and an account cookie in a plaintext JSON on a shared drive is a
 * worse problem than a restore that asks them to sign in again.
 */
object AppBackup {

    /** Bumped when the shape of the document changes. */
    private const val VERSION = 1

    /** Never exported: the stores that hold credentials. */
    private val EXCLUDED = setOf("bitchord_auth", "bitchord_auth_plain", "bitchord_sources")

    /** Everything the app has stored, as JSON. */
    fun export(context: Context): String {
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("app", context.packageName)

        val files = JSONObject()
        for (name in preferenceFiles(context)) {
            if (name in EXCLUDED) continue
            val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val entries = JSONObject()
            for ((key, value) in prefs.all) {
                // Types matter: a Long restored as an Int is a silent, distant
                // bug — a timestamp that no longer parses, an offset of zero.
                when (value) {
                    is Boolean -> entries.put(key, JSONObject().put("b", value))
                    is Int -> entries.put(key, JSONObject().put("i", value))
                    is Long -> entries.put(key, JSONObject().put("l", value))
                    is Float -> entries.put(key, JSONObject().put("f", value.toDouble()))
                    is String -> entries.put(key, JSONObject().put("s", value))
                    is Set<*> -> entries.put(
                        key,
                        JSONObject().put("set", JSONArray(value.map { it.toString() })),
                    )
                    else -> Unit
                }
            }
            if (entries.length() > 0) files.put(name, entries)
        }
        root.put("files", files)
        return root.toString()
    }

    /** How many entries an export holds, for showing what was written. */
    fun countOf(json: String): Int = runCatching {
        val files = JSONObject(json).getJSONObject("files")
        var total = 0
        for (name in files.keys()) total += files.getJSONObject(name).length()
        total
    }.getOrDefault(0)

    /**
     * Write an export back over the app's stores.
     *
     * Merges rather than replaces: a key the export does not mention is left
     * alone, so restoring an old backup cannot silently delete something the app
     * has learned since. The caller restarts afterwards — the stores are read
     * into memory at start, and a running app would keep the old values.
     */
    fun restore(context: Context, json: String): Result<Int> = runCatching {
        val root = JSONObject(json)
        val version = root.optInt("version", 0)
        require(version in 1..VERSION) { "Unsupported backup version $version" }

        val files = root.getJSONObject("files")
        var written = 0
        for (name in files.keys()) {
            if (name in EXCLUDED) continue
            val entries = files.getJSONObject(name)
            val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val editor = prefs.edit()
            for (key in entries.keys()) {
                val entry = entries.getJSONObject(key)
                when {
                    entry.has("b") -> editor.putBoolean(key, entry.getBoolean("b"))
                    entry.has("i") -> editor.putInt(key, entry.getInt("i"))
                    entry.has("l") -> editor.putLong(key, entry.getLong("l"))
                    entry.has("f") -> editor.putFloat(key, entry.getDouble("f").toFloat())
                    entry.has("s") -> editor.putString(key, entry.getString("s"))
                    entry.has("set") -> {
                        val arr = entry.getJSONArray("set")
                        val set = buildSet {
                            for (i in 0 until arr.length()) add(arr.getString(i))
                        }
                        editor.putStringSet(key, set)
                    }
                }
                written++
            }
            editor.commit()
        }
        written
    }

    /** Every preference file this app owns, read off disk rather than listed. */
    private fun preferenceFiles(context: Context): List<String> {
        val dir = java.io.File(context.applicationInfo.dataDir, "shared_prefs")
        val onDisk = dir.listFiles()
            ?.map { it.name.removeSuffix(".xml") }
            ?.filter { it.isNotBlank() }
            .orEmpty()
        // The stores a fresh install has not written yet are added by hand, so a
        // backup taken immediately still means something on restore.
        return (onDisk + KNOWN).distinct()
    }

    /** The files a running app keeps. */
    private val KNOWN = listOf(
        "bitchord_settings",
        "bitchord_media_progress",
        "bitchord_podcast_library",
        "bitchord_local_playlists",
        "bitchord_last_played",
        "bitchord_original_versions",
        "bitchord_downloads",
        "bitchord_flow",
        "bitchord_liked",
        "bitchord_onboarding",
    )
}
