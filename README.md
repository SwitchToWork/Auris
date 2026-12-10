<div align="center">

<br/>

<img src="Logo.png" alt="Pebblify" width="150" />

# Pebblify

**A lossless-first music player for Android.**
Local library, YouTube Music, and sources you add yourself.

<br/>

[![Licence](https://img.shields.io/badge/Licence-GPL--3.0-111111?style=for-the-badge&labelColor=F2F5EA)](https://github.com/SwitchToWork/Pebblify/blob/main/LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B-111111?style=for-the-badge&labelColor=F2F5EA&logo=android&logoColor=111111)](#overview)
[![Telegram](https://img.shields.io/badge/Telegram-support-111111?style=for-the-badge&labelColor=F2F5EA&logo=telegram&logoColor=111111)](https://t.me/WorkFluentlySupport)
[![Issues](https://img.shields.io/badge/Issues-open-111111?style=for-the-badge&labelColor=F2F5EA&logo=github&logoColor=111111)](https://github.com/SwitchToWork/Pebblify/issues)

<br/>

[Overview](#overview) · [Features](#features) · [Download](#download) · [Build](#build-from-source) · [Support](#support) · [Credits](#credits--license)

</div>

> [!IMPORTANT]
> Pebblify is a community fork of [BitChord](https://github.com/kushagrasinghx/BitChord) by [kushagra](https://github.com/kushagrasinghx). The original app is his work and the credit is his. This fork adds the interface and features described below.

> [!NOTE]
> Pebblify is not affiliated with, endorsed by, or connected to Google, YouTube, Deezer, Tidal, or any other service named here.

---

<img src="docs/dot.png" width="10" height="10" /> **OVERVIEW**


Pebblify plays **your** music: files on the device, YouTube Music, and any source you add. One library, one queue, one set of downloads, lyrics, scrobbling and presence.

It is Android-only. No ads. No telemetry. No account required to use it. No "Pro" tier.

| | |
|---|---|
| **Package** | `com.dev.pebblify` |
| **Version** | 3.3.0 (versionCode 135) |
| **Android** | 8.0 (API 26) and newer |
| **Licence** | GNU GPL v3.0 |

---

<img src="docs/dot.png" width="10" height="10" /> **SCREENSHOTS**

<div align="center">
<img src="docs/screens.png" alt="Now Playing, Lyrics with live colour from the cover, and the You tab" width="100%" />
</div>

<img src="docs/dot.png" width="10" height="10" /> **FEATURES**


### Audio

- **JamesDSP** — reverb, bass boost, stereo width, tube warmth and a safety limiter, by **James Fung**, running inside the app's own playback stream. Used with permission, GPL-licensed, with its source and notices shipped in the app.
- **Honest lossless numbers** — stats and Discord presence report the decoded PCM rate (1411 / 4608 kbps), never a guess from the container.
- **Automix V2** — DJ-style transitions with beat locking, entrance rescoring and vocal gating.

### Interface

- **Pebble design language** — a tinted page, flat cards with a wide radius, a single accent used as a fill, and a heavy, tight type scale. The page takes its colour from the sleeve; Pebble decides what to do with it. See [PEBBLE.md](PEBBLE.md).
- **Live colour** — the accent, and optionally the whole room, follows the cover of what is playing.
- **Full-bleed Now Playing** — large artwork and a seeded palette that follows the current cover.
- **Folding glass navigation** — one bar that folds as you scroll, with a search pill that docks on the keyboard.
- **Themes** — light, dark and pitch black, with reduced-motion support.

### Listening

- **Flow** — an endless personal mix that unlocks at 16 favourites, learns from skips and bans, refreshes hourly, survives restarts, and never autoplays until you press play.
- **Classipod** — an iPod Classic theme with click-wheel navigation and Cover Flow.
- **Sing** — karaoke mode that turns the lead vocal down so you can sing over the track.
- **Lyrics** — word-level sync, translation and romanisation, with a per-track offset when a sheet runs ahead or behind.

### Library

- **Downloads** play at your chosen quality while online, with the downloaded file kept as the offline fallback.
- **Save cover art** from any song menu.
- **Replay** in Library through a Customisation toggle rather than taking over Home.
- **Backup and restore** — every preference, exported and merged back, credentials excluded.

---

<img src="docs/dot.png" width="10" height="10" /> **DOWNLOAD**


Grab the latest APK from [Releases](https://github.com/SwitchToWork/Pebblify/releases).

| APK | Use it for |
|---|---|
| `…-arm64-v8a.apk` | **Almost every phone** — recommended |
| `…-armeabi-v7a.apk` | Older 32-bit devices |

- Sideloading requires **Install unknown apps** permission for whichever app you download it with.
- Every release is signed with the same key, so updates install over the old build and your library, downloads and settings carry over.
- The APK is built per architecture, not as one universal file — a universal build carries every set of native libraries and lands around 200 MB.

---

<img src="docs/dot.png" width="10" height="10" /> **BUILD FROM SOURCE**


JDK 21 and the Android SDK (**compileSdk 37**) are required. The desktop and backend trees are upstream code and are not part of the Pebblify build.

```bash
./gradlew :app:assembleDebug          # debug
./gradlew :app:assembleDevRelease     # minified, R8-optimised
```

A signed, installable APK is produced by the APK workflow: **Actions → Run workflow**. It signs with the fork's stable key so it updates over previous installs.

Last.fm credentials are optional and read from `local.properties`. Scrobbling stays unavailable until they are provided.

---

<img src="docs/dot.png" width="10" height="10" /> **SUPPORT**


Pebblify is free and open source, and it is staying that way. A star, a bug report or a pull request is worth as much as a donation.

- **Telegram** — [@WorkFluentlySupport](https://t.me/WorkFluentlySupport)
- **Discord** — [discord.gg/8VnWqcuzqg](https://discord.gg/8VnWqcuzqg)
- **Issues** — [github.com/SwitchToWork/Pebblify/issues](https://github.com/SwitchToWork/Pebblify/issues)

<details>
<summary><b>Donations</b></summary>

| Asset | Address |
|---|---|
| **Nano (XNO)** — instant, feeless, no minimum | `nano_1zqdw3qf1z8k3jx8jintaiwpo3yz7zqh1me4ph5j439ts8hsppx8dzy4xcsz` |
| **USDC on Base** (EVM) | `0x3f262ee685ced4a8270cece45ebdfdb2b18f54b5` |
| **Zcash (ZEC)** — shielded unified address | `u1z9k30yyvy63f5w0jypt02kvvw6dcpcgprlhzmsgc57mw6qc8rtuc5tfd9ny4atqhr448udexhkuc8xgl0z5rd9njuxnwl7kh2ahqwcqlydt9dpr4t40eawr5st74as5jed669993epsnwuejnrwv4yrkx065pqvmt0cr8gdwggcv2djp` |

</details>

---

<img src="docs/dot.png" width="10" height="10" /> **CREDITS & LICENCE**


- **BitChord** by [kushagra](https://github.com/kushagrasinghx) — the app this fork is built on. Any redistribution of Pebblify must keep this credit.
- **Zenith** by [rezapranata089-bit](https://github.com/rezapranata089-bit/Zenith) — a fellow GPL-3.0 fork of BitChord; the unified mini/full player panel is ported from it.
- **JamesDSP** by **James Fung** — the native audio engine, used with permission.
- Everyone whose libraries and community services make the sources possible.

Third-party components and their licences are listed in [NOTICE](NOTICE).

Pebblify is free software under the **GNU General Public License v3.0**. You may use, study, share and modify it, including commercially, provided any distribution keeps this credit and ships the corresponding source under the same licence. See [LICENSE](LICENSE).

---

<img src="docs/dot.png" width="10" height="10" /> **DISCLAIMER**


Pebblify is an independent, community-driven fork. It is **not** associated with Google LLC, YouTube Music, Deezer, Tidal, or any of their parent companies.

- **No media hosting.** Pebblify does not host, upload or store copyrighted music. It is an interface to local storage and to user-authenticated or public APIs.
- **Fair use.** The software is provided for personal research, educational and fair-use purposes. You are responsible for complying with your local copyright law and the terms of any service you connect.
- **No warranty.** Provided as is, without warranty of any kind. Use it at your own discretion.
