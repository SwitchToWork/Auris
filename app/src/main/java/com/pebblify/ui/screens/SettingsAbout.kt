/**
 * Convx Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.pebblify.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pebblify.BuildConfig
import com.pebblify.ui.pebble.PebbleDim
import com.pebblify.ui.pebble.PebblifyIcons
import com.pebblify.ui.pebble.PebbleType
import com.pebblify.ui.pebble.pebble
import android.os.Build
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableLongStateOf

/**
 * Who made this, and what they changed.
 *
 * Two things a listener wants when an app behaves differently from the one they
 * had: whose work it is, and a list of what moved. The second is written as
 * changes rather than features — "the bar is three tabs now" is a thing someone
 * notices, and a feature list would not answer the question they arrived with.
 */
@Composable
internal fun AboutAppPage() {
    val context = LocalContext.current

    // Above the Column, at function scope.
    //
    // The early return was written inside Column's content lambda, where 'return' is
    // not allowed at all — the page could not compile, let alone open. Anything that
    // has to leave the function early belongs here.
    val appContext = context.applicationContext
    val hof = remember(appContext) {
        (appContext as? android.app.Application)?.let {
            com.pebblify.data.halloffame.HallOfFame(it)
        }
    }
    var showHof by remember { mutableStateOf(false) }
    var versionTaps by remember { mutableStateOf(0) }
    var lastTapAt by remember { mutableLongStateOf(0L) }
    var askAdmin by remember { mutableStateOf(false) }
    if (showHof && hof != null) {
        com.pebblify.ui.screens.HallOfFameScreen(
            hof = hof,
            versionName = BuildConfig.VERSION_NAME,
            onBack = { showHof = false },
        )
        return
    }

    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        // ── This build ────────────────────────────────────────────
        //
        // Written for someone reporting a bug: version, build type, what it runs
        // on and which commit it came from. That is the list a maintainer asks
        // for, and asking a listener to find it is how reports arrive without
        // it.
        SettingsGroup(header = "Community") {
            AboutLine(
                icon = PebblifyIcons.Person,
                label = "Hall of Fame",
                value = "The people who built this",
                modifier = Modifier.clickable { if (hof != null) showHof = true },
            )
        }

        SettingsGroup(header = "Install count") {
            val counted = com.pebblify.data.InstallCounter.count
            AboutLine(
                icon = PebblifyIcons.Person,
                label = "Install count",
                // Only a number that was actually fetched. Never a guess.
                value = when {
                    // Honest first: nothing is sent, so there is nothing to count.
                    !com.pebblify.data.InstallCounter.configured -> "Not set up"
                    !com.pebblify.data.InstallCounter.optIn -> "Off"
                    counted != null -> "$counted installs"
                    com.pebblify.data.InstallCounter.unavailable -> "Unavailable"
                    else -> "Counting\u2026"
                },
                modifier = Modifier.clickable {
                    com.pebblify.data.InstallCounter.setEnabled(
                        !com.pebblify.data.InstallCounter.optIn,
                    )
                },
            )
        }

        SettingsGroup(header = "This build") {
            // Seven taps here opens the Hall of Fame and asks for the password.
            //
            // This is where a listener looks for a build number, so it is where the
            // gesture belongs. From the fourth tap it counts down rather than staying
            // silent, so it does not feel broken.
            AboutLine(
                icon = PebblifyIcons.Album,
                label = if (versionTaps in 1..6) {
                    "Version \u2014 ${7 - versionTaps} more"
                } else {
                    "Version"
                },
                value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                modifier = Modifier.clickable {
                    // Taps more than 2.5s apart start the count again.
                    //
                    // The source has this and I did not. Without it a slow, deliberate
                    // seven taps — which is how anyone actually taps a build number —
                    // never reaches seven, because the count keeps restarting from one.
                    val now = System.currentTimeMillis()
                    if (now - lastTapAt > 2500) versionTaps = 0
                    lastTapAt = now
                    versionTaps += 1
                    if (versionTaps >= 7) {
                        versionTaps = 0
                        if (hof != null) {
                            showHof = true
                            askAdmin = true
                        }
                    }
                },
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Build,
                label = "Build type",
                value = BuildConfig.BUILD_TYPE,
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Gear,
                label = "Package",
                value = context.packageName,
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Phone,
                label = "Android",
                value = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Display,
                label = "Device",
                value = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Layers,
                label = "Design language",
                value = "Pebble",
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Library,
                label = "Built on",
                value = "Pebblify 3.3",
            )
        }

        // ── Who made it ───────────────────────────────────────────
        SettingsGroup(header = "Developer") {
            AboutLine(
                icon = PebblifyIcons.Person,
                label = "pebble",
                value = "Design and build",
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Globe,
                label = "Source",
                value = "github.com/SwitchToWork/Pebblify",
            )
        }

        // ── What changed ──────────────────────────────────────────
        SettingsGroup(
            header = "What changed",
            footer = "Everything below is this build's own work, on top of Auris 3.3.",
        ) {
            Change("A design language of its own", "A tinted page, flat cards at three radii, one 20dp gutter, one type scale, and OneGitSans.")
            RowDivider()
            Change("Pitch black", "A fourth theme beside System, Light and Dark, with the page at true black for OLED panels.")
            RowDivider()
            Change("Three tabs", "Podcasts and Radio are gone from the bar. Home, Library and Search.")
            RowDivider()
            Change("Liquid Glass removed", "No frosted layer and no lens shader anywhere; the settings that tuned it are gone too.")
            RowDivider()
            Change("One icon set", "Roughly 150 glyphs drawn for this app at one optical weight — filled where Apple fills, stroked where it strokes. No Material, no borrowed assets.")
            RowDivider()
            Change("Now Playing rebuilt", "Apple's transport polygons on a 64dp accent disc, a 6dp meter, and a queue in one card.")
            RowDivider()
            Change("Detail rebuilt", "Left-aligned header, play-first action row, and the tracklist in a card.")
            RowDivider()
            Change("Rebranded", "Every display string, all sixteen translations, the launcher name and the version number.")
        }

        // ── The licence ───────────────────────────────────────────
        SettingsGroup(header = "Licence") {
            AboutLine(
                icon = PebblifyIcons.Shield,
                label = "GPL-3.0",
                value = "As the project it is built on",
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Made by pebble.",
            style = PebbleType.caption,
            color = pebble.muted,
            modifier = Modifier.padding(horizontal = PebbleDim.gutter, vertical = 6.dp),
        )
    }
}

/** A label on the left, a value on the right, one hairline between them. */
@Composable
private fun AboutLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = pebble.muted,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = PebbleType.row,
            color = pebble.ink,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = PebbleType.caption,
            color = pebble.muted,
        )
    }
}

/** One line of the changelog: what changed, then what it means. */
@Composable
private fun Change(title: String, detail: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(text = title, style = PebbleType.row, color = pebble.ink)
        Text(text = detail, style = PebbleType.caption, color = pebble.muted)
    }
}
