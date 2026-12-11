package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.halloffame.HallOfFame
import com.music.bitchord.data.halloffame.HofMember
import com.music.bitchord.ui.pebble.PebbleDim
import com.music.bitchord.ui.pebble.PebbleType
import com.music.bitchord.ui.pebble.pebble
import androidx.compose.runtime.key

/**
 * Everyone who helped build Pebblify.
 *
 * Written from scratch rather than ported. Three faults killed the version this
 * replaces: a `remember` inside a conditional, a cast that could fail, and a list key
 * that could repeat. All three are structurally impossible here — the store is created
 * by the caller, the members are typed, and the key is an id that is generated once and
 * never changes.
 */
@Composable
fun HallOfFameScreen(
    hof: HallOfFame,
    onBack: () -> Unit,
) {
    var openId by remember { mutableStateOf<String?>(null) }
    var taps by remember { mutableStateOf(0) }

    // Resolved from the id every frame, so a member removed while their page is open
    // simply closes rather than pointing at something gone.
    val open = openId?.let { id -> hof.members.firstOrNull { it.id == id } }

    // Its own window, not a child of About.
    //
    // About is drawn inside a vertically scrolling column, and everything built for
    // this page assumed it owned the screen: a lazy list threw on the infinite height,
    // and replacing it only moved the same fault to fillMaxSize. A dialog owns its own
    // bounds, so there is no constraint to fight and no class of fault left.
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onBack,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
    androidx.compose.material3.Surface(color = pebble.bg) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PebbleDim.gutter, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "\u2190",
                style = PebbleType.title,
                color = pebble.ink,
                modifier = Modifier
                    .clickable { if (open != null) openId = null else onBack() }
                    .padding(end = 14.dp),
            )
            Column(
                Modifier.clickable {
                    if (open != null) return@clickable
                    taps += 1
                    if (taps >= 7) {
                        taps = 0
                        hof.unlock()
                    }
                },
            ) {
                Text(
                    if (open != null) {
                        open.name
                    } else if (taps in 1..6) {
                        "Hall of Fame — ${7 - taps} more"
                    } else {
                        "Hall of Fame"
                    },
                    style = PebbleType.title,
                    color = pebble.ink,
                )
                Text(
                    if (open != null) {
                        open.handle.ifBlank { "Supporter" }
                    } else {
                        "${hof.members.size} ${if (hof.members.size == 1) "person" else "people"}"
                    },
                    style = PebbleType.caption,
                    color = pebble.muted,
                )
            }
        }

        if (open != null) {
            MemberPage(open)
        } else {
            // A plain column, not a LazyColumn.
            //
            // This page is drawn inside the settings page, which is already a
            // vertically scrolling column. A lazy list measured inside one is given
            // infinite height and throws — that is the crash, and it was never the
            // remember or the keys.
            //
            // A credits list is a handful of people. Nothing here needs recycling.
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) {
                hof.members.forEach { member ->
                    key(member.id) {
                        MemberCard(member) { openId = member.id }
                    }
                }
            }
        }
    }
    }
    }
}

@Composable
private fun MemberCard(member: HofMember, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PebbleDim.gutter, vertical = 5.dp)
            .clip(RoundedCornerShape(PebbleDim.panel))
            .background(pebble.card)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Face(member, 52.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                member.name,
                style = PebbleType.row,
                color = pebble.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (member.about.isNotBlank()) {
                Text(
                    member.about,
                    style = PebbleType.caption,
                    color = pebble.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MemberPage(member: HofMember) {
    Column(Modifier.padding(horizontal = PebbleDim.gutter)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Face(member, 84.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(member.name, style = PebbleType.title, color = pebble.ink)
                if (member.handle.isNotBlank()) {
                    Text("@${member.handle}", style = PebbleType.caption, color = pebble.muted)
                }
            }
        }
        if (member.about.isNotBlank()) {
            Spacer(Modifier.height(18.dp))
            Text(member.about, style = PebbleType.row, color = pebble.ink)
        }
        if (member.helped.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Text("What they did", style = PebbleType.section, color = pebble.ink)
            Spacer(Modifier.height(6.dp))
            member.helped.forEach { line ->
                Text("\u2022 $line", style = PebbleType.row, color = pebble.muted)
            }
        }
    }
}

/** Their picture, or their initial in the accent while there isn't one. */
@Composable
private fun Face(member: HofMember, size: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(pebble.panel),
    ) {
        val picture = member.picture
        if (picture != null) {
            coil3.compose.AsyncImage(
                model = picture,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                member.name.take(1).uppercase(),
                style = PebbleType.title,
                color = pebble.accent,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}
