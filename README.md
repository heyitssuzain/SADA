# SADA

**An audio space for the soul.**

SADA is a local-first Android listening app for reviewed Islamic audio: naat, nasheed, manqabat, hamd, Qur'an, durood and salam, lectures and duas. It reuses a proven Media3 playback foundation and puts a **verified-recording gateway** in front of every play and download.

There is no account, no cloud library, no advertising SDK and no analytics.

[Android APK workflow](https://github.com/heyitssuzain/SADA/actions/workflows/android-apk.yml) · [Releases](https://github.com/heyitssuzain/SADA/releases) · [Verification policy](docs/VERIFICATION.md) · [Catalog](docs/CATALOG.md) · [Privacy](docs/PRIVACY.md) · [Build](docs/BUILDING.md)

---

## The rule that shapes the app

> A title, a channel name, an AI score or a keyword can suggest a candidate. **Only an exact recording identity with an `APPROVED` review can play or download.**

The gate is not a filter applied to one screen. `IslamicContentGateway` is consulted before stream resolution, queue insertion, fallback resolution, downloads, retries and resumes. A recording that is `PENDING`, `REJECTED` or `SUSPENDED` is not playable, and an approved recording still needs a separate per-recording offline grant to be saved.

SADA never silently substitutes another video to keep playback alive, and it has no arbitrary external-URL playback path.

---

## What is in the app

- **Home** — greeting, the reviewed collection, category rails, recent listening and recently reviewed recordings.
- **Explore** — eight categories, twelve language-aware discovery lanes, recently reviewed recordings, Arabic/Urdu sections and popular creators.
- **Search** — multi-query discovery (Arabic, Urdu, Hindi, English and Roman Urdu), pagination, provider suggestions, approved results, and a visually distinct *unverified candidates* section that cannot be played.
- **Review queue** — candidate requests are stored locally and can be exported as JSON for the catalog maintenance workflow.
- **Library** — favourites, playlists, downloads, listening history.
- **Settings** — playback, reduced motion, privacy, verification and data controls.
- **Mini player + Now Playing** — large artwork, queue, seek, shuffle, repeat, play next, 0.5×–2× speed, sleep timer, favourites and playlists.
- **Editorial screens** — verification policy, privacy statement, sources and licensing, about.
- Arabic and Urdu metadata is rendered with the platform's shaping and RTL direction rather than transliterated away.
- Reduced Motion is honoured from both the app preference and the system animation setting.

---

## The reviewed catalog (v1)

30 recordings are bundled, all `APPROVED` and all **streaming-only**:

| Category | Count |
| --- | ---: |
| Qur'an | 6 |
| Naat | 7 |
| Nasheed | 3 |
| Hamd | 2 |
| Manqabat | 3 |
| Durood & Salam | 3 |
| Lectures | 3 |
| Duas | 3 |
| **Total** | **30** |

Every seeded identity was resolved through the provider's public oEmbed endpoint on **14 December 2026** and matched to its title and publishing channel. The full table, credits and the licensing caveat are in [`docs/CATALOG.md`](docs/CATALOG.md).

Approval here is an **editorial review of the recording identity and its suitability for this collection**. It is not a scholarly endorsement of every statement in a lecture, a fatwa, or a claim of rights ownership.

---

## Architecture

```
                 InnerTube discovery
                         │
                 SadaSearchRepository
                         │
          ┌──────────────┴──────────────┐
          │                             │
   APPROVED registry              Advisory candidates
   (canonical metadata)           (never playable)
          │
   IslamicContentGateway  ◄──── Room `verified_recordings`
          │                     ▲
   MusicPlayerManager           │ bundled JSON + validated updates
   DownloadManager              │
          │
  Media3 / ExoPlayer / MediaSessionService
```

### Reused foundation

The playback engine is not reimplemented. The project preserves the proven pieces from Suziee under the `com.sada.audio` namespace:

- InnerTube client, search ranking, audio policy and native stream resolver.
- Media3 player manager, media session service, queue/failure/coordinator/sync logic.
- Progressive and HLS downloads, download file policy, artwork repository.
- Room entities/DAOs, preferences, lyrics clients, equalizer, visualizer and the dormant Last.fm client.

### Added for SADA

- `content/` — registry models, validation, DAO/repository, gateway, classifier, search wrapper and playlist ordering.
- `assets/registry/approved_recordings.json` — the bundled reviewed catalog.
- A completely new Compose UI: theme, icons, components, ten screens, navigation shell and the registry splash.
- Gateway authorization at every playback and download entry point.
- Offline permission that is granted **per recording**, never per category.

See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) and [`docs/REUSE.md`](docs/REUSE.md) for file-level detail.

---

## Build and install

Requirements: JDK 17, Android SDK 35 and Gradle 8.11.1. The repository intentionally has no vendored Gradle wrapper; CI installs Gradle explicitly.

