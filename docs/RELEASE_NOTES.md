# SADA

**An audio space for the soul.**

SADA is a local-first Android app for reviewed Islamic audio: naat, nasheed, manqabat,
hamd, Qur'an, durood and salam, lectures and duas. There is no account, no cloud library,
no advertising SDK and no analytics.

## Highlights

- **Expanded YouTube discovery** through the existing InnerTube client: twelve category/language
  lanes for naat, Arabic and Urdu nasheed, manqabat, hamd, Qur'an, durood, bayan, lectures,
  podcasts, duas and tafsir. Multiple queries per lane, Arabic/Urdu/Hindi/English/Roman Urdu
  routing, pagination, exact-ID deduplication, ranking, metadata normalization and a small
  in-memory cache.
- **Confidence-aware classification** (`HIGH_CONFIDENCE_CANDIDATE`, `NEEDS_REVIEW`, `REJECTED`)
  using title, description, creator/channel identity, category hints and exact provider id.
  Classification remains advisory and can never authorize playback.
- **Expandable signed catalog**: versioned manifests, RSA/SHA-256 signature verification,
  stale-version rejection, per-recording approval/revocation/suspension, and a safe Room merge.
  Updates can be hosted as static JSON + `.sig` files without an APK update.
- **Review queue in the app**: unverified candidates can be queued locally and exported as JSON
  for the human catalog-maintenance workflow. Nothing is uploaded.
- **30 reviewed recordings** bundled: Qur'an 6, Naat 7, Nasheed 3, Hamd 2, Manqabat 3,
  Durood & Salam 3, Lectures 3, Duas 3 — all streaming-only.
- **Verified-recording gateway** in front of playback and downloads. A title, keyword or
  classifier score can only suggest a candidate; only an exact recording identity with an
  `APPROVED` review can play.
- **Five destinations** — Home, Explore, Search, Library, Settings — plus a mini player and
  Now Playing screen, with trending/recently-reviewed sections, popular creators and
  Arabic/Urdu collections.
- **Editorial black theme** with Arabic and Urdu metadata, RTL support and reduced-motion
  handling.
- **Local-first storage** using Room and DataStore. No login, Firebase, Supabase or paid API.
- Playback foundation: Media3/ExoPlayer, background playback, notification controls, queue,
  speed control, sleep timer, playlists, favourites and history. The playback engine is
  preserved, not rewritten.

## Install

Download the `SADA-<tag>-release.apk` asset attached to this release and open it on an
Android 8.0+ (API 26) device. Allow installation from the file manager or browser you used if
Android asks.

The matching `.sha256` asset can be checked with:

```bash
sha256sum -c SADA-<tag>-release.apk.sha256
```

## Verification

- JVM unit tests cover the original acceptance scenarios plus multi-query discovery, language
  routing, pagination, duplicate removal, confidence classification, false-positive rejection,
  signed-update policy and suspension merge rules.
- CI verifies the release APK with `apksigner` before publishing this release.
- The APK is signed with the repository's demo release key. It is installable and updatable
  for testing, but it is **not** a store-ready signing identity.

## Honest limits

- All bundled recordings are **streaming-only**. Offline saving is implemented but denied per
  recording because the provider's terms do not clearly permit offline copies.
- The registry gate lives in the client. It makes the shipped app fail closed; it is not
  tamper-proof DRM.
- SADA does not host or license the recordings. Streaming is subject to the provider's terms
  and the rights of reciters and publishers.
- No signed registry-update channel is enabled by default. The signed updater is implemented,
  but `REGISTRY_MANIFEST_URL` and `REGISTRY_PUBLIC_KEY` must be configured for a build.
- Discovery depends on provider availability and ranking. Unverified results are never queued
  or played.
- Only the YouTube provider is supported.
- Playback depends on provider availability; a recording can be removed, age-restricted or
  region-blocked after review.

See the repository docs for the verification policy, privacy statement, catalog credits and
build instructions.
