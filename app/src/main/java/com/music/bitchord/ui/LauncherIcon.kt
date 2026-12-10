package com.music.bitchord.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.music.bitchord.R
import com.music.bitchord.data.settings.AccentPreset
import com.music.bitchord.data.settings.ThemeMode

/**
 * Build trigger note: a commit that touches no file does not fire the workflow —
 * its `paths` filter has nothing to match. Any real change under app/, shared/ or
 * sharedUi/ is enough.
 *
 * Which launcher icon the app wears.
 *
 * A launcher icon is a compiled resource — nothing can repaint it at runtime —
 * so following the theme means one `activity-alias` per icon in the manifest and
 * enabling the one that matches. That is what the eighteen aliases are.
 *
 * Two rules keep this safe, because getting it wrong removes the app from the
 * launcher and there is no way back from inside the app:
 *
 *  - **Never end with none enabled.** If the wanted component is missing, the
 *    first alias that does exist is enabled instead of disabling everything.
 *  - **Enable before disabling.** A launcher refreshing between the two calls
 *    sees an icon either way, rather than a gap.
 */
object LauncherIcon {

    /** Light, dark and pitch black, in that order. */
    private val MODES = listOf("light", "dark", "pitch")

    /**
     * The twelve icon colours.
     *
     * The six presets are among them, so a preset is exact. The other six fill
     * the gaps between them so a typed colour lands within about fifteen
     * degrees of hue instead of snapping to the nearest of six.
     */
    private val COLOURS = listOf(
        "sage", "amber", "clay", "rose", "lavender", "ocean",
        "red", "green", "mint", "cyan", "indigo", "magenta",
    )

    /** Hex per icon colour, for choosing the nearest to a typed one. */
    private val HEX = mapOf(
        "sage" to "#B3D489", "amber" to "#E8C169", "clay" to "#D99A6C",
        "rose" to "#E79BAE", "lavender" to "#B7A6E8", "ocean" to "#7FB6E0",
        "red" to "#E2705F", "green" to "#7FBF6A", "mint" to "#6FCBB0",
        "cyan" to "#6FC4D6", "indigo" to "#8E9BE8", "magenta" to "#D98FCB",
    )

    /** The icon the app shipped with; on unless the theme icons are chosen. */
    private const val DEFAULT_ALIAS = ".launcher.IconDefault"

    /** Every alias the manifest declares. */
    private val ALL: List<String> = MODES.flatMap { mode ->
        COLOURS.map { colour -> ".launcher.Icon${mode.replaceFirstChar(Char::uppercase)}${
            colour.replaceFirstChar(Char::uppercase)
        }" }
    }

    /**
     * Points the launcher at the icon for [mode] and [accent].
     *
     * A custom accent has no icon of its own — eighteen aliases cannot cover a
     * colour somebody types — so it takes the nearest of the six, which keeps
     * the icon in the right family rather than leaving the last one on.
     */

    /**
     * What the settings screen offers, in the order it offers it.
     *
     * [bg] and [fg] are the two colours the preview tile is drawn from — the same
     * pair the icon file uses, so what you tap is what the launcher shows.
     */
    enum class Choice(
        val alias: String,
        val label: String,
        /** The adaptive icon's own layers, so the tile shows the real file. */
        @androidx.annotation.DrawableRes val bgRes: Int,
        @androidx.annotation.DrawableRes val fgRes: Int,
    ) {
        Default(".launcher.IconDefault", "Green", R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground),
        White(".launcher.IconWhite", "White", R.drawable.ic_bg_white, R.drawable.ic_fg_ink),
        Black(".launcher.IconBlack", "Black", R.drawable.ic_bg_black, R.drawable.ic_fg_paper),
        Pitch(".launcher.IconPitchSage", "Pitch", R.drawable.ic_bg_pitch, R.drawable.ic_fg_sage),
        Light(".launcher.IconLightSage", "Light", R.drawable.ic_bg_light, R.drawable.ic_fg_green),
        Dark(".launcher.IconDarkSage", "Dark", R.drawable.ic_bg_dark, R.drawable.ic_fg_sage),
    }

    /** The choice for an alias, if it is one we offer. */
    fun choiceFor(alias: String): Choice? = Choice.entries.firstOrNull { it.alias == alias }

    /** Which of [Choice] the package currently points at. */
    fun current(context: Context): Choice {
        val pm = context.packageManager
        val pkg = context.packageName
        return Choice.entries.firstOrNull {
            pm.getComponentEnabledSetting(ComponentName(pkg, pkg + it.alias)) ==
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } ?: Choice.Default
    }

