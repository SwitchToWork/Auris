# Where the code is

Found by reading, so the next pass doesn't have to explore again. Companion to
`ROADMAP.md`, which holds the phases and the rule behind them.

## Done

| Part | File | What changed |
|---|---|---|
| Theme, type scale | `app/.../ui/theme/Theme.kt` | Pebble roles mapped onto the Material scheme; type scale replaced |
| Design system | `sharedUi/.../ui/pebble/` | `PebblePalette`, `PebbleType`, `PebbleComponents`, `PebbleCharts` |
| Default face | `app/.../ui/theme/AppFonts.kt` | OneGitSans as `CHOICE_DEFAULT`, SF Pro kept as `CHOICE_SF` |
| Tab bar | `app/.../ui/components/floatingtabbar/FloatingTabBar.kt` | `Tab()` no longer draws titles |
| Tab bar call site | `app/.../ui/components/GlassNavBar.kt:131` | the only caller of `FloatingTabBar` |
| Mini player | `app/.../ui/components/MiniPlayer.kt:468` | flat card: no haze, no rim, 20dp |
| Settings rows | `app/.../ui/screens/SettingsSheet.kt` | `SettingsGroup`, `SettingsRow`, `RowDivider` |
| Settings head | `SettingsSheet.kt:~262` | eyebrow over title, inside the scroll column |
| Home | `sharedUi/.../screens/HomeScreen.kt` | head, chips, quick grid, `firstIsHero = false` |
| Library head | `sharedUi/.../screens/LibraryScreen.kt:~222` | eyebrow + title item |
| Search field | `sharedUi/.../ui/components/SearchField.kt` | 48dp pill |
| Song rows | `sharedUi/.../ui/components/Common.kt` | `SongRow` → `SongRowContent`, 20dp gutter, 8dp vertical |
| Player close button | `sharedUi/.../ui/player/NowPlayingChrome.kt:46` | `PlayerTopStrip`: 44dp disc, 22dp glyph |
| Player transport | `sharedUi/.../ui/player/PlayerControls.kt` | 64dp puck, 18dp gap, 40/22 action row |
| Scrubber | `sharedUi/.../ui/player/ThinSlider.kt` | 6dp at rest, 10 while dragged |

## Next

| Part | File | What it needs |
|---|---|---|
| Queue rows | `sharedUi/.../ui/player/NowPlayingPanels.kt:327` → `PortraitQueuePane` → `InlineQueue` | `PebbleSheetHeader` and `PebbleSongRow` |
| Player caption | `NowPlayingChrome.kt` — `PlaybackOriginCaptionStacked` | still the player's ink; on a pale cover only the top scrim carries it |
| Action row glyphs | `PlayerControls.kt` | 22dp now, still the player's ink — check against a bright sleeve |
| Search rows | `sharedUi/.../screens/SearchScreen.kt` | `recentSearches`, `RecentSearchEntityRow`, `BrowseRow`, `SuggestionRow`, `TypeaheadSongRow` |
| Detail | `app/.../ui/screens/DetailScreen.kt` | 2,533 lines: own header, tracklist, actions |
| Lyrics | `sharedUi/.../ui/player/PlayerLyrics.kt` | 3,089 lines |
| Library list | `LibraryScreen.kt` | `LibraryGridShelf`, `PlaylistListRow`, `LibraryLinkList` |
| Everything else | `app/.../ui/screens/` | Equaliser, Sources, Local music, Flow, Replay, Downloads, History, Discord, Listen Together, Podcasts, Radio |

## The rule, restated

Layout moves, behaviour does not. Every callback, state holder, gesture and
setting stays where it is. If a change would require touching `MainViewModel`,
it is out of scope.

---

## Done since this map was written

Each of these is a commit on `main`, verified before pushing.

| Screen | Slice | Commit |
|---|---|---|
| Detail | header gutter → 20dp | `821a3c5c6` |
| Detail | divider inset → under the text | `2c9c8a74f` |
| Detail | header left-aligned, on Pebble type | `bf863b50b` |
| Detail | action row start-aligned, play first | `9dd4ccf5b` |
| Detail | tracklist in one card | `46fcd951b` |
| Flow | start button as a 52dp pill | `933a064e1` |
| Flow | hero title on Pebble type | `fbe5ecf18` |
| Replay | head weight and caption | `9b391cf8e` |
| Replay | headline weights 700/500 | `ea1d9561d` |
| Replay | story wordmark | `b16e8aee0` |
| Discord / Sources / Listen Together | page heads | `679297ca7` |
| Everywhere | rebrand to Pebblify | `7b033d50f` |

## What is left, in the order worth doing

1. **Equaliser** — `TonePad` at `EqualizerScreen.kt:313` and `BandSliders` at
   `:533`. Both already use `PebbleType` and the sage scheme; what is missing is
   the band chart as `PebbleBars` rather than a hand-drawn canvas.
2. **Local music, History, Downloads** — the same card treatment Detail's
   tracklist got: wrap the row in a `Box` with a 28dp first/last corner and
   `palette.elevated` behind it.
3. **Podcasts, Radio** — tile grids, `PebbleTile` in a two-column grid.
4. **Detail's hero** — a full-bleed artwork with a logo overlay and a
   scroll-linked backdrop. This is a rebuild of the backdrop, not a slice.