```bash
git clone https://github.com/heyitssuzain/SADA.git
cd SADA
echo "sdk.dir=/path/to/android-sdk" > local.properties
gradle testDebugUnitTest
gradle assembleDebug assembleRelease
```

The authoritative build runs in GitHub Actions:

1. Open the [Android APK workflow](https://github.com/heyitssuzain/SADA/actions/workflows/android-apk.yml).
2. Choose the latest successful run on `main`.
3. Download the `sada-debug-apk` or `sada-release-apk` artifact and install it on Android 8.0+ (API 26).

Latest local validation: Gradle 8.11.1 `testDebugUnitTest` passed the expanded JVM suite, and `assembleRelease` produced an `apksigner`-verified 4096-bit RSA signed APK (v1.1.0). GitHub Actions run [`49252371309`](https://github.com/heyitssuzain/SADA/actions/runs/49252371309) repeated the checks successfully; the tag run [`49253460909`](https://github.com/heyitssuzain/SADA/actions/runs/49253460909) published the release.

The latest release is [SADA v1.1.0](https://github.com/heyitssuzain/SADA/releases/tag/v1.1.0), with a signed APK and matching SHA-256 checksum. The previous release is [v1.0.0](https://github.com/heyitssuzain/SADA/releases/tag/v1.0.0).

The release APK is signed with the repository's **demo release key** (`keystore/sada-release.jks`; credentials are in the committed `keystore.properties`). It is installable and updatable for testing, but a production release must replace it and inject secrets through `KEYSTORE_FILE`, `STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

---

## Tests

CI runs JVM unit tests before assembling APKs. The suite covers the required acceptance scenarios without a device or network:

- approved naat playback, unverified content, mainstream Islamic titles that are *not* approved;
- pending, rejected and suspended statuses, provider mismatch;
- playback authorization, re-resolution identity stability, per-recording download permission;
- registry parsing and fail-closed validation;
- RSA/SHA-256 manifest signature verification, stale-version rejection and suspension merge rules;
- multi-query discovery, Arabic/Urdu/Hindi language routing, pagination, exact-ID deduplication and partial failures;
- confidence levels and false-positive rejection;
- advisory classification, queue arithmetic and playlist reorder rules.

See [`docs/TESTING.md`](docs/TESTING.md) for the scenario-to-test map. The tests are JVM tests; no instrumented/emulator suite is included.

---

## Privacy and honest limits

- Data is stored in the app's private storage; Android backup is disabled.
- Network access is for discovery, stream resolution, artwork and optional lyrics. The provider sees standard request information such as IP address and user agent.
- There is no login, tracking, ads, Firebase, Supabase or paid third-party API.

**Limits:**

- The verification gate lives in the client. It makes the shipped app fail closed; it is **not tamper-proof DRM** and must not be described as one.
- Offline saving is implemented but currently **disabled for every bundled recording** because the provider's terms do not clearly permit offline copies.
- SADA does not host or license the recordings. Streaming through the provider is subject to the provider's terms and the rights of reciters/publishers.
- No signed registry-update channel is enabled by default (`REGISTRY_MANIFEST_URL` and `REGISTRY_PUBLIC_KEY` are blank). The mechanism is implemented and documented in [`docs/CATALOG_UPDATES.md`](docs/CATALOG_UPDATES.md).
- Discovery results depend on the provider and its ranking; SADA never fabricates search results.
- Playback availability depends on the provider; a video can be removed, age-restricted or region-blocked after review.
- Only the YouTube provider is supported.
- The release key in this repository is a public demo key, not a store-ready signing identity.

Read [`docs/VERIFICATION.md`](docs/VERIFICATION.md), [`docs/PRIVACY.md`](docs/PRIVACY.md) and [`docs/CATALOG.md`](docs/CATALOG.md) before distributing the app.

---

## Repository layout

```
SADA/
├── .github/workflows/android-apk.yml
├── app/src/main/assets/registry/approved_recordings.json
├── app/src/main/java/com/sada/audio/
│   ├── content/          # registry, gateway, classifier, search wrapper
│   ├── data/             # Room, preferences, discovery, artwork, lyrics
│   ├── downloads/        # progressive + HLS downloads (gated)
│   ├── playback/         # Media3 manager, service, queue, visualizer
│   └── ui/               # theme, components, screens, navigation
├── app/src/test/         # JVM acceptance tests
├── docs/
└── keystore/             # demo release key and its properties
```

---

## Credits and corrections

SADA is built on the playback foundation of Suziee. Recordings remain the work of their reciters, publishers and channels; see the catalog for credits.

To request a correction or removal, open an issue with the **provider and exact recording id** (or URL). Reviews can move an entry to `REJECTED` or `SUSPENDED`, which blocks playback, queueing and downloads on the next check.

SADA is not affiliated with YouTube, any reciter or any channel listed in the catalog.
