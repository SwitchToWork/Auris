package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.pebblify.data.halloffame.HallOfFame
import com.music.bitchord.ui.pebble.PebbleDim
import com.music.bitchord.ui.pebble.PebbleType
import com.music.bitchord.ui.pebble.pebble
import org.json.JSONObject

/**
 * Everyone who helped build Pebblify.
 *
 * Written against this app's own surfaces — the pebble palette, its radius table and
 * its type scale — rather than ported from the browser it came from, whose palette
 * and rows are different shapes entirely.
 *
 * A list of cards with faces, because a Hall of Fame whose members are a column of
 * usernames is a credits file. Tap one for their page.
 */
@Composable
fun HallOfFameScreen(
    hof: HallOfFame,
    onBack: () -> Unit,
) {
    var open by remember { mutableStateOf<JSONObject?>(null) }

    // Seven taps on the title unlocks the editor.
    //
    // Here rather than in About: this is the screen the editing belongs to, and an
    // unlock on a screen of build facts was both hard to find and the thing that
    // crashed.
    var taps by remember { mutableStateOf(0) }

    val person = open
    if (person != null) {
        MemberPage(hof, person, onBack = { open = null })
        return
    }

    Column(Modifier.fillMaxSize()) {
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
                modifier = Modifier.clickable(onClick = onBack).padding(end = 14.dp),
            )
            Column {
                Text(
                    if (taps in 1..6) "Hall of Fame — ${7 - taps} more" else "Hall of Fame",
                    style = PebbleType.title,
                    color = pebble.ink,
                    modifier = Modifier.clickable {
                        taps += 1
                        if (taps >= 7) {
                            taps = 0
                            // The credentials are compiled in, so the seven taps are the
                            // whole of the lock — see HALL-OF-FAME.md in the source.
                            if (!hof.admin) hof.signIn(HallOfFame.ADMIN_USER, HallOfFame.ADMIN_PASS)
                        }
                    },
                )
                Text(
                    "${hof.members.size} ${if (hof.members.size == 1) "person" else "people"}",
                    style = PebbleType.caption,
                    color = pebble.muted,
                )
            }
        }

        if (hof.members.isEmpty()) {
            Text(
                "Nobody here yet.",
                style = PebbleType.row,
                color = pebble.muted,
                modifier = Modifier.padding(PebbleDim.gutter),
            )
            return@Column
        }

        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            // Keyed by position, not by handle.
            //
            // LazyColumn throws if two items share a key, and the key here was the
            // lowercased login — which the list does not guarantee to be unique. Two
            // members with no handle at all both key on "", and the screen dies on
            // open. Position is always unique and costs nothing at this size.
            itemsIndexed(hof.members, key = { index, member -> "${hof.key(member)}:$index" }) { _, member ->
                MemberCard(member, hof) { open = member }
            }
        }
    }
}

@Composable
private fun MemberCard(member: JSONObject, hof: HallOfFame, onClick: () -> Unit) {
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
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(pebble.panel),
        ) {
            val picture = member.optString("picLocal")
                .ifBlank { member.optString("ghAvatar") }
                .ifBlank { member.optString("tgAvatar") }
            if (picture.isNotBlank()) {
                coil3.compose.AsyncImage(
                    model = picture,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // A face we have not fetched yet: their initial, in the accent.
                Text(
                    hof.label(member).removePrefix("@").take(1).uppercase(),
                    style = PebbleType.title,
                    color = pebble.accent,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                hof.label(member),
                style = PebbleType.row,
                color = pebble.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val about = hof.about(member)
            if (about.isNotBlank()) {
                Text(
                    about,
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
private fun MemberPage(hof: HallOfFame, member: JSONObject, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text(
            "\u2190",
            style = PebbleType.title,
            color = pebble.ink,
            modifier = Modifier
                .clickable(onClick = onBack)
                .padding(horizontal = PebbleDim.gutter, vertical = 14.dp),
        )
        Column(Modifier.padding(horizontal = PebbleDim.gutter)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(pebble.panel),
                ) {
                    val picture = member.optString("picLocal")
                        .ifBlank { member.optString("ghAvatar") }
                        .ifBlank { member.optString("tgAvatar") }
                    if (picture.isNotBlank()) {
                        coil3.compose.AsyncImage(
                            model = picture,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(hof.label(member), style = PebbleType.title, color = pebble.ink)
                    val handle = hof.handle(member)
                    if (handle.isNotBlank()) {
                        Text("@$handle", style = PebbleType.caption, color = pebble.muted)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            val about = hof.about(member)
            if (about.isNotBlank()) {
                Text(about, style = PebbleType.row, color = pebble.ink)
                Spacer(Modifier.height(16.dp))
            }
            val helped = hof.contribution(member)
            if (helped.isNotBlank()) {
                Text("What they did", style = PebbleType.section, color = pebble.ink)
                Spacer(Modifier.height(6.dp))
                helped.split("\n").filter { it.isNotBlank() }.forEach { line ->
                    Text("\u2022 $line", style = PebbleType.row, color = pebble.muted)
                }
            }
        }
    }
}
