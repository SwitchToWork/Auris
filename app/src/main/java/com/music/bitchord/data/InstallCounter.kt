package com.music.bitchord.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.Executors

/**
 * How many installs this app has, counted once per install.
 *
 * Nothing is sent until the listener turns it on, and what is sent is a random
 * identifier generated on this device — not an account, not a device id, not anything
 * that can be traced back to a person.
 *
 * The identifier is what makes the count honest. A counter that adds one per request
 * counts updates and re-downloads as new people; a counter that stores distinct
 * identifiers counts each install once, because sending the same identifier again
 * changes nothing.
 *
 * The endpoint is [ENDPOINT]. It expects:
 *   POST /seen   {"id": "<uuid>"}   ->  {"count": <int>}
 *   GET  /count                     ->  {"count": <int>}
 *
 * Until a real endpoint is filled in, nothing is sent and no number is shown — a
 * trust figure that is not measured is worse than no trust figure.
 */
object InstallCounter {

    /**
     * Where the count comes from. Empty until a service is chosen.
     *
     * Deliberately not a guess: an address that does not answer would leave the app
     * showing a stale number or none, and either is better than inventing one.
     */
    private const val ENDPOINT = ""

    /** False until a service is chosen. The row says so rather than counting forever. */
    val configured: Boolean get() = ENDPOINT.isNotBlank()

    private const val FILE = "install_counter"
    private const val KEY_ID = "id"
    private const val KEY_SENT = "sent"
    private const val KEY_OPT_IN = "opt_in"
    private const val KEY_COUNT = "count"

    /** Off by default: the app says it collects nothing, and that stays true until asked. */
    var optIn by mutableStateOf(false)
        private set

    /** The last count that was actually fetched. Null means never fetched. */
    var count by mutableStateOf<Int?>(null)
        private set

    private var context: Context? = null
    private val io = Executors.newSingleThreadExecutor()

    fun init(context: Context) {
        if (this.context != null) return
        this.context = context.applicationContext
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        optIn = prefs.getBoolean(KEY_OPT_IN, false)
        count = prefs.getInt(KEY_COUNT, -1).takeIf { it >= 0 }
        if (optIn) send()
    }

    fun setEnabled(value: Boolean) {
        val ctx = context ?: return
        optIn = value
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_OPT_IN, value).apply()
        if (value) send() else count = null
    }

    /**
     * One identifier per install, created the first time it is needed.
     *
     * Random, not derived from anything about the device — it cannot be matched to a
     * phone, an account or a person, and it is only ever used to avoid counting the
     * same install twice.
     */
    private fun installId(ctx: Context): String {
        val prefs = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs.getString(KEY_ID, null)?.let { return it }
        val fresh = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_ID, fresh).apply()
        return fresh
    }

    /** Send the identifier once, then read the count back. */
    fun send() {
        val ctx = context ?: return
        if (!optIn || ENDPOINT.isBlank()) return
        io.execute {
            runCatching {
                val id = installId(ctx)
                val body = JSONObject().put("id", id).toString()
                val conn = (URL("$ENDPOINT/seen").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Content-Type", "application/json")
                }
                conn.outputStream.use { it.write(body.toByteArray()) }
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val value = JSONObject(text).optInt("count", -1)
                if (value >= 0) {
                    count = value
                    ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                        .edit().putInt(KEY_COUNT, value).apply()
                }
            }
        }
    }
}
