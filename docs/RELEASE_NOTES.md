# SADA

**An audio space for the soul.**

SADA is a local-first Android app for reviewed Islamic audio: naat, nasheed, manqabat,
hamd, Qur'an, durood and salam, lectures and duas. There is no account, no cloud library,
no advertising SDK and no analytics.

## Highlights

- **30 reviewed recordings** bundled at first install: Qur'an 6, Naat 7, Nasheed 3, Hamd 2,
  Manqabat 3, Durood & Salam 3, Lectures 3, Duas 3.
- **Verified-recording gateway** in front of playback and downloads. A title, keyword or
  classifier score can only suggest a candidate; only an exact recording identity with an
  `APPROVED` review can play.
- **Five destinations** — Home, Explore, Search, Library, Settings — plus a mini player and
  Now Playing screen.
- **Editorial black theme** with Arabic and Urdu metadata, RTL support and reduced-motion
  handling.
- **Local-first storage** using Room and DataStore. No login, Firebase, Supabase or paid API.
- Playback foundation: Media3/ExoPlayer, background playback, notification controls, queue,
  speed control, sleep timer, playlists, favourites and history.

## Install

Download the `SADA-<tag>-release.apk` asset attached to this release and open it on an
Android 8.0+ (API 26) device. Allow installation from the file manager or browser you used if
Android asks.

The matching `.sha256` asset can be checked with:

```bash
sha256sum -c SADA-<tag>-release.apk.sha256
```

## Verification

- JVM unit tests cover the 13 required acceptance scenarios, registry validation, manifest
  signature verification, classifier advisory behaviour, queue arithmetic and playlist
  ordering.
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
- No signed registry-update channel is wired in this build.
- Only the YouTube provider is supported.
- Playback depends on provider availability; a recording can be removed, age-restricted or
  region-blocked after review.

See the repository docs for the verification policy, privacy statement, catalog credits and
build instructions.
