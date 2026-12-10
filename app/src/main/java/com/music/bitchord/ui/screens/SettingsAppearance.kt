

package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOff
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.settings.AccentPreset
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.ThemeMode
import com.music.bitchord.ui.components.isGlassSupported
import com.music.bitchord.ui.pebble.PebblePalette
import com.music.bitchord.ui.pebble.PebblifyIcons
import com.music.bitchord.ui.pebble.pebble
import com.music.bitchord.ui.theme.AppFonts
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.isSystemInDarkTheme
import com.music.bitchord.ui.LauncherIcon
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
/** The Appearance category: theme, fonts and Liquid Glass. */
@Composable
internal fun AppearanceSettings(
    search: SettingsSearch,
    sheets: SettingsSheets,
) {
    val liquidGlassHaptics by AppSettings.liquidGlassHaptics.collectAsStateWithLifecycle()
    val hideStatusBarInPlayer by AppSettings.hideStatusBarInPlayer.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val liquidGlassIntensity by AppSettings.liquidGlassIntensity.collectAsStateWithLifecycle()
    val glassPerformance by AppSettings.glassPerformance.collectAsStateWithLifecycle()
    val foldingNavBar by AppSettings.foldingNavBar.collectAsStateWithLifecycle()
    val liquidGlassSupported = isGlassSupported()
    val theme by AppSettings.themeMode.collectAsStateWithLifecycle()
    val appFont by AppSettings.appFont.collectAsStateWithLifecycle()
    val scriptFonts by AppSettings.scriptFonts.collectAsStateWithLifecycle()
    SearchableSettingsGroup(search, SettingsCategory.APPEARANCE) {
        val themeTitle = stringResource(R.string.theme)
        row(themeTitle, "dark mode", "light mode") {
            SettingsRow(icon = PebblifyIcons.Theme, title = themeTitle)
            SegmentedControl(
                options = ThemeMode.entries.map { it.localizedLabel() },
                selectedIndex = ThemeMode.entries.indexOf(theme),
                onSelect = { AppSettings.setThemeMode(ThemeMode.entries[it]) },
                modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
            )
        }
        val accent by AppSettings.accentPreset.collectAsStateWithLifecycle()
        val customAccent by AppSettings.customAccent.collectAsStateWithLifecycle()
        val accentTitle = stringResource(R.string.accent_colour)
        row(accentTitle, "accent", "palette", "colour", "color", "tint", "hex") {
            SettingsRow(
                icon = PebblifyIcons.Palette,
                title = accentTitle,
                subtitle = if (accent == AccentPreset.CUSTOM) {
                    customAccent
                } else {
                    stringResource(R.string.accent_colour_subtitle)
                },
            )
            // The swatches. A row of dots rather than a menu: choosing a tint is
            // a thing you do by looking, and a list of names makes you picture
            // them first.
            Row(
                modifier = Modifier
                    .padding(start = ROW_INSET, end = ROW_INSET, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Every preset, Custom included.
                //
                // Hiding Custom's swatch made the option unreachable: the hex
                // field below only appears once Custom is the choice, and
                // nothing could make it the choice. It draws in the colour
                // actually typed, so it is the custom accent rather than a
                // second sage.
                AccentPreset.entries.forEach { preset ->
                    val selected = preset == accent
                    val swatch = if (preset == AccentPreset.CUSTOM) customAccent else preset.hex
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                PebblePalette.hex(swatch) ?: MaterialTheme.colorScheme.primary,
                            )
                            .then(
                                if (selected) {
                                    Modifier.border(2.5.dp, pebble.ink, CircleShape)
                                } else {
                                    Modifier
                                },
                            )
                            .clickable {
                                AppSettings.setAccentPreset(preset)
                            },
                    )
                }
            }
            // The hex field, only while Custom is the choice.
            if (accent == AccentPreset.CUSTOM) {
                var draft by remember(customAccent) { mutableStateOf(customAccent) }
                OutlinedTextField(
                    value = draft,
                    onValueChange = {
                        draft = it
                        AppSettings.setCustomAccent(it)
                    },
                    singleLine = true,
                    label = { Text("#RRGGBB") },
                    modifier = Modifier
                        .padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                )
            }
        }
        // The Classipod shell is gone. Its switch was the only way in, and a
        // second interface living in the same app meant every design decision
        // had to be made twice.
        // The launcher caches icons in its own process, so a colour change does
        // not show on the home screen until it re-reads the component. This is
        // the shortest path to that: switch the alias, then cold-start.
        // Backup and restore, over the app's own stores.
        //
        // A JSON document through the system file picker: the listener chooses
        // where it goes, so it can live in Drive or on a card, and the app never
        // needs storage permission to write it.
        val backupContext = LocalContext.current
        val backupScope = rememberCoroutineScope()
        var backupMessage by remember { mutableStateOf<String?>(null) }

        val saveBackup = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            backupScope.launch {
                val json = withContext(Dispatchers.IO) {
                    com.music.bitchord.data.backup.AppBackup.export(backupContext)
                }
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        backupContext.contentResolver.openOutputStream(uri)?.use {
                            it.write(json.toByteArray())
                        } ?: error("could not open the file")
                    }.isSuccess
                }
                backupMessage = if (ok) {
                    "Backed up " + com.music.bitchord.data.backup.AppBackup.countOf(json) + " entries"
                } else {
                    "Could not write the backup"
                }
            }
        }
        val loadBackup = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            backupScope.launch {
                val json = withContext(Dispatchers.IO) {
                    runCatching {
                        backupContext.contentResolver.openInputStream(uri)?.use {
                            it.readBytes().decodeToString()
                        }
                    }.getOrNull()
                }
                if (json == null) {
                    backupMessage = "Could not read that file"
                    return@launch
                }
                val result = withContext(Dispatchers.IO) {
                    com.music.bitchord.data.backup.AppBackup.restore(backupContext, json)
                }
                backupMessage = result.fold(
                    onSuccess = { "Restored $it entries — restarting" },
                    onFailure = { "That is not a Pebblify backup" },
                )
                // The stores are read once at start, so a running app would keep
                // the values it already had.
                if (result.isSuccess) LauncherIcon.restart(backupContext)
            }
        }

        val backupTitle = "Back up app data"
        row(backupTitle, "backup", "restore") {
            SettingsRow(
                icon = PebblifyIcons.CloudUpload,
                title = backupTitle,
                subtitle = backupMessage
                    ?: "Playlists, favourites, podcasts, history and settings, to a file",
                onClick = { saveBackup.launch("pebblify-backup.json") },
            )
        }
        val restoreTitle = "Restore from a backup"
        row(restoreTitle, "backup", "restore") {
            SettingsRow(
                icon = PebblifyIcons.CloudDownload,
                title = restoreTitle,
                subtitle = "Merges a backup over this device, then restarts",
                onClick = { loadBackup.launch(arrayOf("application/json", "*/*")) },
            )
        }

        // Adaptive theme: the accent is the cover's colour, live.
        val adaptiveTheme by AppSettings.adaptiveTheme.collectAsStateWithLifecycle()
        val adaptiveTitle = "Adaptive theme"
        row(adaptiveTitle, "theme", "accent", "adaptive") {
            SettingsRow(
                icon = PebblifyIcons.Palette,
                title = adaptiveTitle,
                subtitle = if (adaptiveTheme) {
                    "The accent follows the cover of what is playing"
                } else {
                    "Off — the accent is the one you chose"
                },
                trailing = {
                    SettingsSwitch(
                        checked = adaptiveTheme,
                        onCheckedChange = { AppSettings.setAdaptiveTheme(it) },
                    )
                },
                onClick = { AppSettings.setAdaptiveTheme(!adaptiveTheme) },
            )
        }

        // Full live colour: the room, not just the controls.
        //
        // Only offered while the accent is live — with a fixed accent this would
        // simply wash every card in a colour nobody picked for that purpose.
        val fullAdaptive by AppSettings.fullAdaptiveColor.collectAsStateWithLifecycle()
        val fullTitle = "Full live colour"
        row(fullTitle, "theme", "accent", "adaptive", "full") {
            SettingsRow(
                icon = PebblifyIcons.Palette,
                title = fullTitle,
                subtitle = when {
                    !adaptiveTheme -> "Turn on Adaptive theme first"
                    fullAdaptive -> "The page, cards and chips all follow the cover"
                    else -> "Off — only the controls take the cover's colour"
                },
                trailing = {
                    SettingsSwitch(
                        checked = fullAdaptive && adaptiveTheme,
                        onCheckedChange = {
                            if (adaptiveTheme) AppSettings.setFullAdaptiveColor(it)
                        },
                    )
                },
                onClick = {
                    if (adaptiveTheme) AppSettings.setFullAdaptiveColor(!fullAdaptive)
                },
            )
        }

        // Accent-driven icon, off by default.
        //
        // The picker above is a fixed choice; this makes the icon follow the
        // accent instead, picking the nearest of the twelve colours the icon set
        // covers. Off, the picker's choice stands — which is why the switch has to
        // put that choice back when it is turned off.
        val iconFollowsAccent by AppSettings.appIconFollowsTheme.collectAsStateWithLifecycle()
        val iconAccentTitle = "App icon follows accent colour"
        row(iconAccentTitle, "icon", "accent", "launcher") {
            SettingsRow(
                icon = PebblifyIcons.Palette,
                title = iconAccentTitle,
                subtitle = if (iconFollowsAccent) {
                    "The icon takes the nearest of its twelve colours to your accent"
                } else {
                    "Off — the icon is the one you picked above"
                },
                trailing = {
                    SettingsSwitch(
                        checked = iconFollowsAccent,
                        onCheckedChange = { AppSettings.setAppIconFollowsTheme(it) },
                    )
                },
                onClick = { AppSettings.setAppIconFollowsTheme(!iconFollowsAccent) },
            )
        }

        // The icon picker.
        //
        // A list to choose from rather than a switch: a launcher icon cannot be
        // repainted, so the honest interface is "here are the ones that exist,
        // pick one" — and a preview drawn from the same two colours the icon
        // file uses, so what you tap is what the home screen shows.
        val iconContext = LocalContext.current
        // Read from what was stored, not from PackageManager.
        //
        // The component state is what kept coming back as "default", so the
        // picker reopened on Default after a switch that had worked.
        val storedChoice by AppSettings.iconChoice.collectAsStateWithLifecycle()
        var iconChoice by remember(storedChoice) {
            mutableStateOf(
                LauncherIcon.choiceFor(storedChoice) ?: LauncherIcon.current(iconContext),
            )
        }
        val iconPickerTitle = "App icon"
        row(iconPickerTitle, "icon", "launcher", "theme") {
            SettingsRow(
                icon = PebblifyIcons.Palette,
                title = iconPickerTitle,
                subtitle = "Now: " + iconChoice.label,
                onClick = {},
            )
        }
        row("app_icon_choices", "icon", "launcher") {
            // Scrollable: six tiles are 386dp wide before padding, which is
            // wider than the screen — the last of them was drawn past the edge
            // and could not be reached at all.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LauncherIcon.Choice.entries.forEach { choice ->
                    IconChoiceTile(
                        choice = choice,
                        selected = choice == iconChoice,
                        onClick = {
                            AppSettings.setIconChoice(choice.alias)
                            LauncherIcon.applyChoice(iconContext, choice)
                            iconChoice = choice
                            // No restart.
                            //
                            // BitChord switches and stays open, and the icon
                            // changes. Restarting was my addition; it made the
                            // picker feel like it did something while the
                            // launcher was still showing its cache.
                        },
                    )
                }
            }
        }
        val restartTitle = "Restart to apply"
        row(restartTitle, "icon", "restart", "launcher") {
            SettingsRow(
                icon = PebblifyIcons.Refresh,
                title = restartTitle,
                subtitle = "Closes and reopens the app so the launcher picks up " +
                    iconChoice.label,
                onClick = { LauncherIcon.restart(iconContext) },
            )
        }
        val reduceAnimationTitle = stringResource(R.string.reduce_animation)
        row(reduceAnimationTitle, "motion") {
            SettingsRow(
                icon = PebblifyIcons.MotionOff,
                title = reduceAnimationTitle,
                subtitle = stringResource(R.string.reduce_animation_subtitle),
                trailing = {
                    SettingsSwitch(
                        checked = reduceAnimation,
                        onCheckedChange = AppSettings::setReduceAnimation,
                    )
                },
                onClick = { AppSettings.setReduceAnimation(!reduceAnimation) },
            )
        }
        val reduceDynamicBlurTitle = stringResource(R.string.reduce_dynamic_blur)
        row(reduceDynamicBlurTitle, "blur", "performance") {
            SettingsRow(
                icon = PebblifyIcons.BlurOff,
                title = reduceDynamicBlurTitle,
                subtitle = stringResource(R.string.reduce_dynamic_blur_subtitle),
                trailing = {
                    SettingsSwitch(
                        checked = reduceDynamicBlur,
                        onCheckedChange = AppSettings::setReduceDynamicBlur,
                    )
                },
                onClick = { AppSettings.setReduceDynamicBlur(!reduceDynamicBlur) },
            )
        }
        // Liquid Glass is gone. Pebble is flat: a card on a tinted page, no
        // frosted layer and no lens shader anywhere in the app. The settings
        // for it were three rows of switches that tuned a material that no
        // longer exists.
        val hideStatusBarTitle = stringResource(R.string.hide_status_bar_in_player)
        row(hideStatusBarTitle, "status", "bar", "clock", "immersive", "fullscreen", "player") {
            SettingsRow(
                icon = PebblifyIcons.Expand,
                title = hideStatusBarTitle,
                subtitle = stringResource(R.string.hide_status_bar_in_player_subtitle),
                trailing = {
                    SettingsSwitch(
                        checked = hideStatusBarInPlayer,
                        onCheckedChange = AppSettings::setHideStatusBarInPlayer,
                    )
                },
                onClick = { AppSettings.setHideStatusBarInPlayer(!hideStatusBarInPlayer) },
            )
        }
        val fontsTitle = stringResource(R.string.custom_fonts)
        val fontValue = when (appFont) {
            AppFonts.CHOICE_SYSTEM -> stringResource(R.string.font_system)
            AppFonts.CHOICE_SERIF -> stringResource(R.string.font_serif)
            AppFonts.CHOICE_ROUNDED -> stringResource(R.string.font_rounded)
            AppFonts.CHOICE_CUSTOM -> stringResource(R.string.font_custom)
            else -> stringResource(R.string.font_default)
        }
        row(fontsTitle, "typeface", "face", "font") {
            SettingsRow(
                icon = PebblifyIcons.TextField,
                title = fontsTitle,
                value = fontValue,
                onClick = { sheets.showFontSheet = true },
            )
        }
        val scriptFontsTitle = stringResource(R.string.custom_script_fonts)
        row(scriptFontsTitle, "arabic", "urdu", "hebrew", "script") {
            SettingsRow(
                icon = PebblifyIcons.Globe,
                title = scriptFontsTitle,
                subtitle = stringResource(R.string.custom_script_fonts_help),
                trailing = {
                    SettingsSwitch(
                        checked = scriptFonts,
                        onCheckedChange = AppSettings::setScriptFonts,
                    )
                },
                onClick = { AppSettings.setScriptFonts(!scriptFonts) },
            )
        }
    }
}

@Composable
private fun ThemeMode.localizedLabel(): String = when (this) {
    ThemeMode.SYSTEM -> stringResource(R.string.system)
    ThemeMode.LIGHT -> stringResource(R.string.light)
    ThemeMode.DARK -> stringResource(R.string.dark)
    // Not a string resource: the mode postdates the translations, and an
    // untranslated label is better than a missing one.
    ThemeMode.PITCH_BLACK -> "Pitch black"
}

/**
 * One icon choice: the plate, the mark, and a ring when it is the one in use.
 *
 * Drawn rather than loaded from the mipmap, because an adaptive icon cannot be
 * painted as a plain drawable — and because a preview should show the two colours
 * the file contains, not whatever mask the launcher would put on it.
 */
@Composable
private fun IconChoiceTile(
    choice: LauncherIcon.Choice,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .then(
                    if (selected) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                    } else {
                        Modifier.border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
                    },
                )
                .clickable(onClick = onClick),
        ) {
            // The icon's own two layers, drawn at its own 108-unit size and
            // cropped the way a launcher crops it — so this is the file, not an
            // impression of it.
            Image(
                painter = painterResource(choice.bgRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Image(
                painter = painterResource(choice.fgRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = choice.label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