    /** Point the launcher at [choice] and nothing else. */
    fun applyChoice(context: Context, choice: Choice) {
        val pm = context.packageManager
        val pkg = context.packageName
        // Enable first, so there is never a moment with no launcher entry.
        set(pm, pkg, choice.alias, enabled = true)
        // No bounce.
        //
        // I added one — disable, then enable — on the theory that a second
        // package-change broadcast would make a launcher re-read. BitChord, whose
        // switching demonstrably works, does not do this: it enables the chosen
        // alias and disables the rest, once each. Two changes to the same
        // component in the same tick is at best noise and at worst a launcher
        // caching the moment it was missing.
        (Choice.entries.map { it.alias } + ALL + DEFAULT_ALIAS)
            .distinct()
            .filter { it != choice.alias }
            .forEach { set(pm, pkg, it, enabled = false) }
        // No launcher kill either.
        //
        // BitChord does not do it, and its switching works. Killing the home
        // app's background process was my addition, on the theory that it would
        // make the launcher re-read; what it actually does on most launchers is
        // nothing, and where it does something it can restart the launcher into
        // the state it had cached.
    }

    /** Back to the icon the app has always worn. */
    fun useDefault(context: Context) {
        val pm = context.packageManager
        val pkg = context.packageName
        set(pm, pkg, DEFAULT_ALIAS, enabled = true)
        ALL.filter { it != DEFAULT_ALIAS }.forEach { set(pm, pkg, it, enabled = false) }
    }

