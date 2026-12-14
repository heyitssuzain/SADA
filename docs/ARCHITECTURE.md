# Architecture

SADA is a single-activity Compose app with a process-scoped object graph in `SadaApplication`. It has no dependency-injection framework, no account layer and no server.

## Layers

| Package | Responsibility |
| --- | --- |
| `domain.model` | `Track`, `StreamInfo`, `Playlist` and formatting helpers. `Track` carries a `provider` identity. |
| `data.remote.innertube` | Discovery, search ranking, audio policy and native stream resolution. |
| `data.remote.streaming` | Chooses the resolved stream and applies the provider policy. |
| `data.remote.lyrics` | Optional LRCLIB/local lyrics lookup. |
| `data.local` | Room database, entities, DAOs, metadata merge. |
| `data.repository` | Library operations: favourites, playlists, history, downloads, search passthrough. |
| `data.artwork` | Artwork URL resolution, inspection, downscaling and durable storage for downloads. |
| `content` | **SADA-specific** registry, validation, gateway, classifier, search wrapper and playlist ordering. |
| `playback` | Media3 manager, media session service, queue arithmetic, event/failure policy, visualizer, equalizer. |
| `downloads` | Progressive and HLS download workers, file policy, pause/resume. |
| `ui` | Theme, custom icons, reusable components, screens and navigation. |

## Startup

`SadaApplication.onCreate` constructs the graph in this order:

```
database → preferences → artwork → registry → gateway → search
         → musicRepository → playerManager → downloadManager
```

It then launches two IO jobs:

1. `registryRepository.ensureSeeded()` — parse the bundled catalog, validate, merge into Room, then flip `ready`.
2. `artworkRepository.restoreDownloadedArtwork()` — repair artwork paths after process death.

`SadaApp` shows the registry splash until `ready` is true. If the bundled asset fails to parse, the app still opens but the error is surfaced in Settings and nothing is playable.

## Discovery and search

```
query
  → InnerTubeApiClient (provider)
  → SadaSearchRepository
      → local library lookup
      → IslamicContentGateway.evaluate(results)
          → approved      (registry metadata, playable)
          → candidates    (advisory classification, never playable)
          → blockedCount  (pending/rejected/suspended)
```

`evaluate` deduplicates by identity, canonicalizes approved tracks to registry title/creator, and evaluates every non-approved result with `ContentClassifier`. A result with no devotional signal is dropped entirely rather than presented as filler.

Suggestions are plain text from the provider's suggestion endpoint and do not authorize anything.

## Playback authorization sequence

```
UI tap
  → MusicPlayerManager.playTrack(track, queue)
      → gateway.authorizePlayback(track)
          denied → emit error, do not resolve
          allowed → select queue / build media item
      → resolveAndStartPlayback
          → gateway.authorizePlayback again (defence in depth)
          → streamResolver.resolve(track)
          → Media3 player
```

`recoverWithFallback` re-checks the same identity before retrying. The resolver receives the original track identity; it is never given a replacement video id.

Queue mutations (`playNext(track)`, `addToQueue(track)`, `playQueueItem`) also pass through the manager, so a suspended recording cannot be smuggled in through the queue.

`SadaMediaService` owns the MediaSession and notification. The activity does not own the player, so rotation and backgrounding do not restart audio.

## Downloads

```
DownloadManager.downloadTrack(track)
  → gateway.authorizeDownload(track)
      denied → status/error, no work
      allowed → resolve stream → progressive or HLS writer
```

Authorization is checked at the top of `downloadTrack`, which is also the entry point used by retry and resume. A download already on disk is still not playable if its registry entry later becomes non-approved: the library marks it as suspended, and playback re-checks the gate.

`pauseDownload` invalidates the active token and persists a `PAUSED` row; `resumeDownload` restarts through the same gate. No download path bypasses the gateway.

## Registry

- Source of truth: Room table `verified_recordings`.
- Seed: `app/src/main/assets/registry/approved_recordings.json`.
- Observation: `RegistryRepository.records` and `byId` are `StateFlow`s derived from the DAO.
- Read interface: `VerifiedRegistryView.record(id)` — the gateway depends only on this, which keeps authorization unit-testable.
- Validation: `RegistryMapper` drops malformed entries, demotes undocumented approvals to `PENDING`, and rejects unknown enums.
- Merge: a bundled or signed review only replaces an existing entry when its `reviewedAt` is newer. An old feed cannot re-approve a suspended recording.
- Signed updates: `RegistryManifestVerifier.verify` performs `SHA256withRSA` over the exact JSON bytes. The public key and manifest URL are blank in this build; no updater is scheduled.

## UI and navigation

Routes:

- `home`, `explore`, `search`, `library`, `settings`
- `player`
- `category/{key}`, `playlist/{id}`, `creator/{name}`, `info/{kind}`

The root Scaffold owns the bottom bar, mini player and snackbar. Root destinations use `saveState`/`restoreState`. Transitions are zero-duration when `LocalReducedMotion` is true.

Screens observe `StateFlow`s with `collectAsStateWithLifecycle` and call the manager/repository directly. There is no ViewModel layer in this build; the process-scoped graph is the source of truth. That keeps the code small and makes the gate visible at every call site.

## Threading

- Room and registry parsing run on `Dispatchers.IO`.
- Player callbacks are marshalled to the main thread by Media3.
- Registry `StateFlow`s are eagerly shared in an IO scope, so the gateway can answer synchronously at the point of a play tap.
- Downloads own a supervisor scope and per-track jobs.

## Failure modes

| Failure | Behaviour |
| --- | --- |
| Bundled registry unreadable | Splash completes, error shown in Settings, all playback denied. |
| Stream resolution fails | Error with Retry; no substitution. |
| Stream URL expires | Re-resolve the same identity; re-check the gate first. |
| Registry entry suspended mid-session | Next authorization check denies; queue insertion and downloads blocked. |
| Download lacks permission | Explicit denial; no partial file work. |
| Offline artwork missing | Falls back to remote artwork or the generated category cover. |

## Deliberate non-goals

- No backend, login, sync, ads, tracking or paid API.
- No generic keyword-based approval.
- No arbitrary URL player.
- No claim that client-side checks are tamper-proof.
