/**
 * Convx Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.bitchord.ui.pebble

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Pebble's icons.
 *
 * One drawing rule for the whole app: a 24×24 box, outline only, 2px strokes
 * with round caps and round joins, nothing filled except the two glyphs that
 * mean "on" (a saved heart, a starred track). Material's rounded set is close
 * but not the same instrument — its weights vary from glyph to glyph, and at
 * 22dp in a row beside text that variance is what makes an app look assembled
 * from parts.
 *
 * The first sixteen are Pebble's own, path for path. The rest are the music
 * glyphs Auris needs, drawn to the same rule rather than borrowed at a
 * different weight.
 *
 * Tint with `Icon(tint = …)`; these carry no colour of their own.
 */
object PebbleIcons {

    private fun icon(name: String, w: Float, fill: Boolean, vararg d: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            d.forEach { p ->
                addPath(
                    PathParser().parsePathString(p).toNodes(),
                    fill = if (fill) SolidColor(Color.Black) else null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = w,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    // ── Pebble's own ─────────────────────────────────────────────
    val Back: ImageVector by lazy { icon("Back", 2f, false, "M15 18l-6-6 6-6") }
    val Forward: ImageVector by lazy { icon("Forward", 2f, false, "M9 18l6-6-6-6") }
    val Chevron: ImageVector by lazy {
        icon("Chevron", 0f, true, "M14.6,5.4 16.6,7.4 12,12 16.6,16.6 14.6,18.6 8,12z")
    }
    val Home: ImageVector by lazy {
        icon("Home", 2f, false, "M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z", "M9 22V12h6v10")
    }
    val Refresh: ImageVector by lazy {
        icon("Refresh", 2f, false, "M23 4v6h-6", "M20.49 15a9 9 0 1 1-2.12-9.36L23 10")
    }
    val Shield: ImageVector by lazy {
        icon("Shield", 2f, false, "M12 3l7 3v6c0 4.2-2.9 7.9-7 9-4.1-1.1-7-4.8-7-9V6z", "M9 12l2.5 2.5 4-4.5")
    }
    val Link: ImageVector by lazy {
        icon(
            "Link", 2f, false,
            "M10 13a5 5 0 0 0 7 0l3-3a5 5 0 0 0-7-7l-1 1",
            "M14 11a5 5 0 0 0-7 0l-3 3a5 5 0 0 0 7 7l1-1",
        )
    }
    val Close: ImageVector by lazy {
        icon("Close", 0f, true, "M6.2,4.2 12,10 17.8,4.2 19.8,6.2 14,12 19.8,17.8 17.8,19.8 12,14 6.2,19.8 4.2,17.8 10,12 4.2,6.2z")
    }
    val Check: ImageVector by lazy {
        icon("Check", 0f, true, "M9.4,16.4 4.6,11.6 6.4,9.8 9.4,12.8 17.6,4.6 19.4,6.4z")
    }
    val Grid: ImageVector by lazy {
        icon(
            "Grid", 2f, false,
            "M4.5 3h4A1.5 1.5 0 0 1 10 4.5v4A1.5 1.5 0 0 1 8.5 10h-4A1.5 1.5 0 0 1 3 8.5v-4A1.5 1.5 0 0 1 4.5 3z",
            "M15.5 3h4A1.5 1.5 0 0 1 21 4.5v4a1.5 1.5 0 0 1-1.5 1.5h-4A1.5 1.5 0 0 1 14 8.5v-4A1.5 1.5 0 0 1 15.5 3z",
            "M4.5 14h4A1.5 1.5 0 0 1 10 15.5v4A1.5 1.5 0 0 1 8.5 21h-4A1.5 1.5 0 0 1 3 19.5v-4A1.5 1.5 0 0 1 4.5 14z",
            "M15.5 14h4a1.5 1.5 0 0 1 1.5 1.5v4a1.5 1.5 0 0 1-1.5 1.5h-4a1.5 1.5 0 0 1-1.5-1.5v-4A1.5 1.5 0 0 1 15.5 14z",
        )
    }
    val Info: ImageVector by lazy {
        icon("Info", 2f, false, "M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0z", "M12 11v5", "M12 8h.01")
    }
    val Gear: ImageVector by lazy {
        icon(
            "Gear", 2f, false,
            "M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0z",
            "M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z",
        )
    }
    private const val STAR = "M12 2.6l2.9 5.9 6.5.9-4.7 4.6 1.1 6.5-5.8-3-5.8 3 1.1-6.5L2.6 9.4l6.5-.9z"
    val Star: ImageVector by lazy {
        icon("Star", 0f, true, "M12,2.6l2.9,5.9 6.5,0.9-4.7,4.6 1.1,6.5-5.8-3-5.8,3 1.1-6.5-4.7-4.6 6.5-0.9z")
    }
    val StarFilled: ImageVector by lazy { icon("StarFilled", 2f, true, STAR) }
    val More: ImageVector by lazy { icon("More", 3.4f, false, "M12 5.5h.01", "M12 12h.01", "M12 18.5h.01") }

    // ── Transport ────────────────────────────────────────────────
    val Play: ImageVector by lazy { icon("Play", 0f, true, "M7.4,4.9 L19.6,12 L7.4,19.1 Z") }
    val Pause: ImageVector by lazy {
        icon("Pause", 0f, true, "M8.4,5 L10.9,5 L10.9,19 L8.4,19 Z", "M13.1,5 L15.6,5 L15.6,19 L13.1,19 Z")
    }
    val Next: ImageVector by lazy {
        icon("Next", 0f, true, "M6.4,5.4 L15.6,12 L6.4,18.6 Z", "M17.2,5 L19.4,5 L19.4,19 L17.2,19 Z")
    }
    val Previous: ImageVector by lazy {
        icon("Previous", 0f, true, "M17.6,5.4 L8.4,12 L17.6,18.6 Z", "M4.6,5 L6.8,5 L6.8,19 L4.6,19 Z")
    }
    // Filled transport, for the small player. A mini player is two marks on a
    // card; at 24dp an outline triangle beside a filled artwork reads as a
    // disabled control, which is what the bar looked like.
    val PlayFilled: ImageVector by lazy {
        icon("PlayFilled", 0f, true, "M8,5.2 L19.4,12 L8,18.8 Z")
    }
    val PauseFilled: ImageVector by lazy {
        icon(
            "PauseFilled", 0f, true,
            "M7.6,4.8 L10.6,4.8 A0.9,0.9 0 0 1 11.5,5.7 L11.5,18.3 A0.9,0.9 0 0 1 10.6,19.2 L7.6,19.2 A0.9,0.9 0 0 1 6.7,18.3 L6.7,5.7 A0.9,0.9 0 0 1 7.6,4.8 Z",
            "M13.4,4.8 L16.4,4.8 A0.9,0.9 0 0 1 17.3,5.7 L17.3,18.3 A0.9,0.9 0 0 1 16.4,19.2 L13.4,19.2 A0.9,0.9 0 0 1 12.5,18.3 L12.5,5.7 A0.9,0.9 0 0 1 13.4,4.8 Z",
        )
    }

    val Shuffle: ImageVector by lazy {
        icon(
            "Shuffle", 2f, false,
            "M3 6h4l10 12h4", "M3 18h4l3-3.6",
            "M17 6h4M18 3l3 3-3 3M18 15l3 3-3 3",
        )
    }
    val Repeat: ImageVector by lazy {
        icon(
            "Repeat", 2f, false,
            "M4 9V7a2 2 0 0 1 2-2h12M20 15v2a2 2 0 0 1-2 2H6M17 3l3 3-3 3M7 19l-3-3 3-3",
        )
    }

    // ── Library and listening ────────────────────────────────────
    val Search: ImageVector by lazy {
        icon("Search", 0f, true, "M10.4,3.4a7,7 0 1 1 0,14a7,7 0 0 1 0-14zM10.4,5.6a4.8,4.8 0 1 0 0,9.6a4.8,4.8 0 0 0 0-9.6z", "M15.6,17.4l4.2,4.2 1.6-1.6-4.2-4.2z")
    }
    val Plus: ImageVector by lazy {
        icon("Plus", 0f, true, "M10.6,4.6h2.8a0.9,0.9 0 0 1 0.9,0.9v5.1h5.1a0.9,0.9 0 0 1 0.9,0.9v2.8a0.9,0.9 0 0 1-0.9,0.9h-5.1v5.1a0.9,0.9 0 0 1-0.9,0.9h-2.8a0.9,0.9 0 0 1-0.9-0.9v-5.1H4.6a0.9,0.9 0 0 1-0.9-0.9v-2.8a0.9,0.9 0 0 1 0.9-0.9h5.1V5.5a0.9,0.9 0 0 1 0.9-0.9z")
    }
    val Heart: ImageVector by lazy {
        icon("Heart", 0f, true, "M12,20.4S3.6,15.2 3.6,9.9A4.4,4.4 0 0 1 12,7.6a4.4,4.4 0 0 1 8.4,2.3c0,5.3-8.4,10.5-8.4,10.5z")
    }
    val HeartFilled: ImageVector by lazy {
        icon("HeartFilled", 2f, true, "M12 20s-7-4.4-7-9.3A4 4 0 0 1 12 8a4 4 0 0 1 7 2.7C19 15.6 12 20 12 20z")
    }
    val MusicNote: ImageVector by lazy {
        icon(
            "MusicNote", 0f, true,
            "M9.6,5.4 L19.6,3.4 L19.6,15.2 L17.8,15.2 L17.8,6.1 L11.4,7.4 L11.4,18.4 L9.6,18.4 Z",
            "M11.4,18.4 A2.7,2.7 0 1 1 6,18.4 A2.7,2.7 0 1 1 11.4,18.4 Z",
            "M19.6,15.4 A2.7,2.7 0 1 1 14.2,15.4 A2.7,2.7 0 1 1 19.6,15.4 Z",
        )
    }
    val Album: ImageVector by lazy {
        icon("Album", 0f, true, "M21,12 A9,9 0 1 1 3,12 A9,9 0 1 1 21,12 Z", "M14.6,12 A2.6,2.6 0 1 1 9.4,12 A2.6,2.6 0 1 1 14.6,12 Z")
    }
    val Library: ImageVector by lazy {
        icon("Library", 2f, false, "M4 4v16M9 4v16", "M14 4h5a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1h-5z")
    }
    val Queue: ImageVector by lazy {
        icon("Queue", 0f, true, "M3.6,5.4h16.8v2.4H3.6z", "M3.6,10.8h16.8v2.4H3.6z", "M3.6,16.2h10.8v2.4H3.6z", "M17.4,13.4l4,2.6-4,2.6z")
    }
    val Lyrics: ImageVector by lazy {
        icon("Lyrics", 0f, true, "M3.6,5.4h16.8v2.4H3.6z", "M3.6,10.8h12.6v2.4H3.6z", "M3.6,16.2h15v2.4h-15z")
    }
    val Mic: ImageVector by lazy {
        icon("Mic", 0f, true, "M12,2.8a3.2,3.2 0 0 1 3.2,3.2v5.6a3.2,3.2 0 0 1-6.4,0V6a3.2,3.2 0 0 1 3.2-3.2z", "M5.6,11.4h1.9a4.5,4.5 0 0 0 9,0h1.9a6.4,6.4 0 0 1-5.4,6.3v3.1h-2v-3.1a6.4,6.4 0 0 1-5.4-6.3z")
    }
    val Download: ImageVector by lazy {
        icon("Download", 0f, true, "M10.6,3.4h2.8v8.4h3.4L12,17.6 7.2,11.8h3.4z", "M4.4,18.2h15.2a0.9,0.9 0 0 1 0.9,0.9v0.6a0.9,0.9 0 0 1-0.9,0.9H4.4a0.9,0.9 0 0 1-0.9-0.9v-0.6a0.9,0.9 0 0 1 0.9-0.9z")
    }
    val Trash: ImageVector by lazy {
        icon("Trash", 0f, true, "M9.4,3.4h5.2v2.2H9.4z", "M4.4,6.4h15.2v2.2H4.4z", "M6.6,9.4h10.8l-0.9,10.1a1.9,1.9 0 0 1-1.9,1.7H9.4a1.9,1.9 0 0 1-1.9-1.7z")
    }
    val Clock: ImageVector by lazy {
        icon("Clock", 0f, true, "M12,2.6a9.4,9.4 0 1 1 0,18.8a9.4,9.4 0 0 1 0-18.8zM12,4.8a7.2,7.2 0 1 0 0,14.4a7.2,7.2 0 0 0 0-14.4z", "M11,6.6h2v6.1l4.2,2.5-1,1.7-5.2-3.1z")
    }
    val Users: ImageVector by lazy {
        icon("Users", 2f, false, "M12.4 8a3.4 3.4 0 1 1-6.8 0 3.4 3.4 0 0 1 6.8 0z", "M2.5 20a6.5 6.5 0 0 1 13 0", "M17 5.2a3.4 3.4 0 0 1 0 6.6M18 20a6.4 6.4 0 0 0-2-4.6")
    }
    val Person: ImageVector by lazy {
        // person.fill: a solid head and a solid shoulder, not a ring and a line.
        icon(
            "Person", 0f, true,
            "M12,4.2 A4.1,4.1 0 1 1 12,12.4 A4.1,4.1 0 1 1 12,4.2 Z",
            "M4.2,21 A7.8,7.8 0 0 1 19.8,21 Z",
        )
    }
    val Folder: ImageVector by lazy {
        icon("Folder", 0f, true, "M3.4,6.4a2.2,2.2 0 0 1 2.2-2.2h3.6l2.2,2.6h7.2a2.2,2.2 0 0 1 2.2,2.2v9.2a2.2,2.2 0 0 1-2.2,2.2H5.6a2.2,2.2 0 0 1-2.2-2.2z")
    }
    val Share: ImageVector by lazy { icon("Share", 2f, false, "M12 16V4M8 8l4-4 4 4M4 14v5a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-5") }
    val Cast: ImageVector by lazy {
        icon("Cast", 2f, false, "M3 18.5a2.5 2.5 0 0 1 2.5 2.5M3 14a7 7 0 0 1 7 7M3 9.5a11.5 11.5 0 0 1 11.5 11.5M3 5h18v14h-4")
    }
    val Globe: ImageVector by lazy {
        icon("Globe", 0f, true, "M12,2.6a9.4,9.4 0 1 1 0,18.8a9.4,9.4 0 0 1 0-18.8zM12,4.8a7.2,7.2 0 1 0 0,14.4a7.2,7.2 0 0 0 0-14.4z", "M12,4.2c-2.2,2-3.4,4.7-3.4,7.8s1.2,5.8 3.4,7.8c2.2-2 3.4-4.7 3.4-7.8S14.2,6.2 12,4.2z", "M3.2,10.9h17.6v2.2H3.2z")
    }
    val Storage: ImageVector by lazy {
        icon("Storage", 0f, true, "M12,2.8c4.8,0 8.6,1.4 8.6,3.1v12.2c0,1.7-3.8,3.1-8.6,3.1S3.4,19.8 3.4,18.1V5.9C3.4,4.2 7.2,2.8 12,2.8z", "M12,5.2c-4,0-6.4,0.9-6.4,0.9s2.4,0.9 6.4,0.9 6.4-0.9 6.4-0.9-2.4-0.9-6.4-0.9z")
    }
    val Sliders: ImageVector by lazy {
        icon("Sliders", 0f, true, "M4,6.6h9.2v2.6H4z", "M18.6,4.6a3.2,3.2 0 1 1 0,6.4a3.2,3.2 0 0 1 0-6.4z", "M4,14.8h4.6v2.6H4z", "M12.8,12.8a3.2,3.2 0 1 1 0,6.4a3.2,3.2 0 0 1 0-6.4z", "M15.4,14.8H20v2.6h-4.6z", "M9.2,6.6h1.2v2.6H9.2z")
    }
    val Spark: ImageVector by lazy {
        icon("Spark", 2f, false, "M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z")
    }
    val Bolt: ImageVector by lazy {
        icon("Bolt", 0f, true, "M13.6,2.4 5.4,13.4h5.2l-1,8.2 8.2-11.4h-5.2z")
    }
    val Wifi: ImageVector by lazy {
        icon("Wifi", 0f, true, "M12,3.6c4.4,0 8.4,1.7 11.4,4.4l-1.8,2.1A14.6,14.6 0 0 0 12,6.2 14.6,14.6 0 0 0 2.4,10.1L0.6,8A16.6,16.6 0 0 1 12,3.6z", "M12,9c2.9,0 5.6,1.1 7.6,2.9l-1.8,2.1A9.6,9.6 0 0 0 12,11.6a9.6,9.6 0 0 0-5.8,2.4l-1.8-2.1A11.6,11.6 0 0 1 12,9z", "M12,14.4c1.5,0 2.9,0.6 3.9,1.5l-3.9,4.3-3.9-4.3a5.6,5.6 0 0 1 3.9-1.5z")
    }
    // ── Filled, for the bar ──────────────────────────────────────
    //
    // Apple Music's tab bar is filled glyphs; an outline bar reads as a toolbar.
    // These are drawn, not taken: the same shapes as the outline set with the
    // path closed and filled, so a filled tab and an outline row still belong to
    // one hand.
    val HomeFilled: ImageVector by lazy {
        icon("HomeFilled", 0f, true, "M3 9.6 12 3l9 6.6V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z")
    }
    val LibraryFilled: ImageVector by lazy {
        icon(
            "LibraryFilled", 0f, true,
            "M4 4.5A1.5 1.5 0 0 1 5.5 3h.8A1.7 1.7 0 0 1 8 4.7V20H5.5A1.5 1.5 0 0 1 4 18.5z",
            "M9.6 3.6a1.4 1.4 0 0 1 1.6-1l.6.1a1.5 1.5 0 0 1 1.2 1.7L11.4 20H9.6z",
            "M14.4 4.4a1.4 1.4 0 0 1 1.6-1l1.6.4a1.5 1.5 0 0 1 1.1 1.8l-2 13.6-3.2-.7z",
        )
    }
    val SearchFilled: ImageVector by lazy {
        icon("SearchFilled", 2f, false, "M10.5 17.5a7 7 0 1 1 0-14 7 7 0 0 1 0 14z", "M15.8 15.8L21 21")
    }

    // ── The rest of what the app asks for ───────────────────────
    val Cloud: ImageVector by lazy {
        icon("Cloud", 0f, true, "M7.2,18.6a4.3,4.3 0 0 1-0.4-8.6 5.7,5.7 0 0 1 10.9-1.2 3.9,3.9 0 0 1-0.4,9.8z")
    }
    val CloudOff: ImageVector by lazy {
        icon("CloudOff", 2f, false, "M7.2,18.5a4.2,4.2 0 0 1-.9-8.3M17.5,9a3.8,3.8 0 0 1 .4,9.5H9.6", "M3,3l18,18")
    }
    val CheckCircle: ImageVector by lazy {
        icon("CheckCircle", 2f, false, "M21,12a9,9 0 1 1-18,0a9,9 0 1 1 18,0z", "M8.4,12.2l2.6,2.6 4.6-5")
    }
    val DragHandle: ImageVector by lazy { icon("DragHandle", 2f, false, "M5,9.5h14M5,14.5h14") }
    val Palette: ImageVector by lazy {
        icon("Palette", 0f, true, "M", "1", "2", ",", "3", ".", "2", "a", "8", ".", "8", ",", "8", ".", "8", " ", "0", " ", "0", " ", "0", " ", "0", ",", "1", "7", ".", "6", "c", "1", ".", "3", ",", "0", " ", "2", "-", "0", ".", "9", " ", "2", "-", "2", " ", "0", "-", "1", ".", "6", " ", "1", ".", "2", "-", "2", ".", "5", " ", "2", ".", "7", "-", "2", ".", "5", "h", "1", ".", "2", "A", "3", ".", "1", ",", "3", ".", "1", " ", "0", " ", "0", " ", "0", " ", "2", "0", ".", "9", ",", "1", "3", " ", "9", ".", "1", ",", "9", ".", "1", " ", "0", " ", "0", " ", "0", " ", "1", "2", ",", "3", ".", "2", "z", "M", "8", ",", "8", ".", "6", "a", "1", ".", "3", ",", "1", ".", "3", " ", "0", " ", "1", " ", "1", " ", "0", ",", "2", ".", "6", " ", "1", ".", "3", ",", "1", ".", "3", " ", "0", " ", "0", " ", "1", " ", "0", "-", "2", ".", "6", "z", "M", "1", "2", ",", "6", ".", "4", "a", "1", ".", "3", ",", "1", ".", "3", " ", "0", " ", "1", " ", "1", " ", "0", ",", "2", ".", "6", " ", "1", ".", "3", ",", "1", ".", "3", " ", "0", " ", "0", " ", "1", " ", "0", "-", "2", ".", "6", "z", "M", "1", "6", ",", "8", ".", "6", "a", "1", ".", "3", ",", "1", ".", "3", " ", "0", " ", "1", " ", "1", " ", "0", ",", "2", ".", "6", " ", "1", ".", "3", ",", "1", ".", "3", " ", "0", " ", "0", " ", "1", " ", "0", "-", "2", ".", "6", "z")
    }
    val Playlist: ImageVector by lazy {
        icon("Playlist", 0f, true, "M3.6,5.4h10.8v2.4H3.6z", "M3.6,10.8h10.8v2.4H3.6z", "M3.6,16.2h7.2v2.4H3.6z", "M15.4,12.4l5.2,3.1-5.2,3.1z")
    }
    val Alert: ImageVector by lazy {
        icon("Alert", 0f, true, "M", "1", "0", ".", "9", ",", "3", ".", "6", "a", "1", ".", "3", ",", "1", ".", "3", " ", "0", " ", "0", " ", "1", " ", "2", ".", "2", ",", "0", "l", "8", ".", "2", ",", "1", "5", ".", "1", "a", "1", ".", "3", ",", "1", ".", "3", " ", "0", " ", "0", " ", "1", "-", "1", ".", "1", ",", "1", ".", "9", "H", "3", ".", "8", "a", "1", ".", "3", ",", "1", ".", "3", " ", "0", " ", "0", " ", "1", "-", "1", ".", "1", "-", "1", ".", "9", "z", "M", "1", "0", ".", "9", ",", "9", ".", "4", "h", "2", ".", "2", "v", "5", ".", "2", "h", "-", "2", ".", "2", "z", "M", "1", "0", ".", "9", ",", "1", "5", ".", "8", "h", "2", ".", "2", "v", "2", ".", "2", "h", "-", "2", ".", "2", "z")
    }
    val Hidden: ImageVector by lazy {
        icon("Hidden", 2f, false, "M2.6,12S6,6.4 12,6.4 21.4,12 21.4,12 18,17.6 12,17.6 2.6,12 2.6,12z", "M14.4,12a2.4,2.4 0 1 1-4.8,0a2.4,2.4 0 1 1 4.8,0z", "M4,20L20,4")
    }
    val Puzzle: ImageVector by lazy {
        icon("Puzzle", 0f, true, "M9.4,4.2a1.9,1.9 0 1 1 3.8,0V6h2.6a1.6,1.6 0 0 1 1.6,1.6V10h1.6a1.9,1.9 0 1 1 0,3.8h-1.6v2.6a1.6,1.6 0 0 1-1.6,1.6h-2.6v-1.8a1.9,1.9 0 1 0-3.8,0V20H7a1.6,1.6 0 0 1-1.6-1.6v-2.6H3.8a1.9,1.9 0 1 1 0-3.8h1.6V7.6A1.6,1.6 0 0 1 7,6h2.4z")
    }

    // ── Audio and system rows ───────────────────────────────────
    val Speaker: ImageVector by lazy {
        icon("Speaker", 0f, true, "M3.6,9.2h3.6L12,5.2v13.6L7.2,14.8H3.6z", "M15.2,9.4a3.6,3.6 0 0 1 0,5.2l-1.5-1.5a1.5,1.5 0 0 0 0-2.2z", "M17.8,6.8a7.2,7.2 0 0 1 0,10.4l-1.5-1.5a5.1,5.1 0 0 0 0-7.4z")
    }
    val Waveform: ImageVector by lazy {
        icon("Waveform", 2f, false, "M4,10.5v3M8,7v10M12,4.6v14.8M16,8v8M20,10.5v3")
    }
    val Gauge: ImageVector by lazy {
        icon("Gauge", 2f, false, "M3.4,17a9,9 0 1 1 17.2,0", "M12,13.6l3.6-3.6", "M12,13.6h.01")
    }
    val Bars: ImageVector by lazy {
        icon("Bars", 2f, false, "M4,15.4h3V20H4zM9,11.2h3V20H9zM14,7.4h3V20h-3zM19,4h1.4v16H19z")
    }
    val RefreshClockwise: ImageVector by lazy {
        icon("RefreshClockwise", 2f, false, "M20.4,12a8.4,8.4 0 1 1-2.6-6.1", "M20.6,3.6v5h-5")
    }
    val Tag: ImageVector by lazy {
        icon("Tag", 0f, true, "M20.6,12.4l-8.2,8.2a1.6,1.6 0 0 1-2.3,0l-6.3-6.3a1.6,1.6 0 0 1-0.5-1.2l0.4-6.4a1.6,1.6 0 0 1 1.5-1.5l6.4-0.4a1.6,1.6 0 0 1 1.2,0.5l6.3,6.3a1.6,1.6 0 0 1 0,2.3z", "M8.4,7.4a1.2,1.2 0 1 1 0,2.4 1.2,1.2 0 0 1 0-2.4z")
    }
    val ArrowUpCircle: ImageVector by lazy {
        icon("ArrowUpCircle", 2f, false, "M21,12a9,9 0 1 1-18,0a9,9 0 1 1 18,0z", "M12,16.4V8M8.6,11.4L12,8l3.4,3.4")
    }
    val Circle: ImageVector by lazy {
        icon("Circle", 2f, false, "M21,12a9,9 0 1 1-18,0a9,9 0 1 1 18,0z")
    }
    val SparkleDots: ImageVector by lazy {
        icon("SparkleDots", 2f, false, "M12,4v4M12,16v4M4,12h4M16,12h4", "M7,7l2.4,2.4M14.6,14.6L17,17M17,7l-2.4,2.4M9.4,14.6L7,17")
    }

    val List: ImageVector by lazy {
        icon("List", 2f, false, "M8.4,7h12M8.4,12h12M8.4,17h12", "M4.2,7h.01", "M4.2,12h.01", "M4.2,17h.01")
    }
    val Pin: ImageVector by lazy {
        icon("Pin", 2f, false, "M9.2,3.4h5.6l-.8,5.2 3.2,3.2v1.8H6.8v-1.8l3.2-3.2z", "M12,13.6V20.6")
    }
    val VolumeOff: ImageVector by lazy {
        icon("VolumeOff", 2f, false, "M4,9.4h3.2L11,6v12l-3.8-3.4H4z", "M15.4,9.6l5,4.8M20.4,9.6l-5,4.8")
    }
    val VolumeLow: ImageVector by lazy {
        icon("VolumeLow", 2f, false, "M4,9.4h3.2L11,6v12l-3.8-3.4H4z", "M14.6,9.6a3.4,3.4 0 0 1 0,4.8")
    }
    val VolumeHigh: ImageVector by lazy {
        icon("VolumeHigh", 2f, false, "M4,9.4h3.2L11,6v12l-3.8-3.4H4z", "M14.6,9.6a3.4,3.4 0 0 1 0,4.8", "M17.4,7a7,7 0 0 1 0,10")
    }

    // ── Settings ────────────────────────────────────────────────
    val Expand: ImageVector by lazy {
        icon("Expand", 0f, true, "M", "3", ".", "4", ",", "3", ".", "4", "h", "5", ".", "2", "v", "2", ".", "2", "H", "5", ".", "6", "v", "3", "H", "3", ".", "4", "z", "M", "1", "5", ".", "4", ",", "3", ".", "4", "h", "5", ".", "2", "v", "5", ".", "2", "h", "-", "2", ".", "2", "v", "-", "3", "h", "-", "3", "z", "M", "3", ".", "4", ",", "1", "5", ".", "4", "h", "2", ".", "2", "v", "3", "h", "3", "v", "2", ".", "2", "H", "3", ".", "4", "z", "M", "1", "8", ".", "4", ",", "1", "5", ".", "4", "h", "2", ".", "2", "v", "5", ".", "2", "h", "-", "5", ".", "2", "v", "-", "2", ".", "2", "h", "3", "z")
    }
    val ZoomOut: ImageVector by lazy {
        icon("ZoomOut", 2f, false, "M11,18a7,7 0 1 1 0-14a7,7 0 1 1 0,14z", "M16.5,16.5L21,21", "M8,11h6")
    }
    val Eye: ImageVector by lazy {
        icon("Eye", 0f, true, "M", "1", "2", ",", "4", ".", "8", "c", "5", ".", "9", ",", "0", " ", "1", "0", ".", "1", ",", "5", " ", "1", "1", ".", "1", ",", "6", ".", "5", "a", "1", ".", "2", ",", "1", ".", "2", " ", "0", " ", "0", " ", "1", " ", "0", ",", "1", ".", "4", "C", "2", "2", ".", "1", ",", "1", "4", ".", "2", " ", "1", "7", ".", "9", ",", "1", "9", ".", "2", " ", "1", "2", ",", "1", "9", ".", "2", "S", "1", ".", "9", ",", "1", "4", ".", "2", " ", "0", ".", "9", ",", "1", "2", ".", "7", "a", "1", ".", "2", ",", "1", ".", "2", " ", "0", " ", "0", " ", "1", " ", "0", "-", "1", ".", "4", "C", "1", ".", "9", ",", "9", ".", "8", " ", "6", ".", "1", ",", "4", ".", "8", " ", "1", "2", ",", "4", ".", "8", "z", "M", "1", "2", ",", "8", ".", "2", "a", "3", ".", "8", ",", "3", ".", "8", " ", "0", " ", "1", " ", "0", " ", "0", ",", "7", ".", "6", " ", "3", ".", "8", ",", "3", ".", "8", " ", "0", " ", "0", " ", "0", " ", "0", "-", "7", ".", "6", "z")
    }
    val TextField: ImageVector by lazy {
        icon("TextField", 0f, true, "M3.4,5.2h17.2v2.4H3.4z", "M10.8,7.6h2.4v11.2h-2.4z", "M8.2,16.6h5.6v2.2H8.2z")
    }
    val Swap: ImageVector by lazy {
        icon("Swap", 0f, true, "M3.4,7.4h13.2l-2.6-2.6 1.6-1.6 5.2,5.2-5.2,5.2-1.6-1.6 2.6-2.6H3.4z", "M20.6,16.6H7.4l2.6,2.6-1.6,1.6-5.2-5.2 5.2-5.2 1.6,1.6-2.6,2.6h13.2z")
    }
    val Display: ImageVector by lazy {
        icon("Display", 0f, true, "M4,5.2h16a1.8,1.8 0 0 1 1.8,1.8v8.4a1.8,1.8 0 0 1-1.8,1.8H4a1.8,1.8 0 0 1-1.8-1.8V7A1.8,1.8 0 0 1 4,5.2z", "M8.6,19.2h6.8v2.2H8.6z", "M11,17.2h2v2h-2z")
    }
    val Replay: ImageVector by lazy {
        icon("Replay", 0f, true, "M", "1", "2", ",", "3", ".", "4", "a", "8", ".", "6", ",", "8", ".", "6", " ", "0", " ", "1", " ", "1", "-", "8", ".", "3", ",", "6", ".", "2", "H", "2", ".", "6", "l", "3", ".", "4", "-", "3", ".", "4", " ", "3", ".", "4", ",", "3", ".", "4", "H", "6", ".", "4", "A", "6", ".", "4", ",", "6", ".", "4", " ", "0", " ", "1", " ", "0", " ", "1", "2", ",", "5", ".", "6", "z")
    }
    val Podcast: ImageVector by lazy {
        icon("Podcast", 2f, false, "M12,9.4a2.6,2.6 0 1 1 0,5.2a2.6,2.6 0 1 1 0-5.2z", "M7.6,7.6a6.2,6.2 0 0 0 0,8.8M16.4,7.6a6.2,6.2 0 0 1 0,8.8", "M12,14.6V20.6")
    }
    val MusicOff: ImageVector by lazy {
        icon("MusicOff", 2f, false, "M9,18V8.4l8-1.8", "M9,18a2.4,2.4 0 1 1-4.8,0a2.4,2.4 0 1 1 4.8,0z", "M3,3l18,18")
    }
    val MotionOff: ImageVector by lazy {
        icon("MotionOff", 2f, false, "M21,12a9,9 0 0 1-14.4,7.2", "M3,12a9,9 0 0 1 14.4-7.2", "M4,20L20,4")
    }
    val Layers: ImageVector by lazy {
        icon("Layers", 2f, false, "M12,3.6l8.4,4.6L12,12.8 3.6,8.2z", "M3.6,12.4l8.4,4.6 8.4-4.6", "M3.6,16.4l8.4,4.6 8.4-4.6")
    }
    val Gradient: ImageVector by lazy {
        icon("Gradient", 2f, false, "M3.6,3.6h16.8v16.8H3.6z", "M3.6,12h16.8", "M12,3.6v16.8")
    }
    val Forum: ImageVector by lazy {
        icon("Forum", 2f, false, "M3.6,5.4h12.4v8.4H9.4l-3.4,3v-3H3.6z", "M17.6,8.4h2.8v8.4h-2.4v3l-3-3h-3.4")
    }
    val Filter: ImageVector by lazy { icon("Filter", 2f, false, "M3.6,5.4h16.8l-6.6,7.6v6l-3.6-1.8v-4.2z") }
    val Theme: ImageVector by lazy {
        icon("Theme", 2f, false, "M20.4,13.6A8.4,8.4 0 1 1 10.4,3.6a6.8,6.8 0 0 0 10,10z")
    }
    val BlurOff: ImageVector by lazy {
        icon("BlurOff", 2f, false, "M6,6h.01", "M12,6h.01", "M18,6h.01", "M6,12h.01", "M12,12h.01", "M18,12h.01", "M6,18h.01", "M12,18h.01", "M18,18h.01", "M3,3l18,18")
    }
    val ArrowUp: ImageVector by lazy { icon("ArrowUp", 2f, false, "M12,19.6V4.4M6.4,10L12,4.4l5.6,5.6") }
    val ArrowDown: ImageVector by lazy { icon("ArrowDown", 2f, false, "M12,4.4v15.2M17.6,14L12,19.6 6.4,14") }
    val Animation: ImageVector by lazy {
        icon("Animation", 2f, false, "M12,8.6a3.4,3.4 0 1 1 0,6.8a3.4,3.4 0 1 1 0-6.8z", "M4.2,12a7.8,7.8 0 0 1 15.6,0", "M19.8,12a7.8,7.8 0 0 1-15.6,0")
    }

    // ── The last of the tail ────────────────────────────────────
    val Lock: ImageVector by lazy {
        icon("Lock", 0f, true, "M7.4,10.6h9.2a2.2,2.2 0 0 1 2.2,2.2v6.2a2.2,2.2 0 0 1-2.2,2.2H7.4a2.2,2.2 0 0 1-2.2-2.2v-6.2a2.2,2.2 0 0 1 2.2-2.2z", "M8.9,10.6V7.8a3.1,3.1 0 0 1 6.2,0v2.8h-2.2V7.8a0.9,0.9 0 0 0-1.8,0v2.8z")
    }
    val Headphones: ImageVector by lazy {
        icon("Headphones", 0f, true, "M", "1", "2", ",", "3", ".", "2", "a", "8", ".", "6", ",", "8", ".", "6", " ", "0", " ", "0", " ", "1", " ", "8", ".", "6", ",", "8", ".", "6", "v", "5", ".", "4", "a", "2", ".", "4", ",", "2", ".", "4", " ", "0", " ", "0", " ", "1", "-", "2", ".", "4", ",", "2", ".", "4", "h", "-", "1", ".", "4", "a", "1", ".", "4", ",", "1", ".", "4", " ", "0", " ", "0", " ", "1", "-", "1", ".", "4", "-", "1", ".", "4", "v", "-", "4", ".", "6", "a", "1", ".", "4", ",", "1", ".", "4", " ", "0", " ", "0", " ", "1", " ", "1", ".", "4", "-", "1", ".", "4", "h", "1", ".", "8", "a", "7", ",", "7", " ", "0", " ", "0", " ", "0", "-", "1", "3", ".", "2", ",", "0", "h", "1", ".", "8", "a", "1", ".", "4", ",", "1", ".", "4", " ", "0", " ", "0", " ", "1", " ", "1", ".", "4", ",", "1", ".", "4", "v", "4", ".", "6", "a", "1", ".", "4", ",", "1", ".", "4", " ", "0", " ", "0", " ", "1", "-", "1", ".", "4", ",", "1", ".", "4", "H", "5", ".", "8", "a", "2", ".", "4", ",", "2", ".", "4", " ", "0", " ", "0", " ", "1", "-", "2", ".", "4", "-", "2", ".", "4", "v", "-", "5", ".", "4", "A", "8", ".", "6", ",", "8", ".", "6", " ", "0", " ", "0", " ", "1", " ", "1", "2", ",", "3", ".", "2", "z")
    }
    val Bluetooth: ImageVector by lazy { icon("Bluetooth", 2f, false, "M8,7l8,10-4,3V4l4,3L8,17") }
    val Usb: ImageVector by lazy { icon("Usb", 2f, false, "M12,4v12", "M9.4,7.6L12,4l2.6,3.6", "M12,16a2,2 0 1 1 0-4a2,2 0 1 1 0,4z", "M12,13h-4v2.4M12,11h4v-2.4") }
    val Radio: ImageVector by lazy {
        // dot.radiowaves: the dot, then arcs growing either side of it.
        icon(
            "Radio", 2f, false,
            "M14.4,12a2.4,2.4 0 1 1-4.8,0a2.4,2.4 0 1 1 4.8,0z",
            "M15.8,9.4a3.6,3.6 0 0 1 0,5.2M8.2,9.4a3.6,3.6 0 0 0 0,5.2",
            "M18.4,7a7,7 0 0 1 0,10M5.6,7a7,7 0 0 0 0,10",
        )
    }
    val Stop: ImageVector by lazy {
        icon("Stop", 0f, true, "M6.4,6.4h11.2a1.6,1.6 0 0 1 1.6,1.6v8a1.6,1.6 0 0 1-1.6,1.6H6.4a1.6,1.6 0 0 1-1.6-1.6V8a1.6,1.6 0 0 1 1.6-1.6z")
    }
    val RepeatOne: ImageVector by lazy { icon("RepeatOne", 2f, false, "M4,9V7a2,2 0 0 1 2-2h12M20,15v2a2,2 0 0 1-2,2H6M17,3l3,3-3,3M7,19l-3-3 3-3", "M11,10.6l1.4-.9V15") }
    val PlayCircle: ImageVector by lazy { icon("PlayCircle", 2f, false, "M21,12a9,9 0 1 1-18,0a9,9 0 1 1 18,0z", "M10.4,8.4l5.2,3.6-5.2,3.6z") }
    val PlaylistAdd: ImageVector by lazy { icon("PlaylistAdd", 2f, false, "M4,7h9M4,12h9M4,17h6", "M17,12v7M13.5,15.5h7") }
    val PlaylistRemove: ImageVector by lazy { icon("PlaylistRemove", 2f, false, "M4,7h9M4,12h9M4,17h6", "M13.6,15.5h7") }
    val Undo: ImageVector by lazy { icon("Undo", 2f, false, "M4,10h10a5,5 0 0 1 0,10H8", "M8,6l-4,4 4,4") }
    val Edit: ImageVector by lazy {
        icon("Edit", 0f, true, "M16.6,3.4l4,4-2.6,2.6-4-4z", "M12.6,7.4l4,4-9,9H3.4v-4.2z")
    }
    val ContentCopy: ImageVector by lazy { icon("ContentCopy", 2f, false, "M9,9h11v11H9z", "M5,15V4h11") }
    val Key: ImageVector by lazy { icon("Key", 2f, false, "M15.4,8.6a3.4,3.4 0 1 1-4.8,0a3.4,3.4 0 0 1 4.8,0z", "M10.6,12.2L4,18.8v2h2l1-1v-1.6h1.6v-1.6") }
    val Image: ImageVector by lazy { icon("Image", 2f, false, "M3.6,5.4h16.8v13.2H3.6z", "M8.4,10.6a1.4,1.4 0 1 1 0-2.8a1.4,1.4 0 0 1 0,2.8z", "M3.6,16l4.6-4.4 3.6,3.4 3-2.8 5.6,5") }
    val Tv: ImageVector by lazy { icon("Tv", 2f, false, "M3,7h18v11H3z", "M8,21h8") }
    val Videocam: ImageVector by lazy {
        // video.fill: a rounded body with a lens barrel set off from it.
        icon(
            "Videocam", 2f, false,
            "M3.4,8.2a2,2 0 0 1 2-2h6.4a2,2 0 0 1 2,2v7.6a2,2 0 0 1-2,2H5.4a2,2 0 0 1-2-2z",
            "M15.6,11.2l4.2-2.4v6.4l-4.2-2.4z",
        )
    }
    val MicOff: ImageVector by lazy { icon("MicOff", 2f, false, "M9,9V6a3,3 0 0 1 6,0v5", "M5,11a7,7 0 0 0 10.4,6.1", "M12,18v3", "M4,4l16,16") }
    val Block: ImageVector by lazy { icon("Block", 2f, false, "M21,12a9,9 0 1 1-18,0a9,9 0 1 1 18,0z", "M6,18L18,6") }
    val Login: ImageVector by lazy { icon("Login", 2f, false, "M14,4h5v16h-5", "M3,12h11", "M10.4,8.6L14,12l-3.6,3.4") }
    val Logout: ImageVector by lazy { icon("Logout", 2f, false, "M10,4H5v16h5", "M21,12H10", "M13.6,8.6L10,12l3.6,3.4") }
    val Phone: ImageVector by lazy { icon("Phone", 2f, false, "M7.6,3.6h8.8v16.8H7.6z", "M11,17.6h2") }
    val SwapVert: ImageVector by lazy { icon("SwapVert", 2f, false, "M8,4v16M5,17l3,3 3-3", "M16,20V4M13,7l3-3 3,3") }
    val ThumbDown: ImageVector by lazy { icon("ThumbDown", 2f, false, "M", "9", ",", "4", "h", "8", "a", "2", ",", "2", " ", "0", " ", "0", " ", "1", " ", "2", ",", "2", "v", "6", "a", "2", ",", "2", " ", "0", " ", "0", " ", "1", "-", "2", ",", "2", "h", "-", "3", "l", "-", "1", ",", "6", "a", "2", ",", "2", " ", "0", " ", "0", " ", "1", "-", "4", ",", "0", "v", "-", "6", "H", "6", "a", "2", ",", "2", " ", "0", " ", "0", " ", "1", "-", "2", "-", "2", "V", "6", "a", "2", ",", "2", " ", "0", " ", "0", " ", "1", " ", "2", "-", "2", "z") }
    val NorthWest: ImageVector by lazy { icon("NorthWest", 2f, false, "M6,6h9M6,6v9", "M6,6l12,12") }
    val Explore: ImageVector by lazy { icon("Explore", 2f, false, "M21,12a9,9 0 1 1-18,0a9,9 0 1 1 18,0z", "M15.6,8.4l-2.2,5-5,2.2 2.2-5z") }
    val BugReport: ImageVector by lazy { icon("BugReport", 2f, false, "M8.4,8h7.2v8a3.6,3.6 0 0 1-7.2,0z", "M12,4v4M4,10h4.4M15.6,10H20M4,16h4.4M15.6,16H20") }
    val Lan: ImageVector by lazy { icon("Lan", 2f, false, "M3.6,3.6h5v5h-5z", "M15.4,3.6h5v5h-5z", "M9.6,15.4h4.8v5H9.6z", "M6.1,8.6v3h11.8v-3M12,11.6v3.8") }
    val Dns: ImageVector by lazy { icon("Dns", 2f, false, "M4,6h16v5H4z", "M4,13h16v5H4z", "M7,8.5h.01M7,15.5h.01") }
    val Memory: ImageVector by lazy { icon("Memory", 2f, false, "M6.4,6.4h11.2v11.2H6.4z", "M9.6,9.6h4.8v4.8H9.6z", "M9,6.4V3M15,6.4V3M9,21v-3M15,21v-3M6.4,9H3M6.4,15H3M21,9h-3M21,15h-3") }
    val HighQuality: ImageVector by lazy { icon("HighQuality", 2f, false, "M3.6,5.4h16.8v13.2H3.6z", "M8,9.4v5.2M8,12h2.8v2.6M10.8,9.4v5.2", "M17.4,11a1.6,1.6 0 1 1-3.2,0a1.6,1.6 0 0 1 3.2,0zM14.2,14.6l3.4-1.4") }
    val Bedtime: ImageVector by lazy { icon("Bedtime", 2f, false, "M", "2", "0", ".", "4", ",", "1", "3", ".", "6", "A", "8", ".", "4", ",", "8", ".", "4", " ", "0", " ", "1", " ", "1", " ", "1", "0", ".", "4", ",", "3", ".", "6", "a", "6", ".", "8", ",", "6", ".", "8", " ", "0", " ", "0", " ", "0", " ", "1", "0", ",", "1", "0", "z") }
    val BookmarkAdd: ImageVector by lazy { icon("BookmarkAdd", 2f, false, "M6.4,4h11.2v16.4L12,16.6 6.4,20.4z", "M12,7v5M9.5,9.5h5") }
    val BookmarkRemove: ImageVector by lazy { icon("BookmarkRemove", 2f, false, "M6.4,4h11.2v16.4L12,16.6 6.4,20.4z", "M9.5,9.5h5") }
    val AllInclusive: ImageVector by lazy { icon("AllInclusive", 2f, false, "M", "7", ".", "4", ",", "1", "2", "a", "2", ".", "6", ",", "2", ".", "6", " ", "0", " ", "1", " ", "1", " ", "2", ".", "6", "-", "2", ".", "6", "c", "0", ",", "2", ".", "6", " ", "2", ".", "6", ",", "5", ".", "2", " ", "5", ".", "2", ",", "5", ".", "2", "a", "2", ".", "6", ",", "2", ".", "6", " ", "0", " ", "1", " ", "0", " ", "0", "-", "5", ".", "2", "c", "-", "2", ".", "6", ",", "0", "-", "5", ".", "2", ",", "2", ".", "6", "-", "5", ".", "2", ",", "5", ".", "2", "A", "2", ".", "6", ",", "2", ".", "6", " ", "0", " ", "1", " ", "1", " ", "7", ".", "4", ",", "1", "2", "z") }
    val MenuBook: ImageVector by lazy { icon("MenuBook", 2f, false, "M12,6.4C10,4.8 7,4.4 4,4.6v13c3-.2 6,.2 8,1.8 2-1.6 5-2 8-1.8v-13c-3-.2-6,.2-8,1.8z", "M12,6.4v13") }
    val RadioChecked: ImageVector by lazy { icon("RadioChecked", 2f, false, "M21,12a9,9 0 1 1-18,0a9,9 0 1 1 18,0z", "M15,12a3,3 0 1 1-6,0a3,3 0 1 1 6,0z") }

    val Sort: ImageVector by lazy { icon("Sort", 2f, false, "M4 7h13M4 12h9M4 17h5", "M18 8v11M15.5 16.5L18 19l2.5-2.5") }
    val Equalizer: ImageVector by lazy { icon("Equalizer", 2f, false, "M6 20V10M12 20V4M18 20v-7") }
}
