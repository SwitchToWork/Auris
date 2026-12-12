package com.pebblify.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.pebblify.ui.graphics.forPixelAccess
import com.pebblify.ui.graphics.toImageBitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance

/**
 * The accent the whole app wears, taken from the cover of what is playing.
 *
 * A single colour, read off the artwork and adjusted until it is usable as an
 * accent — which is the part that matters: the raw dominant colour of a cover is
 * often almost black or almost white, and an accent like that turns every label,
 * chip and selected tile into text nobody can read. The colour is pushed into a
 * band of lightness where it still reads as the cover's colour and still carries
 * legible text on top of it.
 */
object AdaptiveAccent {
    /**
     * The last accent read, or null before the first cover.
     *
     * Remembered across launches. Without that, the app opened on the listener's own
     * chosen theme and swapped to the album's a moment later — a visible flash on every
     * start, and the chosen theme appearing when it had been superseded.
     *
     * It also means the theme is retained when the app is closed: whatever was playing
     * last is the colour the app opens in, and it changes when the music does.
     */
    val color = androidx.compose.runtime.mutableStateOf<Color?>(null)

    /**
     * Whether the album asks for a dark room.
     *
     * Read from the sampled colour's own lightness, so an adaptive theme decides the
     * light and the dark too — the listener's chosen mode is not consulted while it is
     * on.
     */
    val isDark: Boolean?
        get() = color.value?.let { it.luminance() < 0.5f }

    private const val PREFS = "adaptive_accent"
    private const val KEY = "last"

    /** Read the remembered accent. Called once, before the first composition. */
    fun restore(context: android.content.Context) {
        if (color.value != null) return
        val stored = context.applicationContext
            .getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .getInt(KEY, Int.MIN_VALUE)
        if (stored != Int.MIN_VALUE) color.value = Color(stored)
    }

    /** Write the current accent back, so the next launch starts in it. */
    fun remember(context: android.content.Context, value: Color?) {
        if (value == null) return
        context.applicationContext
            .getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY, value.toArgb())
            .apply()
    }

    /** The colour band an accent must sit in to carry text. */
    private const val MIN_LIGHTNESS = 0.45f
    private const val MAX_LIGHTNESS = 0.78f

    /** Read a cover into an accent. Cheap: a 16 x 16 sample of one image. */
    fun from(cover: ImageBitmap?): Color? {
        if (cover == null) return null
        val pixels = runCatching { cover.toPixelMap() }.getOrNull() ?: return null
        val stepX = (pixels.width / 16).coerceAtLeast(1)
        val stepY = (pixels.height / 16).coerceAtLeast(1)

        // Weight by saturation, so a grey cover does not win over a coloured
        // corner, and skip near-black and near-white, which carry no hue.
        var bestWeight = -1f
        var best = Color(0xFF7FB6E0)
        var y = 0
        while (y < pixels.height) {
            var x = 0
            while (x < pixels.width) {
                val c = pixels[x, y]
                val mx = max(c.red, max(c.green, c.blue))
                val mn = min(c.red, min(c.green, c.blue))
                val saturation = if (mx <= 0f) 0f else (mx - mn) / mx
                val weight = saturation * (1f - abs(mx - 0.55f))
                if (weight > bestWeight) {
                    bestWeight = weight
                    best = c
                }
                x += stepX
            }
            y += stepY
        }
        return usable(best)
    }

    /**
     * The same hue, moved into the band an accent can live in.
     *
     * Without this the accent is whatever the cover happens to be, and a dark
     * cover gives an accent that disappears into the background while a pale one
     * gives text that vanishes into the accent.
     */
    private fun usable(c: Color): Color {
        val mx = max(c.red, max(c.green, c.blue))
        val mn = min(c.red, min(c.green, c.blue))
        val lightness = (mx + mn) / 2f
        val target = lightness.coerceIn(MIN_LIGHTNESS, MAX_LIGHTNESS)
        if (abs(target - lightness) < 0.02f) return c

        // Scale toward the target rather than mixing with grey: the hue and the
        // relationship between the channels are what make it the cover's colour.
        return if (target > lightness) {
            val t = (target - lightness) / (1f - lightness).coerceAtLeast(0.01f)
            Color(
                red = c.red + (1f - c.red) * t * 0.85f,
                green = c.green + (1f - c.green) * t * 0.85f,
                blue = c.blue + (1f - c.blue) * t * 0.85f,
            )
        } else {
            val t = (lightness - target) / lightness.coerceAtLeast(0.01f)
            Color(
                red = c.red * (1f - t * 0.55f),
                green = c.green * (1f - t * 0.55f),
                blue = c.blue * (1f - t * 0.55f),
            )
        }
    }
}

/**
 * Loads the playing track's cover and publishes its accent.
 *
 * Runs only while the setting is on: the decode is small, but it is still work
 * nobody asked for when the theme is fixed.
 */
@Composable
fun RememberAdaptiveAccent(enabled: Boolean, imageUrl: String?, sizePx: Int = 200) {
    val context = LocalPlatformContext.current
    var loaded by remember(imageUrl) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(imageUrl, enabled) {
        loaded = null
        if (!enabled) {
            // The setting is off: the accent goes back to the listener's own.
            AdaptiveAccent.color.value = null
            return@LaunchedEffect
        }
        if (imageUrl.isNullOrBlank()) {
            // No artwork on this track — keep whatever was last read.
            //
            // This cleared the accent, so a track without a cover dropped the whole app
            // back to sage green: the header still showed artwork from the wash, the
            // controls went green, and the theme looked hard-coded. Nothing had failed;
            // the colour had simply been thrown away.
            return@LaunchedEffect
        }
        val bitmap = runCatching {
            val request = ImageRequest.Builder(context)
                .data(imageUrl)
                .size(sizePx)
                .forPixelAccess()
                .build()
            (SingletonImageLoader.get(context).execute(request) as? SuccessResult)
                ?.image
                ?.toImageBitmap()
        }.getOrNull()
        loaded = bitmap
        val sampled = AdaptiveAccent.from(bitmap)
        AdaptiveAccent.color.value = sampled
        // Written back so the next launch opens in this colour rather than flashing
        // the chosen theme first.
        // Qualified: an unqualified `remember` here is Compose's, not this one.
        (context as? android.content.Context)?.let { AdaptiveAccent.remember(it, sampled) }
        // Said out loud, because "the accent did not change" has three causes —
        // no cover, a cover Coil could not fetch, and a colour that came out
        // grey — and they look identical from the outside.
        android.util.Log.i(
            "AdaptiveAccent",
            if (bitmap == null) "no cover for $imageUrl" else "cover ${bitmap.width}x${bitmap.height} -> $sampled",
        )
    }
}
