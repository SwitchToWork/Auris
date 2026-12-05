# Pebble

Auris is drawn in the **Pebble** design language. This file is the language
itself: what it is made of, why each part is the way it is, and where every
screen stands against it.

Pebble is not a skin. It is a small set of decisions that, taken together, make
two screens written months apart look like one app:

1. **A tinted page, and flat slabs on it.** The page is a wash of one colour.
   Everything on it is a card of the same near-white, with a 28dp radius, no
   shadow and no border. Depth comes from the page's tint, not from elevation.
2. **One accent, used as a fill.** The accent never becomes a gradient, a glow or
   a large area. It fills a switch, the chosen segment, a primary button, the arc
   of a ring. Everything else is ink, muted ink or hairline.
3. **Type does the hierarchy.** Heavy, tight headings; 15/14 body; numbers are
   the largest thing on a page that has one. Nothing is italic, nothing is thin.
4. **Three radii.** Card 28, inset panel 22, pill fully round. Nothing else.
5. **The artwork decides the colour; Pebble decides what to do with it.**

---

## The layer

Everything lives in `sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/pebble/`.

| File | What it is |
|---|---|
| `PebblePalette.kt` | `PebblePal` — the roles (bg, card, panel, ink, muted, hair, chip, seg, accent, soft, ok, warn, danger), `LocalPebblePal`, and `PebblePalette.of(artwork, dark)` / `.sage(dark)` |
| `PebbleType.kt` | The scale: eyebrow, title, sheetTitle, section, row, body, caption, label, pill, number, unit, stat, tab |
| `PebbleComponents.kt` | `PebblePage`, `PebbleTopBar`, `PebbleRoundButton`, `PebbleCard`, `PebblePanel`, `PebbleGroup`, `PebbleSectionLabel`, `PebbleDivider`, `PebbleSegmented`, `PebblePill`, `PebbleSwitch`, `PebbleToggleRow`, `PebbleNavRow`, `PebbleStat`, `PebblePrimaryButton`, `PebblePlayButton`, `PebbleSearchField`, `PebbleArt`, `PebbleTile`, `PebbleSongRow`, `PebbleBadge`, `PebbleEmpty`, `PebbleSkeleton`, `PebbleSheetHeader`, `PebblePageTitle`, `PebbleDim` |
| `PebbleCharts.kt` | `PebbleRing`, `PebbleBars`, `PebbleLine`, `PebbleMeter`, `PebbleStackedBar`, `PebbleLegend` |

### Colour: the sleeve still wins

Auris tints itself from the sleeve, and Pebble keeps that — the palette is
*read out of* the artwork rather than replacing it:

```kotlin
val art = rememberArtworkPalette(song.thumbnailUrl)
ProvidePebblePal(PebblePalette.of(art, dark)) { NowPlayingDeck() }
```

`PebblePalette.of` maps `ArtworkPalette` onto Pebble's roles:

- **bg** — the sleeve's own wash, pulled a little toward white (light) or black
  (dark), so it stays a *page* rather than a poster.
- **card** — pulled most of the way to white. Pebble's cards are slabs; a card
  that carried the tint too would leave the page with nothing to sit on.
- **panel** — halfway back to the page. This is what separates a group from the
  card holding it.
- **ink / muted / hair** — the artwork palette's `onBackground`,
  `onBackgroundVariant` and `divider`, unchanged.
- **accent** — the sleeve's colour, *corrected*: a sleeve accent is chosen to be
  legible on the wash, not to carry white type, so anything brighter than
  mid-grey is pushed down until `onAccent` sits on it comfortably.

With no artwork — Settings, an empty library, a first run — the palette is
`PebblePalette.sage(dark)`: the sage numbers the design was drawn in.

### Type

`OneGitSans` (one variable font, five weights by variation) is now the default
face; `AppFonts.CHOICE_DEFAULT` resolves to it and SF Pro Display remains
available as `AppFonts.CHOICE_SF`. The listener's font choice still moves the
whole app, because `PebbleType` reads its family from `MaterialTheme` rather
than naming one — Pebble fixes sizes and weights, not the drawing of the letters.

---

## What was changed, and why it is not only a new package

Two changes make the language reach screens that were not rewritten by hand.

**1. The Material scheme now speaks Pebble.** `Theme.kt` maps Pebble's roles onto
Material's names — surface is the card, surfaceVariant is the inset panel, outline
is the hairline, primary is the accent — and the type scale was replaced with
Pebble's numbers. Every screen that says `MaterialTheme.colorScheme.onSurface` or
`MaterialTheme.typography.titleMedium` therefore comes out in Pebble's colours and
type without being touched. That is deliberate: a design language that only
applies to the screens someone remembered to convert is not a design language.

