# SADA

**An audio space for the soul.**

SADA is a local-first Android discovery app for Islamic audio. It dynamically discovers
YouTube audio through the existing InnerTube client and filters it with a metadata-based
ALLOW / REVIEW / BLOCK gate. Strongly Islamic titles become playable immediately; ambiguous
results stay out of the queue, and clearly unrelated mainstream audio is blocked.

There is no account, no cloud library, no advertising SDK and no analytics.

## Highlights

- **Dynamic Islamic discovery**: Naat, Arabic and Urdu Nasheed, Manqabat, Hamd, Qur'an
  recitation, Durood & Salam, Bayan, Taqreer, Islamic lectures, podcasts, Duas and Tafsir.
  English, Arabic, Urdu, Hindi and Roman Urdu queries; multiple queries per lane, pagination,
  exact-ID deduplication, ranking, normalization and a 10-minute discovery cache.
- **Metadata playback filter**: title, description, tags/category metadata where available,
  creator/channel identity, category hints and exact provider id. Unicode normalization and
  word-boundary matching support Arabic, Urdu, Hindi, English and Roman Urdu.
- **Three outcomes**:
  - `ALLOW` — strong Islamic title/category evidence and no unrelated-content conflict. Playable
    immediately through the existing native resolver.
  - `REVIEW` — ambiguous, description-only, channel-only or conflicting metadata. Never queued.
  - `BLOCK` — mainstream/Bollywood/pop/anime/remix/sports or similar unrelated content.
- **Dynamic Home hero**: full-bleed artwork, real creator/category/duration metadata, Play,
  manual swipe, pagination dots, restrained auto-rotation, skeleton loading and an offline
  metadata cache. Opening Home never autoplays audio.
- **Eight discovery rails**: Naat, Nasheeds, Arabic Nasheeds, Manqabat, Bayan & Taqreer, Quran,
  Hamd & Durood, and Recently Discovered, followed by Continue Listening and Recently Played.
  Sections are labelled as discoveries, not fabricated trending rankings.
- **Signed registry overrides**: an exact recording can still be approved, suspended or
  rejected by a signed manifest. A suspension overrides metadata ALLOW. Downloads remain
  registry-only and streaming-only unless an explicit offline grant exists.
- **Player**: the Now Playing screen is edge-to-edge with safe-area-aware controls, while the
  existing Media3 player, queue, media session, background playback and stream re-resolution
  are preserved.
- **New adaptive launcher icon**: charcoal, champagne and olive crescent + mosque + audio mark
  with legacy and monochrome variants.
- **Local-first storage**: Room + DataStore; discovery metadata is persisted so dynamic
  authorization survives process death.

## Install

Download the `SADA-<tag>-release.apk` asset attached to this release and open it on an
Android 8.0+ (API 26) device. Allow installation from the file manager or browser if Android
asks.

The matching `.sha256` asset can be checked with:

```bash
sha256sum -c SADA-<tag>-release.apk.sha256
```

## Verification

- JVM tests cover dynamic ALLOW playback, REVIEW/BLOCK exclusion, Arabic/Urdu/Hindi routing,
  false-positive rejection, description-only ambiguity, registry suspensions, pagination,
  deduplication, Home feed assembly/cache and existing playback queue rules.
- CI verifies the release APK with `apksigner` before publishing this release.
- The APK is signed with the repository's demo release key. It is installable and updatable
  for testing, but it is **not** a store-ready signing identity.

## Honest limits

- Metadata filtering is best-effort, not a fatwa, a guarantee of religious suitability or a
  rights clearance. REVIEW content is excluded rather than guessed into playback.
- Client-side checks are not tamper-proof DRM.
- Dynamic discoveries are streaming-only. Offline saving requires an explicit registry grant.
- SADA does not host or license recordings. Streaming is subject to provider terms and the
  rights of reciters and publishers.
- Only the YouTube provider is supported.
- Playback depends on provider availability; a recording can be removed, age-restricted or
  region-blocked after discovery.

See the repository docs for the content-filter policy, privacy statement, catalog credits and
build instructions.