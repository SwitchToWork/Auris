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
    var editing by remember { mutableStateOf<HofMember?>(null) }

    editing?.let { person ->
        val exists = hof.members.any { it.id == person.id }
        EditSheet(
            member = person,
            isNew = !exists,
            onChange = { editing = it },
            onRemove = if (exists) {
                {
                    hof.remove(person.id)
                    editing = null
                    openId = null
                    hof.publish()
                }
            } else {
                null
            },
            onSave = {
                val list = if (exists) {
                    hof.members.map { if (it.id == person.id) person else it }
                } else {
                    hof.members + person
                }
                hof.save(list)
                editing = null
                // Save publishes, as the source's does.
                hof.publish()
            },
            onClose = { editing = null },
        )
        return
    }

    val open = openId?.let { id -> hof.members.firstOrNull { it.id == id } }

    // A pass a minute while the page is open, as the source does.
    //
    // Stopped when the page closes — a poll that outlives the screen is a background
    // network client nobody asked for.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000)
            runCatching { hof.refresh() }
        }
    }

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
                                subtitle = open?.let { it.login.ifBlank { "Supporter" } }
                                    ?: "${hof.members.size} ${
                                        if (hof.members.size == 1) "person" else "people"
                                    }",
                                onBack = { if (open != null) openId = null else onBack() },
                            )

                            if (open != null) {
                                MemberPage(open)
                                if (hof.admin) {
                                    Spacer(Modifier.height(14.dp))
                                    Action("Edit person") { editing = open }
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
                                        editing = HofMember(
                                            id = UUID.randomUUID().toString(),
                                            name = "",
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
                member.label,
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
 * The edit sheet, field for field from the source's fameEditSheet.
 *
 * Its six fields in its order, with its placeholders, its Remove and its Save. Save
 * publishes — the source's own behaviour, so an edit reaches everyone without a second
 * button to remember.
 *
 * A sheet rather than fields on the page: that is where the source puts it, and it keeps
 * the reading page a reading page.
 */
@Composable
private fun EditSheet(
    member: HofMember,
    isNew: Boolean,
    onChange: (HofMember) -> Unit,
    onRemove: (() -> Unit)?,
    onSave: () -> Unit,
    onClose: () -> Unit,
) {
    var problem by remember { mutableStateOf<String?>(null) }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        androidx.compose.material3.Surface(color = pebble.bg) {
            PebbleWash(cover = null, modifier = Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(PebbleDim.gutter),
                ) {
                    Text(
                        if (isNew) "Add to Hall of Fame" else "Edit person",
                        style = PebbleType.title,
                        fontWeight = FontWeight.SemiBold,
                        color = pebble.ink,
                    )
                    Spacer(Modifier.height(16.dp))

                    Field("GitHub username", member.login, "octocat") {
                        onChange(member.copy(login = it))
                        problem = null
                    }
                    Field("Telegram username", member.telegram, "username") {
                        onChange(member.copy(telegram = it))
                        problem = null
                    }
                    Field("Name", member.name, "") { onChange(member.copy(name = it)) }
                    Field(
                        "What did they contribute?",
                        member.helped.joinToString("\n"),
                        "",
                        multiline = true,
                    ) { onChange(member.copy(helped = it.split("\n"))) }
                    Field("About", member.about, "", multiline = true) {
                        onChange(member.copy(about = it))
                    }
                    Field("Contact", member.contact, "") { onChange(member.copy(contact = it)) }

                    problem?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, style = PebbleType.caption, color = pebble.danger)
                    }

                    Spacer(Modifier.height(20.dp))
                    Row {
                        onRemove?.let {
                            Text(
                                "Remove",
                                style = PebbleType.row,
                                fontWeight = FontWeight.SemiBold,
                                color = pebble.danger,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(PebbleDim.panel))
                                    .clickable(onClick = it)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(
                            "Save",
                            style = PebbleType.row,
                            fontWeight = FontWeight.SemiBold,
                            color = pebble.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(PebbleDim.panel))
                                .clickable {
                                    // The source's own rule.
                                    if (member.login.isBlank() &&
                                        member.telegram.isBlank() &&
                                        member.name.isBlank()
                                    ) {
                                        problem = "A name or a handle is needed"
                                    } else {
                                        onSave()
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * One person, the way the source draws them.
 *
 * Hero, then Handles, then the thank-you line and the contributions, then Contact.
 * Every section is the source's; only the shapes are this app's.
 */
@Composable
private fun MemberPage(member: HofMember) {
    Column(Modifier.padding(horizontal = PebbleDim.gutter)) {
        // Hero: the picture, the name, and what they do.
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Face(member, 92.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                member.label,
                style = PebbleType.title,
                fontWeight = FontWeight.SemiBold,
                color = pebble.ink,
            )
            if (member.about.isNotBlank()) {
                Spacer(Modifier.height(9.dp))
                Text(
                    member.about,
                    style = PebbleType.caption,
                    color = pebble.muted,
                )
            }
        }

        Section("Handles")
        if (member.telegram.isBlank() && member.login.isBlank()) {
            Tile { Text("No handles yet.", style = PebbleType.row, color = pebble.muted) }
        } else {
            if (member.telegram.isNotBlank()) {
                HandleRow(
                    handle = "@" + member.telegram,
                    kind = "Telegram",
                    url = "https://t.me/" + member.telegram,
                )
            }
            if (member.login.isNotBlank()) {
                HandleRow(
                    handle = "@" + member.login,
                    kind = "GitHub",
                    url = "https://github.com/" + member.login,
                )
            }
        }

        if (member.helped.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Text(
                "\u2665  Thank you for your contribution and your support.",
                style = PebbleType.caption,
                color = pebble.accent,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(10.dp))
            Tile {
                member.helped.filter { it.isNotBlank() }.forEach { line ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Box(
                            Modifier
                                .padding(top = 8.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(pebble.accent),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(line, style = PebbleType.row, color = pebble.ink)
                    }
                }
            }
        }

        if (member.contact.isNotBlank()) {
            Section("Contact")
            Tile { Text(member.contact, style = PebbleType.row, color = pebble.muted) }
        }
    }
}

@Composable
private fun Section(text: String) {
    Text(
        text.uppercase(),
        style = PebbleType.caption,
        fontWeight = FontWeight.SemiBold,
        color = pebble.muted,
        modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp),
    )
}

@Composable
private fun HandleRow(handle: String, kind: String, url: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(PebbleDim.panel))
            .clickable {
                // The source opens the profile; so does this.
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse(url),
                        ),
                    )
                }
            }
            .background(pebble.card)
            .border(1.dp, pebble.hair, RoundedCornerShape(PebbleDim.panel))
            .padding(horizontal = PebbleDim.cardPad, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(handle, style = PebbleType.row, color = pebble.ink)
            Text(kind, style = PebbleType.caption, color = pebble.muted)
        }
        Text("\u203a", style = PebbleType.row, color = pebble.muted)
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
                member.label.take(1).uppercase(),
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

/** A labelled input. Placeholder and multiline, as the source's sheet has. */
@Composable
private fun Field(
    label: String,
    value: String,
    placeholder: String = "",
    multiline: Boolean = false,
    onChange: (String) -> Unit,
) {
    Column(Modifier.padding(bottom = 10.dp)) {
        Text(
            label,
            style = PebbleType.caption,
            color = pebble.muted,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(PebbleDim.panel))
                .background(pebble.card)
                .border(1.dp, pebble.hair, RoundedCornerShape(PebbleDim.panel))
                .padding(horizontal = PebbleDim.cardPad, vertical = 12.dp),
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(placeholder, style = PebbleType.row, color = pebble.muted.copy(alpha = 0.6f))
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = !multiline,
                textStyle = PebbleType.row.copy(color = pebble.ink),
                cursorBrush = SolidColor(pebble.accent),
                modifier = Modifier.fillMaxWidth(),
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
