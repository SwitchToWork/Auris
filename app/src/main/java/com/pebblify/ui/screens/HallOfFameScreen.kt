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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pebblify.data.halloffame.HallOfFame
import com.pebblify.data.halloffame.HofMember
import com.pebblify.ui.pebble.PebbleDim
import com.pebblify.ui.pebble.PebbleType
import com.pebblify.ui.pebble.PebbleWash
import com.pebblify.ui.pebble.pebble
import java.util.UUID

/**
 * Everyone who helped build Pebblify.
 *
 * The same place as the rest of the app: the You tab's wash behind it, its cards with a
 * hairline, its type scale and its padding. An earlier version used the palette without
 * the layout, which is why it read as another app's page wearing the right colours.
 *
 * It is a dialog rather than a child of About, because About is drawn inside a
 * vertically scrolling column — anything here that asks for the full height or scrolls
 * itself is measured against infinity and throws.
 *
 * Everyone sees the list. Seven taps on the version line at the bottom opens the
 * sign-in, and the controls appear once it is answered.
 */
@Composable
fun HallOfFameScreen(
    hof: HallOfFame,
    versionName: String,
    /** Opened from the seven taps in About, so it asks for the password at once. */
    startSigningIn: Boolean = false,
    onBack: () -> Unit,
) {
    var openId by remember { mutableStateOf<String?>(null) }
    var taps by remember { mutableStateOf(0) }
    var signingIn by remember { mutableStateOf(startSigningIn && !hof.admin) }

    val open = openId?.let { id -> hof.members.firstOrNull { it.id == id } }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onBack,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        androidx.compose.material3.Surface(color = pebble.bg) {
            PebbleWash(cover = null, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize()) {
                    if (signingIn) {
                        SignIn(
                            onCancel = { signingIn = false },
                            // The check passed — now actually grant it.
                            //
                            // This only closed the screen. The password was verified
                            // and admin was never set, so the right credentials were
                            // accepted and the controls still never appeared.
                            onSignedIn = {
                                hof.unlock()
                                signingIn = false
                            },
                        )
                    } else {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Header(
                                title = open?.name ?: "Hall of Fame",
                                subtitle = open?.let { it.handle.ifBlank { "Supporter" } }
                                    ?: "${hof.members.size} ${
                                        if (hof.members.size == 1) "person" else "people"
                                    }",
                                onBack = { if (open != null) openId = null else onBack() },
                            )

                            if (open != null) {
                                if (hof.admin) {
                                    // The fields are inputs, not labels — the source
                                    // lets you edit a person where you are reading them.
                                    EditPage(
                                        member = open,
                                        onChange = { edited -> hof.save(hof.members.map {
                                            if (it.id == edited.id) edited else it
                                        }) },
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    Action("Remove ${open.name}", danger = true) {
                                        hof.remove(open.id)
                                        openId = null
                                    }
                                } else {
                                    MemberPage(open)
                                }
                            } else {
                                hof.members.forEach { member ->
                                    key(member.id) {
                                        MemberCard(member) { openId = member.id }
                                    }
                                }
                                if (hof.admin) {
                                    Spacer(Modifier.height(14.dp))
                                    Action(
                                        when {
                                            hof.syncing -> "Working\u2026"
                                            else -> "Publish this list"
                                        },
                                    ) { hof.publish() }
                                    Spacer(Modifier.height(8.dp))
                                    Action("Refresh from the channel") { hof.refresh() }
                                    Spacer(Modifier.height(8.dp))
                                    Action("Fetch names and pictures") { hof.hydrate(force = true) }
                                    hof.syncError?.let { message ->
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            message,
                                            style = PebbleType.caption,
                                            color = pebble.danger,
                                            modifier = Modifier.padding(
                                                horizontal = PebbleDim.gutter,
                                            ),
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Action("Add a person") {
                                        hof.add(
                                            HofMember(
                                                id = UUID.randomUUID().toString(),
                                                name = "New person",
                                                about = "Tap to edit",
                                            ),
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(30.dp))

                            // The way in, on the version line.
                            //
                            // The whole strip is the target, not the words: the click
                            // was inside the padding, so most taps on a line this thin
                            // landed beside it and nothing happened.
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
                                    .padding(horizontal = PebbleDim.gutter, vertical = 22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(title: String, subtitle: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PebbleDim.gutter, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "\u2190",
            style = PebbleType.title,
            color = pebble.ink,
            modifier = Modifier.clickable(onClick = onBack).padding(end = 16.dp),
        )
        Column {
            Text(
                title,
                style = PebbleType.title,
                fontWeight = FontWeight.SemiBold,
                color = pebble.ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = PebbleType.caption, color = pebble.muted)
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

/**
 * A person, editable.
 *
 * Every change is written through on the keystroke, so there is no Save to forget and
 * nothing to lose by backing out.
 */
@Composable
private fun EditPage(member: HofMember, onChange: (HofMember) -> Unit) {
    Column(Modifier.padding(horizontal = PebbleDim.gutter)) {
        Tile {
            Text("Name", style = PebbleType.caption, color = pebble.muted)
            BasicTextField(
                value = member.name,
                onValueChange = { onChange(member.copy(name = it)) },
                singleLine = true,
                textStyle = PebbleType.title.copy(color = pebble.ink),
                cursorBrush = SolidColor(pebble.accent),
            )
            Spacer(Modifier.height(14.dp))
            Text("Handle", style = PebbleType.caption, color = pebble.muted)
            BasicTextField(
                value = member.handle,
                onValueChange = { onChange(member.copy(handle = it)) },
                singleLine = true,
                textStyle = PebbleType.row.copy(color = pebble.ink),
                cursorBrush = SolidColor(pebble.accent),
            )
            Spacer(Modifier.height(14.dp))
            Text("About", style = PebbleType.caption, color = pebble.muted)
            BasicTextField(
                value = member.about,
                onValueChange = { onChange(member.copy(about = it)) },
                textStyle = PebbleType.row.copy(color = pebble.ink),
                cursorBrush = SolidColor(pebble.accent),
            )
            Spacer(Modifier.height(14.dp))
            Text("What they did \u2014 one per line", style = PebbleType.caption, color = pebble.muted)
            BasicTextField(
                value = member.helped.joinToString("\n"),
                onValueChange = { text ->
                    onChange(member.copy(helped = text.split("\n")))
                },
                textStyle = PebbleType.row.copy(color = pebble.ink),
                cursorBrush = SolidColor(pebble.accent),
            )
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
            Tile { Text(member.about, style = PebbleType.row, color = pebble.ink) }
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
private fun Action(label: String, danger: Boolean = false, onClick: () -> Unit) {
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
private fun Face(member: HofMember, size: Dp) {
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

/** The admin sign-in: the same credentials as the source. */
@Composable
private fun SignIn(onCancel: () -> Unit, onSignedIn: () -> Unit) {
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(PebbleDim.gutter),
    ) {
        Text(
            "Admin",
            style = PebbleType.title,
            fontWeight = FontWeight.SemiBold,
            color = pebble.ink,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (wrong) "That is not it." else "Sign in to edit the list.",
            style = PebbleType.caption,
            color = if (wrong) pebble.danger else pebble.muted,
        )
        Spacer(Modifier.height(22.dp))
        Field("Name", user) { user = it; wrong = false }
        Spacer(Modifier.height(12.dp))
        Field("Password", pass, secret = true) { pass = it; wrong = false }
        Spacer(Modifier.height(24.dp))
        Row {
            Text(
                "Cancel",
                style = PebbleType.row,
                color = pebble.muted,
                modifier = Modifier
                    .clip(RoundedCornerShape(PebbleDim.panel))
                    .clickable(onClick = onCancel)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                "Sign in",
                style = PebbleType.row,
                fontWeight = FontWeight.SemiBold,
                color = pebble.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(PebbleDim.panel))
                    .clickable {
                        if (HallOfFame.signIn(user.trim(), pass)) onSignedIn() else wrong = true
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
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
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
        )
    }
}
