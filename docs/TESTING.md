# Testing

## Command

```bash
gradle testDebugUnitTest
```

The suite is pure JVM: no emulator, device or network. `unitTests.isReturnDefaultValues = true` is set for the few Android types touched indirectly.

## Required scenarios → tests

| # | Scenario | Where it is tested |
| --- | --- | --- |
| 1 | Approved Naat is returned/playable | `IslamicContentGatewayTest.approved naat is playable`; `evaluate separates approved blocked and advisory candidates` |
| 2 | Unverified recording is not playable | `IslamicContentGatewayTest.unregistered recording is not playable` |
| 3 | Mainstream Islamic-titled video is not auto-approved | `a mainstream Islamic title does not become approved` |
| 4 | Rejected recording is blocked | `rejected recording is blocked` |
| 5 | Suspended recording is blocked from playback and download | `suspended recording is blocked from playback and download` |
| 6 | Approved playback is authorized | `approved naat is playable`, `re-resolving the same identity keeps the same decision` |
| 7 | Re-resolution keeps the same identity | `re-resolving the same identity keeps the same decision` (stable repeated decisions) |
| 8 | Download requires a per-recording offline grant | `approved stream without an offline grant cannot be downloaded`; `approved download requires an explicit per-recording grant` |
| 9 | Registry parsing validates and fails closed | `RegistryMapperTest` (10 cases) |
| 10 | Signed manifest verification rejects tampering | `RegistryManifestVerifierTest` (4 cases) |
| 11 | Classification is advisory only | `ContentClassifierTest` (6 cases) + gateway candidate assertions |
| 12 | Queue arithmetic is correct | `PlaybackQueueTest` (9 cases) |
| 13 | Playlist reorder persistence math | `PlaylistOrderTest` (5 cases) |
| 14 | Multi-query discovery and language routing | `DiscoveryEngineTest` (6 cases) |
| 15 | Pagination and exact-ID deduplication | `DiscoveryEngineTest` (`pagination...`, `results are deduplicated...`) |
| 16 | Category classification and confidence | `ClassificationConfidenceTest` (5 cases) |
| 17 | False-positive rejection and creator non-approval | `ClassificationConfidenceTest` |
| 18 | Suspended recording cannot be reactivated by an older update | `RegistryUpdateTest` |
| 19 | Invalid signature and stale catalog version rejection | `RegistryManifestVerifierTest`; `RegistryUpdateTest` |
| 20 | Review submission exports the exact identity | `RegistryUpdateTest.review submission export round trips exact identity` |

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

1. Fresh install: splash completes; Settings shows 30 approved recordings.
2. Home: play a Naat; artwork, title, artist, verification mark appear.
3. Rotate and background the app; audio continues; notification controls work.
4. Seek, next, previous, shuffle, repeat, play next, add to queue.
5. Speed 0.5×/1×/2× persists for the session; sleep timer stops playback.
6. Search a generic devotional phrase; approved and unverified sections are visually separate; unverified cannot play.
7. Search a mainstream Islamic title not in the registry; it appears only as a candidate or not at all.
8. Settings → content policy opens; no claim of tamper-proof DRM.
9. Downloads: every bundled entry says streaming-only; no offline save action succeeds.
10. Create a playlist, reorder with Move up/down, restart the app, confirm order.
11. Favourite/unfavourite; clear history from Settings.
12. Enable Reduce Motion; confirm transitions collapse.
13. Switch system language/layout to an RTL locale; confirm navigation and Arabic/Urdu metadata render correctly.

## CI

Tests run before `assembleDebug`/`assembleRelease`. A failing test stops the workflow before artifacts are produced. On failure, the `sada-test-report` artifact contains the HTML report.

Latest verified local run: Gradle 8.11.1 `:app:testDebugUnitTest` — **BUILD SUCCESSFUL** on 14 December 2026, including the new discovery, confidence, catalog-update and review-export tests. GitHub Actions runs [`49252371309`](https://github.com/heyitssuzain/SADA/actions/runs/49252371309) and [`49253460909`](https://github.com/heyitssuzain/SADA/actions/runs/49253460909) also passed.

The workflow also uploads `sada-build-log` on every run, including failed ones. That keeps dependency-resolution, compilation and test failures inspectable without authenticated access to raw job logs. The test step retries only when the log shows a repository/network error, so a genuine failing assertion still fails immediately. A Maven Central mirror is listed ahead of the canonical host because shared CI IPs can be rate-limited with HTTP 429.
