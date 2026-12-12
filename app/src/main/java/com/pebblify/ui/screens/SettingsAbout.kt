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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.produceState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.text.style.TextOverflow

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

    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        // Who made this, as a card at the top — the same shape as everything else in
        // the app, with the picture, the role and the way to reach them.
        SettingsGroup(header = "Creator") {
            CreatorRow(onClick = { openTelegram(context) })
        }

        // ── This build ────────────────────────────────────────────
        //
        // Written for someone reporting a bug: version, build type, what it runs
        // on and which commit it came from. That is the list a maintainer asks
        // for, and asking a listener to find it is how reports arrive without
        // it.
        // The support channel, as a card with its own Join — the source has this at
        // the top of About, and it is the one row most likely to be wanted.
        //
        // Without a member count. The source shows "22 members, 8 online", which is a
        // live number from a bot; printing one here would be inventing it, and a stale
        // number on a support card is worse than none.
        SettingsGroup(header = "Support") {
            // The channel's own page is the source of its name, picture and member line.
            val channel by produceState<com.pebblify.data.TelegramChannel?>(null) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.pebblify.data.fetchTelegramChannel()
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openLink(context, com.pebblify.data.TELEGRAM_CHANNEL_URL) }
                    .padding(horizontal = PebbleDim.gutter, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(pebble.soft),
                    contentAlignment = Alignment.Center,
                ) {
                    val photo = channel?.photoUrl
                    if (photo != null) {
                        coil3.compose.AsyncImage(
                            model = photo,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(PebblifyIcons.Forum, contentDescription = null, tint = pebble.accentDeep)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        channel?.title ?: "WorkFluentlySupport",
                        style = PebbleType.row,
                        fontWeight = FontWeight.SemiBold,
                        color = pebble.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        // Telegram's own wording while it lasts; the handle until it
                        // arrives, which needs no network at all.
                        channel?.members ?: "Ask a question or report a bug",
                        style = PebbleType.caption,
                        color = pebble.muted,
                    )
                }
                Text(
                    "Join",
                    style = PebbleType.row,
                    fontWeight = FontWeight.SemiBold,
                    color = pebble.accent,
                )
            }
        }

        // Contact and legal, as the source lays them out: every way to reach the
        // project, then what it is built on. One row each, opening in the browser.
        SettingsGroup(header = "Contact") {
            AboutLine(
                icon = PebblifyIcons.Forum,
                label = "Telegram",
                value = "@WorkFluentlySupport",
                modifier = Modifier.clickable { openLink(context, TELEGRAM_URL) },
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Person,
                label = "Owned by",
                value = "MockUpToAlive",
                modifier = Modifier.clickable { openLink(context, GITHUB_URL) },
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Globe,
                label = "Website",
                value = "github.com/SwitchToWork/Pebblify",
                modifier = Modifier.clickable { openLink(context, GITHUB_URL) },
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Build,
                label = "GitHub",
                value = "Source code & Issues",
                modifier = Modifier.clickable { openLink(context, GITHUB_URL) },
            )
        }

        SettingsGroup(header = "Legal") {
            AboutLine(
                icon = PebblifyIcons.Album,
                label = "Licence",
                value = "GNU GPL v3",
                modifier = Modifier.clickable { openLink(context, LICENSE_URL) },
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.PlaylistAdd,
                label = "NewPipeExtractor",
                value = "github.com/TeamNewPipe",
                modifier = Modifier.clickable { openLink(context, NEWPIPE_URL) },
            )
        }

        SettingsGroup(header = "This build") {
            // Seven taps here opens the Hall of Fame and asks for the password.
            //
            // A plain build number. The seven taps that used to open the Hall of Fame
            // went with it.
            AboutLine(
                icon = PebblifyIcons.Album,
                label = "Version",
                value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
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

/** Opens the creator's Telegram, or does nothing when there is no app for it. */
private fun openTelegram(context: android.content.Context) {
    runCatching {
        context.startActivity(
            android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse(CREATOR_URL),
            ),
        )
    }
}

private const val CREATOR_URL = "https://t.me/WorkFluentlySupport"
private const val TELEGRAM_URL = "https://t.me/WorkFluentlySupport"
private const val GITHUB_URL = "https://github.com/SwitchToWork/Pebblify"
private const val LICENSE_URL = "https://github.com/SwitchToWork/Pebblify/blob/main/License"
private const val NEWPIPE_URL = "https://github.com/TeamNewPipe/NewPipeExtractor"

/** Opens a link, or does nothing when no app can take it. */
private fun openLink(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)),
        )
    }
}

/**
 * The creator, as a card.
 *
 * Picture, name, what they do, and the mark of the place the row opens. The role line is
 * the source's own wording, because it is a description of a person rather than of the
 * app and should not be reworded.
 */
@Composable
private fun CreatorRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PebbleDim.gutter, vertical = 5.dp)
            .clip(RoundedCornerShape(PebbleDim.panel))
            .clickable(onClick = onClick)
            .background(pebble.card)
            .border(1.dp, pebble.hair, RoundedCornerShape(PebbleDim.panel))
            .padding(horizontal = PebbleDim.cardPad, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(com.pebblify.R.drawable.dev_avatar),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("CREATOR", style = PebbleType.caption, color = pebble.muted)
            Text(
                "BonkerUnkil (Bonki)",
                style = PebbleType.row,
                fontWeight = FontWeight.SemiBold,
                color = pebble.ink,
            )
            Text(
                "Age 20 \u00b7 Prompt Engineering \u00b7 Android Debugging \u00b7 UI/UX Designer",
                style = PebbleType.caption,
                color = pebble.muted,
            )
        }
        Icon(PebblifyIcons.Forum, contentDescription = null, tint = pebble.accent)
    }
}
