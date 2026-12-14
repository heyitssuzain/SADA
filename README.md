# SADA

**An audio space for the soul.**

![SADA app icon](docs/sada-icon-preview.png)

SADA is a local-first Android discovery app for Islamic audio: naat, nasheed, manqabat, hamd, Qur'an, durood and salam, lectures and duas. It reuses a proven Media3 playback foundation and filters discovered YouTube results with a **metadata-based ALLOW / REVIEW / BLOCK gate** backed by optional signed registry overrides.

There is no account, no cloud library, no advertising SDK and no analytics.

[Android APK workflow](https://github.com/heyitssuzain/SADA/actions/workflows/android-apk.yml) · [Releases](https://github.com/heyitssuzain/SADA/releases) · [Verification policy](docs/VERIFICATION.md) · [Catalog](docs/CATALOG.md) · [Verified channels](docs/CHANNELS.md) · [Privacy](docs/PRIVACY.md) · [Build](docs/BUILDING.md)

---

## The rule that shapes the app

> A strong title-level Islamic match with no unrelated-content conflict is **ALLOW** and immediately playable. Ambiguous metadata is **REVIEW**; unrelated mainstream audio is **BLOCK**. Only ALLOW enters the playback pipeline.

The gate is not a filter applied to one screen. `IslamicContentGateway` is consulted before stream resolution, queue insertion, fallback resolution, retries and resumes. A signed registry can still suspend or reject an exact recording, and dynamic discoveries are streaming-only unless a registry entry grants offline permission.

SADA never silently substitutes another video to keep playback alive, and it has no arbitrary external-URL playback path.

---

## What is in the app

- **Home** — a short listening desk: the featured artist (Hafiz Tahir Qadri), followed channels, scholar directory shortcuts, live Naat/Nasheed/Speech/Quran shelves, and Recently Played.
- **Channels** — a searchable directory of 121 verified official channels with reciter, organisation, scholar, Qur'an, international and Dawat-e-Islami filters, follow/unfollow and channel pages with recent and genuinely popular uploads.
- **Explore** — the original overview is still one tap from the Channels header: eight categories, twelve language-aware discovery lanes, registry picks, Arabic/Urdu sections and popular creators.
- **Search** — global discovery across recordings, reciters, scholars, verified channels and categories, with pagination, provider suggestions, playable ALLOW results and a distinct *Needs review* section that cannot be played.
- **My Islamic Audio Preferences** — twelve category toggles, followed reciters/scholars/channels, mute/block, and discovery filters applied consistently on-device.
- **Review queue** — REVIEW metadata can be stored locally and exported as JSON for the catalog maintenance workflow.
- **Library** — favourites, playlists, downloads with eligibility and storage usage, listening history.
- **Settings** — playback, reduced motion, audio preferences, privacy, content-filter information and data controls.
- **Mini player + Now Playing** — edge-to-edge player, prominent artwork, queue, seek, shuffle, repeat, play next, 0.5×–2× speed, sleep timer, favourites and playlists.
- **Editorial screens** — content-filter policy, privacy statement, sources and licensing, about.
- Arabic and Urdu metadata is rendered with the platform's shaping and RTL direction rather than transliterated away.
- Reduced Motion is honoured from both the app preference and the system animation setting, including transitions and any automatic movement.

---

## Discovery and the registry override

SADA dynamically discovers Islamic audio through the existing InnerTube client. Results are filtered by title, description, tags/category metadata where available, creator/channel identity and language-aware normalization.

A bundled 30-recording registry remains as a deliberate override layer, all **streaming-only**:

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

The registry can approve an exact identity, grant an offline copy, or suspend/reject. A metadata ALLOW cannot override a registry suspension. The full table and licensing caveat are in [`docs/CATALOG.md`](docs/CATALOG.md).

Approval here is an **editorial and rights/metadata control**. Neither the filter nor the registry is a scholarly endorsement of every statement in a lecture, a fatwa, or a claim of rights ownership.

---

## Architecture

```
                 InnerTube discovery
                         │
        ┌────────────────┴────────────────┐
        │                                 │
  DiscoveryEngine                  HomeDiscoveryRepository
  (queries/pagination/cache)       (hero + 8 discovery rails)
        │                                 │
        └────────────────┬────────────────┘
                         │
               IslamicContentGateway
          metadata ALLOW / REVIEW / BLOCK
                         │            ▲
                 ALLOW results        │ signed registry overrides
                         │            │ Room `verified_recordings`
                 MusicPlayerManager   │
                 DownloadManager      │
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

- `content/` — metadata filter, discovery engine/cache, registry override, gateway, home feed assembler and playlist ordering.
- `assets/registry/approved_recordings.json` — optional bundled override catalog.
- A completely new Compose UI: theme, dynamic Home hero, custom adaptive icon, components, screens, navigation shell and registry splash.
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

Latest local validation: Gradle 8.11.1 `testDebugUnitTest` passed 86 JVM tests, and `assembleRelease` produced an `apksigner`-verified 4096-bit RSA signed APK (v1.2.0). GitHub Actions run [`49269871019`](https://github.com/heyitssuzain/SADA/actions/runs/49269871019) repeated the checks successfully; the tag run [`49271051164`](https://github.com/heyitssuzain/SADA/actions/runs/49271051164) published the release.

The latest release is [SADA v1.2.0](https://github.com/heyitssuzain/SADA/releases/tag/v1.2.0), with a signed APK and matching SHA-256 checksum. Previous releases: [v1.1.0](https://github.com/heyitssuzain/SADA/releases/tag/v1.1.0) and [v1.0.0](https://github.com/heyitssuzain/SADA/releases/tag/v1.0.0).

The release APK is signed with the repository's **demo release key** (`keystore/sada-release.jks`; credentials are in the committed `keystore.properties`). It is installable and updatable for testing, but a production release must replace it and inject secrets through `KEYSTORE_FILE`, `STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

---

## Tests

CI runs JVM unit tests before assembling APKs. The suite covers the required acceptance scenarios without a device or network:

- dynamic ALLOW playback, REVIEW/BLOCK exclusion, registry suspension overrides;
- Naat, Nasheed, Quran, Bayan/Taqreer, Dua/Durood positive recognition;
- mainstream/Bollywood/anime/remix false-positive rejection and description-only ambiguity;
- pending/rejected/suspended statuses and provider mismatch;
- playback authorization, re-resolution identity stability and registry-only download permission;
- registry parsing and fail-closed validation;
- RSA/SHA-256 manifest signature verification, stale-version rejection and suspension merge rules;
- multi-query discovery, Arabic/Urdu/Hindi language routing, pagination, exact-ID deduplication and partial failures;
- Home hero/rail assembly, ALLOW-only rails and cache round-trip;
- queue arithmetic and playlist reorder rules.

See [`docs/TESTING.md`](docs/TESTING.md) for the scenario-to-test map. The tests are JVM tests; no instrumented/emulator suite is included.

---

## Privacy and honest limits

- Data is stored in the app's private storage; Android backup is disabled.
- Network access is for discovery, stream resolution, artwork and optional lyrics. The provider sees standard request information such as IP address and user agent.
- There is no login, tracking, ads, Firebase, Supabase or paid third-party API.

**Limits:**

- The metadata filter and registry gate live in the client. They make the shipped app best-effort and fail closed; they are **not tamper-proof DRM** and must not be described as one.
- Offline saving is implemented but currently **disabled for dynamic discoveries and every bundled recording** because the provider's terms do not clearly permit offline copies.
- SADA does not host or license the recordings. Streaming through the provider is subject to the provider's terms and the rights of reciters/publishers.
- No signed registry-update channel is enabled by default (`REGISTRY_MANIFEST_URL` and `REGISTRY_PUBLIC_KEY` are blank). The mechanism is implemented and documented in [`docs/CATALOG_UPDATES.md`](docs/CATALOG_UPDATES.md).
- Discovery results depend on the provider and its ranking; SADA never fabricates search results, trending numbers or popularity metrics.
- Metadata filtering can misclassify unfamiliar content. REVIEW results are excluded rather than guessed into the queue.
- Playback availability depends on the provider; a video can be removed, age-restricted or region-blocked after discovery.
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
