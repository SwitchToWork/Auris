# Pebble redesign — roadmap

What is being changed, in what order, and what "done" means for each phase.
The design is settled (see `Auris-Pebble-Prototype.html`); this is the work of
getting the app to match it without losing a feature.

## The rule that decides every question below

**Layout moves, behaviour does not.** Every callback, state holder, gesture,
queue action, download state and setting stays exactly where it is. What changes
is the container a row sits in, the type it is set in, the radius of the card
behind it, and the spacing between it and the next thing. If a change would
require touching `MainViewModel`, it is out of scope.

## Where the app is now

| Layer | State |
|---|---|
| Colour | Done — `PebblePalette`, sage default, sleeve-tinted on pages that have artwork |
| Type | Done — Pebble's scale in `Theme.kt`, OneGitSans as the default face |
| Components | Done — `ui/pebble` (cards, rows, pills, segments, charts, sheets) |
| Shell | Partial — tab bar is icon-only; mini player still the old bar |
| Screens | **Not started** — each still draws its own rows and headings |

That last row is the whole job. Nine of the ten "it looks the same" problems are
per-screen code, not theme code.

## Phases

### Phase 0 — the shell (1 push)
The frame around every screen, so progress is visible on every tab at once.

- [x] Tab bar: glyphs only, 60dp pill, accent disc on the selected tab
- [ ] Mini player: one 20px card above the bar, progress hairline inside it
- [ ] Page head: `eyebrow` over `title` as one component (`PebblePageHeader`)
- [ ] Screen background: the wash, not flat `background`

Done when: every tab shows the new frame, and no screen looks broken.

### Phase 1 — Now Playing (1 push)
The most-seen screen, and the one with the most bespoke code (3,500 lines).

- [ ] Header: round back button, eyebrow from the source, two round actions
- [ ] Sleeve: 26dp radius, page palette from the artwork (already reads it)
- [ ] Scrubber: `PebbleMeter` with the knob, times in muted 11.5
- [ ] Transport: 64dp accent puck, glyphs at 25, spacing by the card grid
- [ ] Action row: queue, lyrics, cast, sing, equaliser — muted, one hairline above
- [ ] Queue sheet: `PebbleSheetHeader` + `PebbleSongRow`

Done when: nothing on the deck is a Material `IconButton`, and the queue sheet
opens, reorders and removes exactly as before.

### Phase 2 — Home and Library (1 push)
- [ ] Home: greeting/eyebrow head, chips as pills, quick grid as cards
- [ ] Home: hero shelf → the same `PebbleTile` row as every other shelf
- [ ] Library: segment bar as pills, link list as one card of `PebbleNavRow`s
- [ ] Both: section labels at 15/600 muted, `Show all` as accent text

### Phase 3 — Search and Detail (1 push)
- [ ] Search: pill field, `PebbleSegmented` for the source switcher
- [ ] Search: recent/suggestion/typeahead rows → `PebbleSongRow`
- [ ] Detail: header (sleeve + facts + four round actions, one filled)
- [ ] Detail: tracklist as one card, numbered in muted

### Phase 4 — the long tail (2–3 pushes)
Settings (started), Equaliser, Sources, Local music, Flow, Replay, Downloads,
History, Discord, Listen Together, Podcasts, Radio, Classipod, Onboarding.

Most of these already inherit `SettingsGroup`/`SettingsRow`, so they are mostly
a page head and a card, not a rebuild.

### Phase 5 — the sheets and dialogs (1 push)
~20 sheets: song actions, source picker, sleep timer, automix, sync, lyrics
sources. `PebbleSheetHeader` + cards; no structural change.

## Definition of done, per screen

A screen is done when all five hold:

1. It opens with a page head (eyebrow + name), not a bare title.
2. Every list sits in a card, divided by hairlines inset past the leading edge.
3. Nothing uses a radius that is not 28, 22 or pill.
4. No text is set below 12sp, and no heading is set in `displayLarge`.
5. Every control the screen had before still works — checked by hand, on device.

## Risks, and how each is handled

| Risk | Handling |
|---|---|
| A row's callbacks are threaded through five layers | Rows keep their signature; only their body changes |
| Compose can't be compiled here (2 GB RAM) | CI builds each push; a red build reports itself into `.ci/` |
| Artwork-tinted pages fight the sage palette | `PebblePalette.of(art)` already resolves this; pages opt in |
| Desktop targets drift | They are manual-only now; sharedUi changes are source-compatible |
| A screen looks worse at 320dp | Every phase is checked at 320, 390 and 412 before pushing |

## Order of work, and why

Shell first because it is visible on every screen and cheap. Now Playing second
because it is what the app *is* — a music player — and because its deck is the
one place the old design still shouts. Home and Library third because they are
the two tabs people open most. Search and Detail after that, then the tail.

Each phase is one push, so there is always a build you can install and reject.
