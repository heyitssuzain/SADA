# Reuse map

SADA is not a from-scratch player. It takes Suziee's proven playback foundation and adds a verified-content layer and a new interface. All engine sources were moved under `com.sada.audio` with the package renamed; behavior was preserved unless a row below says otherwise.

## Reused without SADA-specific behavior changes

| Area | Files |
| --- | --- |
| InnerTube discovery | `data/remote/innertube/InnerTubeApiClient.kt` |
| Search ranking | `data/remote/innertube/SearchRanking.kt` |
| Provider audio policy | `data/remote/innertube/YouTubeAudioPolicy.kt` |
| Native stream resolver | `data/remote/innertube/YouTubeAudioResolver.kt` |
| Resolver selection | `data/remote/streaming/OnlineStreamResolver.kt` |
| Queue rules | `playback/PlaybackQueue.kt` |
| Playback coordination | `playback/PlaybackCoordinator.kt`, `PlaybackEventPolicy.kt`, `PlaybackFailurePolicy.kt`, `PlaybackSyncModels.kt` |
| Media session service | `playback/SadaMediaService.kt` |
| Audio effects | `playback/EqualizerManager.kt`, `playback/VisualizerManager.kt` |
| HLS downloader | `downloads/HlsDownloader.kt` |
| Download file rules | `downloads/DownloadFilePolicy.kt` |
| Artwork pipeline | `data/artwork/ArtworkDownscaler.kt`, `ArtworkInspector.kt`, `ArtworkPolicy.kt`, `ArtworkRepository.kt`, `ArtworkUrlResolver.kt` |
| Local metadata merge | `data/local/TrackMetadataMerge.kt` |
| Lyrics | `data/remote/lyrics/LocalLyricsResolver.kt`, `LrclibApiClient.kt` |
| Last.fm | `data/remote/lastfm/LastFmClient.kt` (dormant; not constructed in `SadaApplication`) |

## Reused with SADA changes

| File | Change |
| --- | --- |
| `playback/MusicPlayerManager.kt` | Gateway authorization in `playTrack`, `resolveAndStartPlayback`, `recoverWithFallback`, `playNext(track)`, `addToQueue`; `playbackSpeed` state; `setSpeed`, `clearError`, `playQueueItem`. |
| `downloads/DownloadManager.kt` | Gateway authorization at the top of `downloadTrack` (covers retry/resume); `pauseDownload`, `resumeDownload`; injected gateway and prefs. |
| `data/repository/MusicRepository.kt` | Playlist rename/reorder, delete cascade, track-count mapping, provider-aware rows. |
| `data/local/dao/Daos.kt` | Playlist-with-count query, delete playlist tracks, rename. |
| `data/local/entities/Entities.kt` | Track entity carries artwork fields; domain mapping. |
| `data/local/SadaDatabase.kt` | Renamed; adds `verified_recordings`; version/entities updated. |
| `data/preferences/SadaPreferences.kt` | SADA keys (reduced motion, autoplay, quality, recent searches) retained/added; account/couple secrets removed. |
| `domain/model/Track.kt` | Added `provider` identity used by the gateway. |
| `SadaMediaService.kt` | Package/app references and SADA notification channel. |

## New in SADA

| File | Purpose |
| --- | --- |
| `content/VerificationModels.kt` | Categories, statuses, provider identity, offline permission, `VerifiedRecording`. |
| `content/RegistryModels.kt` | JSON DTOs, fail-closed mapper, date parsing. |
| `content/RegistryDao.kt` | `verified_recordings` entity/DAO. |
| `content/RegistryRepository.kt` | Seed, merge, observation, signed-manifest verification. |
| `content/IslamicContentGateway.kt` | Authorization, canonicalization, search partition. |
| `content/ContentClassifier.kt` | Advisory candidate classification. |
| `content/SadaSearchRepository.kt` | Search wrapper around discovery + gateway. |
| `content/PlaylistOrder.kt` | Pure reorder/remove rules. |
| `ui/theme/*` | Palette, type, shape and reduced-motion primitives. |
| `ui/components/*` | Custom icons, artwork, common surfaces, track row, mini player. |
| `ui/screens/*` | Home, Explore, Search, Library, Settings, Now Playing, Category, Playlist, Creator, Info. |
| `ui/SadaApp.kt` | Navigation, scaffold, bottom bar, mini player, splash, snackbar. |
| `MainActivity.kt` | Edge-to-edge Compose host. |
| `app/src/main/assets/registry/approved_recordings.json` | Reviewed catalog. |
| `app/src/test/**` | Acceptance tests. |

## Deliberately removed from the upstream surface

- Couple/secret pairing, account UI, home-rail customization and other non-SADA product surfaces.
- Any dependency on Firebase, Supabase, ads, analytics or paid APIs.
- UI language switching (metadata remains multilingual; layout direction follows the system).

## Rule for future changes

A new playback or download entry point must call `IslamicContentGateway` before resolving a stream or writing a file. If a change adds a path from a `Track` to ExoPlayer or to disk without a gate check, it breaks the product's central invariant.
