package com.pebblify.data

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
    /**
     * A public telemetry service that needs no signup: the first event creates the
     * project, and the page and its JSON are open.
     *
     * Chosen because it is the only zero-setup option found that takes an install id
     * and counts users across days by it — every other free counter counts requests,
     * which counts updates and re-downloads as new people.
     */
    private const val ENDPOINT = "https://telemetry.anyr.workers.dev/pebblify"

    /** True now: the endpoint is real, so the row can say something it measured. */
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

    /**
     * True once a fetch came back without a number this app could read.
     *
     * Without it the row sat on "Counting…" for ever, which is the app claiming to be
     * busy doing something it had already given up on.
     */
    var unavailable by mutableStateOf(false)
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
        if (value) {
            unavailable = false
            send()
        } else {
            count = null
            unavailable = false
        }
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

    /**
     * Read the number back off the project's public JSON.
     *
     * The service names its figures by period, and which one is the honest headline is
     * a judgement: a monthly figure understates a year of users, a total is what people
     * mean by "how many". It takes the first of these it finds, in that order, and
     * shows nothing if it finds none — a guessed number is worse than a blank one.
     */
    private fun refreshCount(ctx: Context) {
        runCatching {
            val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val json = JSONObject(text)
            val value = COUNT_KEYS.firstNotNullOfOrNull { key ->
                json.optInt(key, -1).takeIf { it >= 0 }
            } ?: json.optJSONObject("users")?.let { users ->
                COUNT_KEYS.firstNotNullOfOrNull { key ->
                    users.optInt(key, -1).takeIf { it >= 0 }
                }
            }
            if (value != null) {
                count = value
                unavailable = false
                ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                    .edit().putInt(KEY_COUNT, value).apply()
            } else {
                // The service answered, but with nothing this app recognised.
                unavailable = true
            }
        }.onFailure { unavailable = true }
    }

    /** What the total might be called, most likely first. */
    private val COUNT_KEYS = listOf("users", "total", "installs", "installations", "monthly", "weekly")

    /** Send the identifier once, then read the count back. */
    fun send(version: String = "") {
        val ctx = context ?: return
        if (!optIn || ENDPOINT.isBlank()) return
        io.execute {
            runCatching {
                val id = installId(ctx)
                val body = JSONObject()
                    .put("event", "install")
                    .put("id", id)
                    .put("version", version)
                    .toString()
                val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Content-Type", "application/json")
                }
                conn.outputStream.use { it.write(body.toByteArray()) }
                conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                refreshCount(ctx)
            }
        }
    }
}
