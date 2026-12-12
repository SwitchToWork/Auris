package com.pebblify.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pebblify.data.halloffame.HallOfFame
import com.pebblify.data.halloffame.HofMember
import com.pebblify.ui.pebble.PebbleDim
import com.pebblify.ui.pebble.PebbleType
import com.pebblify.ui.pebble.pebble

/**
 * Everyone who helped build Pebblify.
 *
 * Drawn the way the You tab is drawn — the same wash behind it, the same cards with a
 * hairline, the same type scale. It was built from the palette but not from the layout,
 * so it read as a different app's page wearing the right colours.
 *
 * Seven taps on the version line at the bottom is the way in to the editor, which is
 * where it lives in the source this came from.
 */
@Composable
fun HallOfFameScreen(
    hof: HallOfFame,
    versionName: String,
    onBack: () -> Unit,
) {
    var openId by remember { mutableStateOf<String?>(null) }
    var taps by remember { mutableStateOf(0) }
    var signingIn by remember { mutableStateOf(false) }

    val open = openId?.let { id -> hof.members.firstOrNull { it.id == id } }

    // Its own window.
    //
    // About is drawn inside a vertically scrolling column, so anything here that asks
    // for the parent's height — fillMaxSize — or scrolls itself is measured against
    // infinity and throws. The redesign dropped this wrapper and brought the crash
    // back; the version that opened had it.
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onBack,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
    androidx.compose.material3.Surface(color = pebble.bg) {
    Box(Modifier.fillMaxSize()) {
        if (signingIn) {
            SignIn(onCancel = { signingIn = false }, onSignedIn = { signingIn = false })
            return@Box
        }
        // The same wash the You tab wears: the accent, blurred, behind everything.
        Box(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(pebble.accent.copy(alpha = 0.10f)),
        )

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState()),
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
                Column {
                    Text(
                        if (open != null) open.name else "Hall of Fame",
                        style = PebbleType.title,
                        fontWeight = FontWeight.SemiBold,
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
                if (hof.admin) {
                    Spacer(Modifier.height(14.dp))
                    AdminAction("Remove ${open.name}", danger = true) {
                        hof.remove(open.id)
                        openId = null
                    }
                }
            } else {
                hof.members.forEach { member ->
                    key(member.id) {
                        MemberCard(member) { openId = member.id }
                    }
                }
                if (hof.admin) {
                    Spacer(Modifier.height(14.dp))
                    AdminAction("Add a person") {
                        hof.add(
                            HofMember(
                                id = java.util.UUID.randomUUID().toString(),
                                name = "New person",
                                about = "Tap to edit",
                            ),
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            // Seven taps, on the version line.
            //
            // The same gesture as the source, in the same place, and quiet until it
            // is half done: from the fourth tap it says how many are left.
            Text(
                text = when {
                    hof.admin -> "$versionName \u2014 admin"
                    taps in 1..6 -> "$versionName \u2014 ${7 - taps} more"
                    else -> versionName
                },
                style = PebbleType.caption,
                color = pebble.muted,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        taps += 1
                        if (taps >= 7) {
                            taps = 0
                            if (hof.admin) hof.lock() else signingIn = true
                        }
                    }
                    .padding(horizontal = PebbleDim.gutter, vertical = 18.dp),
            )
        }
    }
    }
    }
}

/** An admin-only button, drawn like the cards around it. */
@Composable
private fun AdminAction(label: String, danger: Boolean = false, onClick: () -> Unit) {
    Text(
        text = label,
        style = PebbleType.row,
        fontWeight = FontWeight.SemiBold,
        color = if (danger) pebble.danger else pebble.accent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PebbleDim.gutter)
            .clip(RoundedCornerShape(PebbleDim.panel))
            .clickable(onClick = onClick)
            .background(pebble.card)
            .border(1.dp, pebble.hair, RoundedCornerShape(PebbleDim.panel))
            .padding(horizontal = PebbleDim.cardPad, vertical = 14.dp),
    )
}

@Composable
private fun MemberCard(member: HofMember, onClick: () -> Unit) {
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
        Face(member, 48.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                member.name,
                style = PebbleType.row,
                fontWeight = FontWeight.SemiBold,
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(PebbleDim.panel))
                .background(pebble.card)
                .border(1.dp, pebble.hair, RoundedCornerShape(PebbleDim.panel))
                .padding(horizontal = PebbleDim.cardPad, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Face(member, 76.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    member.name,
                    style = PebbleType.title,
                    fontWeight = FontWeight.SemiBold,
                    color = pebble.ink,
                )
                if (member.handle.isNotBlank()) {
                    Text("@${member.handle}", style = PebbleType.caption, color = pebble.muted)
                }
            }
        }

        if (member.about.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Tile {
                Text(member.about, style = PebbleType.row, color = pebble.ink)
            }
        }

        if (member.helped.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Tile {
                Text("What they did", style = PebbleType.section, color = pebble.ink)
                Spacer(Modifier.height(8.dp))
                member.helped.forEach { line ->
                    Text("\u2022 $line", style = PebbleType.row, color = pebble.muted)
                }
            }
        }
    }
}

/** The card the You tab uses: panel radius, card fill, one hairline. */
@Composable
private fun Tile(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PebbleDim.panel))
            .background(pebble.card)
            .border(1.dp, pebble.hair, RoundedCornerShape(PebbleDim.panel))
            .padding(horizontal = PebbleDim.cardPad, vertical = 16.dp),
        content = content,
    )
}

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

/**
 * The admin sign-in.
 *
 * The same credentials as the source, because that is the password the listener
 * already knows.
 */
@Composable
private fun SignIn(onCancel: () -> Unit, onSignedIn: () -> Unit) {
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(pebble.bg)
            .statusBarsPadding(),
    ) {
        Column(Modifier.padding(PebbleDim.gutter)) {
            Text("Admin", style = PebbleType.title, fontWeight = FontWeight.SemiBold, color = pebble.ink)
            Spacer(Modifier.height(4.dp))
            Text(
                if (wrong) "That is not it." else "Sign in to edit the list.",
                style = PebbleType.caption,
                color = if (wrong) pebble.danger else pebble.muted,
            )
            Spacer(Modifier.height(20.dp))
            Field("Name", user) { user = it; wrong = false }
            Spacer(Modifier.height(10.dp))
            Field("Password", pass, secret = true) { pass = it; wrong = false }
            Spacer(Modifier.height(22.dp))
            Row {
                Text(
                    "Cancel",
                    style = PebbleType.row,
                    color = pebble.muted,
                    modifier = Modifier.clickable(onClick = onCancel).padding(8.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Sign in",
                    style = PebbleType.row,
                    fontWeight = FontWeight.SemiBold,
                    color = pebble.accent,
                    modifier = Modifier
                        .clickable {
                            if (HallOfFame.signIn(user.trim(), pass)) onSignedIn() else wrong = true
                        }
                        .padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun Field(label: String, value: String, secret: Boolean = false, onChange: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PebbleDim.panel))
            .background(pebble.card)
            .border(1.dp, pebble.hair, RoundedCornerShape(PebbleDim.panel))
            .padding(horizontal = PebbleDim.cardPad, vertical = 12.dp),
    ) {
        Text(label, style = PebbleType.caption, color = pebble.muted)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = PebbleType.row.copy(color = pebble.ink),
            cursorBrush = SolidColor(pebble.accent),
            visualTransformation = if (secret) {
                androidx.compose.ui.text.input.PasswordVisualTransformation()
            } else {
                androidx.compose.ui.text.input.VisualTransformation.None
            },
        )
    }
}