**2. The shared primitives were rebuilt, so their callers inherit them.**

| Primitive | Where | Reaches |
|---|---|---|
| `SettingsGroup`, `SettingsRow`, `RowDivider` | `SettingsSheet.kt` | Settings, Equalizer, Discord, Sources, every settings page |
| `SectionHeader` | `HomeScreen.kt` | every shelf on Home, Library, Explore, Detail, Search |
| `ShelfCard` captions + sleeve corners | `HomeScreen.kt` | every carousel in the app |
| `HomePill` | `HomeScreen.kt` | Home's chip row |
| `MessageState`, `PillTextField` | `Common.kt` | every error state and every text field |
| `SongRow` sleeve corner | `Common.kt` | every track list |
| `FloatingTabBarDefaults.colors` | `FloatingTabBar.kt` | the bottom bar on every tab |

---

## Screen by screen

`done` = rebuilt on Pebble components. `token` = wears Pebble's colour and type
through the theme and the shared primitives, with its own layout still to be
rebuilt by hand.

| Screen | State | What is left |
|---|---|---|
| Home | partial | Section headings, chip row, quick-access grid (now `PebbleCard` tiles) and every sleeve card are Pebble. The lead hero shelf still uses Apple's full-bleed card |
| Library | partial | Segment bar is `PebblePill`s with a `PebbleRoundButton` for New folder; headings and cards are Pebble. The device link list should become `PebbleNavRow` rows in one card |
| Search | partial | Filter chips are `PebblePill`s and the field is a Pebble pill. Result rows and the top-result card still to convert |
| Now Playing | token | The deck still paints Apple's glass. Convert the top bar to `PebbleTopBar` on a `PebbleRoundButton`, the scrubber to `PebbleMeter`, the queue sheet to `PebbleSheetHeader` + `PebbleSongRow` |
| Lyrics | token | Keep the scroll; set the lines in `PebbleType.title` and the active line in `accent` |
| Detail (album / artist / playlist) | token | Header → `PebbleTopBar` + `PebblePlayButton`; tracklist → `PebbleSongRow(index = …)` inside one `PebbleCard` |
| Settings | done | — |
| Equalizer | token | Bands → `PebbleCard` + `PebbleMeter`; presets → `PebbleSegmented` |
| Sources | token | Source list → `PebbleNavRow`; add-source sheet → `PebbleSheetHeader` |
| Local Music | token | Filter field → `PebbleSearchField`; list → `PebbleSongRow` |
| Flow | token | Cover and blurb → `PebbleCard`; start button → `PebblePrimaryButton` |
| Replay | token | Story cards → `PebbleCard`; rank badge → `PebbleBadge` |
| Downloads | token | Rows → `PebbleSongRow`; header stats → `PebbleStat` |
| History | token | Rows → `PebbleSongRow`; day headings → `PebbleSectionLabel` |
| Discord | token | Settings rows already inherit `SettingsRow` |
| Listen Together | token | Member rows → `PebbleNavRow`; the code → `PebbleCard` + `PebblePrimaryButton` |

The conversions above are mechanical because every one of them is "replace this
bespoke row with the Pebble row that already does the same job". Nothing in the
list needs a new component.

---

## Rules worth keeping

- **Never set a radius that is not 28, 22 or fully round.** If a corner looks
  wrong, the container is wrong, not the radius.
- **Never add a shadow to a card.** Only the floating bottom bar and the round
  buttons have one, because they are the only things that float.
- **Never use the accent for text on a page background.** It is a fill. Text is
  `ink` or `muted`, except the one line that marks the playing track.
- **A row's explanation is part of the row.** "Low battery" without "at 20%" is
  a setting nobody can change.
- **Numbers get `PebbleType.number` or `PebbleType.stat`.** A value set at body
  size is a value the page does not believe is important.

---

## Getting an APK

The Pebble build needs a JDK, an Android SDK and several gigabytes of heap, so
it is built by CI rather than by hand. `.github/workflows/pebble-apk.yml` runs on
every push that touches the Pebble package, the shared screens or the app's UI,
and on manual dispatch:

1. Push the repo (or open **Actions → Pebble APK → Run workflow**).
2. Open the finished run and download **auris-pebble-apk** from its artifacts.

That APK is the `dev` flavour's debug build: package `com.dev.bitchord`, so it
installs *beside* the app already on the phone rather than over it, and it needs
no keystore or secrets. For the signed, minified build, use **Android Draft
APK** — the same project with the fork's key wired in.

Locally, if you have Android Studio:

```bash
./gradlew :app:assembleDevDebug
# app/build/outputs/apk/dev/debug/
```
