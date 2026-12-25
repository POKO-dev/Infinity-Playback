<div align="center">

<img src="docs/assets/oxytocin-icon.png" alt="Oxytocin Icon" width="108" height="108" />

# Oxytocin

**A clean, calm, offline-first music player for Android.**

No accounts. No ads. No clutter. Just your music library, hi-res audio, animated album covers, synced lyrics, and an interactive 3D soundstage.

<p>
  <a href="https://github.com/POKO-dev/Oxytocin/releases/latest">
    <img src="https://img.shields.io/badge/Download-Latest%20APK-EC6CA6?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest APK" />
  </a>
  <a href="https://github.com/POKO-dev/Oxytocin/releases/latest">
    <img src="https://img.shields.io/github/v/release/POKO-dev/Oxytocin?style=for-the-badge&label=Version&color=7C8CFF" alt="Latest Release" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Android-8.0%2B-1E2433?style=flat-square" alt="Android 8+" />
  <img src="https://img.shields.io/badge/License-GPL--3.0-1E2433?style=flat-square" alt="GPL-3.0" />
  <img src="https://img.shields.io/badge/Offline%20First-No%20Ads%20%7C%20No%20Account-1E2433?style=flat-square" alt="Offline First" />
</p>

</div>

---

## Why Oxytocin?

Most music players feel either outdated or overloaded with feeds, upsells, and visual noise. **Oxytocin** focuses on what actually matters when you press play — fast access to your local library, crisp typography, smooth motion, and an immersive player that adapts naturally to every album cover.

---

## Highlights

- **Immersive Now Playing:** Edge-to-edge album artwork that dissolves smoothly into a color-matched ambient backdrop, centered typography, borderless frosted controls, and full-screen animated album art when available.
- **Clear Audio Quality & Dolby Logos:** Gold hi-res readouts (`24-bit · 96 kHz`), teal lossless (`16-bit · 44.1 kHz`), clean `Lossy` labels, and authentic Dolby emblems for Atmos, TrueHD, Digital+, AC-4, and Digital tracks.
- **Interactive 3D Soundstage:** Visualize where vocals, bass, drums, and surround channels sit during playback, then move your listening position and head angle in real time.
- **Two-Stage Synced Lyrics:** Pull up the bottom **Lyrics** bar for a quick three-line peek without leaving the player, or tap to open full-screen synced lyrics with word-by-word highlighting and depth blur.
- **Smart Queue That Learns You:** Picks upcoming songs from tracks you finish, skips you avoid, songs you listen to together, and time of day — never trapped in a single genre.
- **Offline Covers & Lyrics:** Download animated covers, high-resolution artwork, word-synced lyrics, and metadata in bulk so your library stays rich even in airplane mode.
- **Clean Typography & Optional Sakura Pink Theme:** Uses bundled multi-weight **Inter** by default (with custom TTF font import supported), plus an optional pastel **Sakura Pink** theme tucked under **Settings → Look & Feel**.
- **Built for Everyday Android:** Fast differential library scanning, WhatsApp/voice-note & lossy folder filters on first launch, built-in **Software Update** checker, HyperOS Super Island focus lyrics, optional **Cute Cats** companion, and experimental **HDR Display** support.

---

## Download & Install in 30 Seconds

New to GitHub? Here is all you need to do:

1. Tap **[Download Latest APK](https://github.com/POKO-dev/Oxytocin/releases/latest)** above.
2. Download **`Oxytocin-*-githubRelease-arm64-v8a.apk`** (fits almost every modern Android phone).
   - If Android says the file is incompatible, grab the universal **`Oxytocin-*-githubRelease.apk`** instead.
3. Open the downloaded file from your notification bar or **Files → Downloads**.
4. Allow **Install unknown apps** if Android asks, then tap **Install**.
5. Pick your music folder on launch and start listening.

Future updates install right inside the app from **Settings → Updates & About → Software Update**.

---

## Build From Source

```bash
git clone https://github.com/POKO-dev/Oxytocin.git
cd Oxytocin
./gradlew assembleGithubRelease
```

---

## Credits & License

Oxytocin is free, open-source software licensed under the **GNU General Public License v3.0 (GPL-3.0-or-later)**.

- **Main Developer:** [POKO-dev](https://github.com/POKO-dev)
- **Original Base Project:** [Rhythm](https://github.com/cromaguy/Rhythm) by Anjishnu Nandi (`cromaguy`) — GPL-3.0
- **Audio DSP & Lyrics Blur Reference:** [Mochy Music](https://github.com/realidkroo/Mochy-Music) by `realidkroo` — GPL-3.0