    fun apply(
        context: Context,
        mode: ThemeMode,
        accent: AccentPreset,
        customHex: String,
        systemInDark: Boolean,
    ) {
        val modeName = when (mode) {
            ThemeMode.LIGHT -> "light"
            ThemeMode.DARK -> "dark"
            ThemeMode.PITCH_BLACK -> "pitch"
            ThemeMode.SYSTEM -> if (systemInDark) "dark" else "light"
        }
        val colourName = nearestColour(accent, customHex)
        val wanted = ".launcher.Icon${modeName.replaceFirstChar(Char::uppercase)}${
            colourName.replaceFirstChar(Char::uppercase)
        }"
        val pm = context.packageManager
        val pkg = context.packageName
        val target = ALL.firstOrNull { it == wanted }
            ?: ALL.firstOrNull { isEnabled(pm, pkg, it) }
            ?: ALL.first()
        set(pm, pkg, target, enabled = true)
        // The default icon goes off too.
        //
        // It was left out of this list — it is not in [ALL] — so turning the
        // theme icons on enabled a second launcher entry and left the original
        // one live. The launcher then had two to choose from and kept showing
        // the one it already had.
        set(pm, pkg, DEFAULT_ALIAS, enabled = false)
        ALL.filter { it != target }.forEach { set(pm, pkg, it, enabled = false) }
    }

    /**
     * Makes the home launcher re-read the icon.
     *
     * A launcher is under no obligation to notice a component switch — it caches
     * the icon it read at install, and most of them keep showing it until they
     * are restarted. Killing the launcher's background process is what apps with
     * selectable icons do: it starts again on the next home press and reads the
     * component that is now enabled.
     *
     * Needs KILL_BACKGROUND_PROCESSES, and even then it is a request rather than
     * a command — the platform may decline, and some launchers are not background
     * processes at all. Nothing here depends on it having worked.
     */
    fun refreshLauncher(context: Context) {
        runCatching {
            val pm = context.packageManager
            val am = context.getSystemService(android.app.ActivityManager::class.java)
            val home = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                addCategory(android.content.Intent.CATEGORY_HOME)
                addCategory(android.content.Intent.CATEGORY_DEFAULT)
            }
            pm.queryIntentActivities(home, 0).forEach { info ->
                val pkg = info.activityInfo?.packageName ?: return@forEach
                if (pkg == context.packageName) return@forEach
                android.util.Log.i(TAG, "restarting launcher " + pkg)
                am?.killBackgroundProcesses(pkg)
            }
        }.onFailure { android.util.Log.w(TAG, "launcher restart refused", it) }
    }

    /**
     * Relaunches the app.
     *
     * The launcher keeps its own icon cache in its own process, so nothing this
     * app does repaints the home screen instantly. A cold start makes the
     * launcher re-read the component, which is the closest a button can get to
     * "show me the new colour now".
     */
    fun restart(context: Context) {
        val intent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.addFlags(
                android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                    android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK,
            )
            ?: return
        context.startActivity(intent)
        // Exit a moment later, not on the next line.
        //
        // Killing the process in the same tick can take the pending launch with
        // it, which is the worst outcome: the app closes and does not come back.
        // The delay lets the activity manager take the intent first.
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
            { Runtime.getRuntime().exit(0) },
            350L,
        )
    }

    /**
     * Which icon the package says is enabled, as "Pitch · Clay".
     *
     * Shown in Appearance so "nothing happened" can be told apart from "the
     * launcher did not repaint": if this reads the new colour and the home
     * screen still shows the old one, the switch worked and the launcher is
     * caching. If it still reads the old colour, the switch never ran.
     */
    fun activeName(context: Context): String {
        val pm = context.packageManager
        val pkg = context.packageName
        if (isEnabled(pm, pkg, DEFAULT_ALIAS)) return "Default"
        val on = ALL.firstOrNull { isEnabled(pm, pkg, it) } ?: return "none"
        val parts = on.removePrefix(".launcher.Icon")
        val mode = MODES.firstOrNull { parts.startsWith(it.replaceFirstChar(Char::uppercase)) }
            ?: return on
        val colour = parts.removePrefix(mode.replaceFirstChar(Char::uppercase))
        return mode.replaceFirstChar(Char::uppercase) + " · " + colour
    }

    /** The preset's own icon, or the nearest of the twelve for a typed colour. */
    private fun nearestColour(accent: AccentPreset, customHex: String): String {
        if (accent != AccentPreset.CUSTOM) {
            val name = accent.name.lowercase()
            if (name in COLOURS) return name
        }
        val want = parseHex(if (accent == AccentPreset.CUSTOM) customHex else accent.hex)
            ?: return "sage"
        return COLOURS.minByOrNull { name ->
            val candidate = parseHex(HEX.getValue(name)) ?: return@minByOrNull Int.MAX_VALUE
            val dr = (want shr 16 and 0xFF) - (candidate shr 16 and 0xFF)
            val dg = (want shr 8 and 0xFF) - (candidate shr 8 and 0xFF)
            val db = (want and 0xFF) - (candidate and 0xFF)
            dr * dr + dg * dg + db * db
        } ?: "sage"
    }

    private fun parseHex(value: String): Int? {
        val clean = value.trim().removePrefix("#")
        if (clean.length != 6) return null
        return clean.toIntOrNull(16)
    }

    /**
     * Explicitly enabled, or never touched and enabled in the manifest.
     *
     * DEFAULT is the state a component has before anything sets it, and it means
     * "whatever the manifest says". Only the default icon is enabled there, so
     * DEFAULT counts for it and not for the thirty-six theme icons — treating it
     * as enabled made the readout name an icon that was not on.
     */
    private fun isEnabled(pm: PackageManager, pkg: String, name: String): Boolean = runCatching {
        when (pm.getComponentEnabledSetting(ComponentName(pkg, pkg + name))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> name == DEFAULT_ALIAS
            else -> false
        }
    }.getOrDefault(false)


    /**
     * The alias this name refers to, asked of the launcher itself.
     *
     * BitChord builds the component as `<namespace>.<alias>` — a literal, not
     * `packageName`. That works for them because their applicationId is their
     * namespace. Ours are not the same: the namespace is `com.music.bitchord` and the
     * dev flavour's applicationId is `com.dev.pebblify`, so `packageName + alias`
     * names a component that does not exist. setComponentEnabledSetting then
     * throws NameNotFoundException, the catch swallows it, and the switch does
     * nothing while the app reports success.
     *
     * Rather than guess which of the two forms the build produced, the launcher
     * entries are asked for by their intent filter — which returns the aliases
     * themselves, under whatever package they were actually installed as — and
     * matched on the tail of the name.
     */
    private fun resolveAlias(pm: PackageManager, pkg: String, name: String): ComponentName? = runCatching {
        val intent = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
            .setPackage(pkg)
        // MATCH_DISABLED_COMPONENTS matters: the alias being switched ON is
        // disabled at the moment it is looked up, and a plain query hides it.
        pm.queryIntentActivities(intent, android.content.pm.PackageManager.MATCH_DISABLED_COMPONENTS)
            .mapNotNull { it.activityInfo }
            .map { ComponentName(it.packageName, it.name) }
            .firstOrNull { it.className.endsWith(name) }
    }.getOrNull()

    private fun set(pm: PackageManager, pkg: String, name: String, enabled: Boolean) {
        // The component is looked up, not built.
        //
        // `pkg + name` assumes the alias resolves against the applicationId. That
        // holds for the main flavour and not necessarily for a flavoured one whose
        // applicationId differs from the manifest's namespace — and when it does
        // not hold, setComponentEnabledSetting throws NameNotFoundException, the
        // catch below swallows it, and the switch does nothing at all while the
        // app reports success.
        val component = resolveAlias(pm, pkg, name) ?: ComponentName(pkg, pkg + name)
        try {
            pm.setComponentEnabledSetting(
                component,
                if (enabled) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                },
                PackageManager.DONT_KILL_APP,
            )
            android.util.Log.i(TAG, "icon " + (if (enabled) "on " else "off") + component.className)
        } catch (e: Exception) {
            // Was silent, which made "nothing changed" impossible to diagnose:
            // a missing component and a refused write looked identical. The
            // catch stays — a crash here is worse — but it says so now.
            android.util.Log.w(TAG, "icon switch failed for ${component.className}", e)
        }
    }

    private const val TAG = "LauncherIcon"
}
