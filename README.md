# Infinity Playback

A local-first Android music player crafted by **POKO-dev**, blending fast local playback simplicity with sculptural 2026 Ambient Blur eye candy and frosted liquid-glass **Infinity Rebound** design.

## Highlights

- **100% Local-First Experience:** Built for local audio libraries, folders, FLAC, and Hi-Res playback — zero online-streaming clutter in your face.
- **2026 Sculptural Ambient Blur Player:** Live breathing blurred album artwork behind edge-to-edge covers, offline-first Dynamic Covers, a compact top-right liquid-glass utility pill, asymmetrical sculptural Play/Next/Previous glass pills, and a thick knob-less capsule seek bar.
- **Progressive-Blur Word-Synced Lyrics:** Editorial 30sp typography, active line zoom and rise-into-place, word-by-word karaoke glow sweep, quantized `TileMode.DECAL` distance blur (sharpens instantly on scroll), pulsing instrumental interlude dots, and a peeking bottom live-lyric pill.
- **Infinity Rebound UI & Motion:** Generous nested rounded corners (`32dp` sheets, `26dp` cards, `18dp` tiles, `14dp` covers, full capsule docks & rails), smoked obsidian translucent glass, tactile spring physics, zero Material You wavy loaders, and zero cookie shapes.
- **Smart Fuzzy Offline Search:** Typo-tolerant local search across songs, albums, artists, and playlists using Damerau-Levenshtein edit distance, diacritic & punctuation normalization, acronym/subsequence matching, consonant-skeleton phonetic fallback, and cross-field multi-token ranking.
- **Speed, Pitch & Space DSP:** Native stereo IEEE-754 Freeverb + 12 dB/oct lo-fi low-pass filter with presets and Tape Link.
- **Offline & Downloads Manager:** Download and cache Dynamic Covers (played offline-first), High-Res Artwork, Word-Synced Lyrics, and Track Metadata individually or all at once.
- **HyperOS & System Polish:** Live lyric / status bar capsule hints (opt-in), background playback resilience, 120Hz hint, and a HyperOS-inspired Software Update screen backed directly by GitHub Releases.

## Official Releases & In-App Updates

Every tagged release on **POKO-dev/Infinity-Playback** publishes official minified Release APKs (`arm64-v8a` and universal) directly to [GitHub Releases](https://github.com/POKO-dev/Infinity-Playback/releases). The built-in Software Update screen automatically checks GitHub Releases, prefers your device's ABI for smaller downloads, and installs updates in-place.

## Lead Developer

- **POKO-dev** — Design, Infinity Rebound UI/UIX, Space DSP, Fuzzy Search, Offline Media Downloads, HyperOS integration, and ongoing development.

## Credits & License

Licensed under the **GNU General Public License v3.0 or later (GPL-3.0-or-later)** — see [LICENSE](LICENSE).

- Originally forked from **[Rhythm](https://github.com/cromaguy/Rhythm)** by Anjishnu Nandi (`cromaguy`) — GPL-3.0-or-later.
- Lyrics rendering concepts and visual inspiration adapted from **[Mochy Music](https://github.com/realidkroo/Mochy-Music)** by `realidkroo` — GPL-3.0-or-later.
