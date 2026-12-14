# Testing

## Command

```bash
gradle testDebugUnitTest
```

The suite is pure JVM: no emulator, device or network. `unitTests.isReturnDefaultValues = true` is set for the few Android types touched indirectly.

## Required scenarios → tests

| # | Scenario | Where it is tested |
| --- | --- | --- |
| 1 | A strong Naat/Quran title is dynamically playable | `IslamicContentGatewayTest.strong Islamic title is dynamically playable...`; `ClassificationConfidenceTest` |
| 2 | A neutral or REVIEW result is not playable | `unregistered neutral recording is not playable`; `MetadataFilterTest` |
| 3 | Mainstream song with Quran/Naat in description does not pass | `MetadataFilterTest.mainstream song that only mentions Quran...` |
| 4 | Rejected recording is blocked | `rejected recording is blocked` |
| 5 | Suspended recording is blocked and overrides metadata | `suspended recording is blocked...`; `a registry suspension overrides strong title metadata` |
| 6 | Dynamic ALLOW is streaming-only | `streaming dynamic discovery is not downloadable` |
| 7 | Re-resolution keeps the same identity | `re-resolving the same identity keeps the same decision` |
| 8 | Download requires a per-recording offline grant | `approved stream without an offline grant...`; `approved download requires...` |
| 9 | Registry parsing validates and fails closed | `RegistryMapperTest` (10 cases) |
| 10 | Signed manifest verification rejects tampering | `RegistryManifestVerifierTest` (4 cases) |
| 11 | Arabic/Urdu Nasheed, Bayan, Taqreer, Dua and Durood are recognized | `MetadataFilterTest` |
| 12 | Queue arithmetic is correct | `PlaybackQueueTest` (9 cases) |
| 13 | Playlist reorder persistence math | `PlaylistOrderTest` (5 cases) |
| 14 | Multi-query discovery and language routing | `DiscoveryEngineTest` (7 cases) |
| 15 | Pagination and exact-ID deduplication | `DiscoveryEngineTest` |
| 16 | False positives are blocked; conflicting edits are REVIEW | `MetadataFilterTest`; `ClassificationConfidenceTest` |
| 17 | An Islamic channel alone cannot approve | `ClassificationConfidenceTest.an Islamic channel...`; `MetadataFilterTest` |
| 18 | Suspended recording cannot be reactivated by an older update | `RegistryUpdateTest` |
| 19 | Invalid signature and stale catalog version rejection | `RegistryManifestVerifierTest`; `RegistryUpdateTest` |
| 20 | Home hero/rails contain ALLOW results only | `HomeFeedTest` (4 cases) |
| 21 | Discovery cache survives encode/decode | `HomeFeedTest.hero and rails cache round trip...` |
| 22 | Review submission exports the exact identity | `RegistryUpdateTest.review submission export...` |

Additional coverage:

- `pending recording is blocked`
- `provider mismatch is rejected`
- `evaluate never duplicates an identity`
- `only approved records are reported as playable or granted`
- `TrackTest` duration/provider defaults

## What the tests deliberately do not do

- They do not instantiate Room, Media3 or Android `Context`.
- They do not exercise real stream resolution or provider availability.
- They do not prove that a UI tap reaches the gate; that is enforced by code review and the call sites listed in `docs/VERIFICATION.md`.
- They do not download a real catalog over HTTP; the fetch/verification/merge policy is tested as pure JVM logic and signature verification is tested with a generated RSA key.

## Manual QA checklist

Run this against CI artifacts on an Android 8.0+ device:

1. Fresh install: splash completes; the new adaptive icon appears in the launcher and Settings.
2. Home: skeleton appears, then a real discovered hero; swipe, dots and Play work; no audio starts on open.
3. Open Now Playing: it is edge-to-edge behind transparent status/navigation bars; close/queue remain reachable and the bottom controls clear the gesture bar.
4. Rotate and background the app; audio continues; notification controls work.
5. Seek, next, previous, shuffle, repeat, play next, add to queue.
6. Speed 0.5×/1×/2× persists for the session; sleep timer stops playback.
7. Search a generic devotional phrase; ALLOW and REVIEW sections are visually separate; REVIEW cannot play.
8. Search a mainstream title whose description mentions Quran/Naat; it must not be ALLOW.
9. Settings → content policy opens; no claim of tamper-proof DRM.
10. Downloads: dynamic discoveries say streaming-only; no offline save action succeeds.
11. Create a playlist, reorder with Move up/down, restart the app, confirm order.
12. Favourite/unfavourite; clear history from Settings.
13. Enable Reduce Motion; hero auto-rotation and transitions stop.
14. Switch system language/layout to an RTL locale; confirm navigation and Arabic/Urdu metadata render correctly.

## CI

Tests run before `assembleDebug`/`assembleRelease`. A failing test stops the workflow before artifacts are produced. On failure, the `sada-test-report` artifact contains the HTML report.

Latest verified local run: Gradle 8.11.1 `:app:testDebugUnitTest` — **86 tests, 0 failures** on 14 December 2026, including dynamic metadata filtering, Home hero/rails, discovery, catalog-update and review-export tests. GitHub Actions runs [`49269871019`](https://github.com/heyitssuzain/SADA/actions/runs/49269871019) and [`49271051164`](https://github.com/heyitssuzain/SADA/actions/runs/49271051164) also passed.

The workflow also uploads `sada-build-log` on every run, including failed ones. That keeps dependency-resolution, compilation and test failures inspectable without authenticated access to raw job logs. The test step retries only when the log shows a repository/network error, so a genuine failing assertion still fails immediately. A Maven Central mirror is listed ahead of the canonical host because shared CI IPs can be rate-limited with HTTP 429.
