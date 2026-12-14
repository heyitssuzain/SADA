# Privacy

SADA is local-first. The app has no account, cloud library, advertising SDK, analytics service or remote configuration.

## What is stored on the device

| Data | Where | Why |
| --- | --- | --- |
| Favourites | Room | Library |
| Playlists and order | Room | Library |
| Listening history | Room | "Recently played" |
| Recent searches | DataStore | Search suggestions |
| Playback preferences | DataStore | Autoplay, reduced motion, download quality |
| Download rows | Room | Progress, pause/resume, offline state |
| Downloaded audio and artwork | App-private files | Only if a review grants an offline copy |
| Verified registry | Room | Authorization |
| Lyrics offset / optional Last.fm fields | DataStore | Present in the inherited foundation; the Last.fm client is dormant |

Android backup is disabled (`allowBackup="false"`), so this data is not copied by the platform's cloud backup by default. Uninstalling the app removes it.

## Network requests

SADA contacts the network only for:

1. **Discovery and playback** — the underlying provider integration resolves search results, streams and metadata. The provider receives standard request data such as IP address, user agent and the requested video id.
2. **Artwork** — thumbnails are fetched from the provider's image URLs and cached temporarily (Coil disk cache, 32 MB, LRU).
3. **Optional lyrics** — a lookup is made only when lyrics are requested for a track.
4. **Optional registry update** — not used in this build (no URL/key configured).

There is no background telemetry, crash reporting, advertising identifier access or device fingerprinting added by SADA.

## Permissions

| Permission | Use |
| --- | --- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Discovery, streaming, artwork |
| `WAKE_LOCK` | Playback while the screen is off |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Media session service |
| `POST_NOTIFICATIONS` | Playback controls notification on Android 13+ |

SADA does **not** request contacts, location, broad storage access, camera or microphone. The inherited visualizer can use audio capture on some configurations, but this build does not declare `RECORD_AUDIO`; it uses a deterministic fallback waveform instead.

## Accounts and advertising

- No email, phone number or social login.
- No user profile is created remotely, so there is no remote profile to delete.
- No ads, sponsored placements or affiliate links.
- No Firebase, Supabase, crash SDK or attribution SDK.

## Your controls

- Settings → Clear search history.
- Settings → Clear listening history (favourites, playlists and downloads unaffected).
- Library → remove favourites, playlists and downloads.
- Uninstall the app to remove all local data.

## Children

SADA is a general-audience audio app and does not knowingly collect personal information from anyone, including children. There is no account or user-generated public profile.

## Honest limitation

The provider can observe requests made to it, as any streaming client can. SADA cannot control the provider's logging, retention or regional policies. See [`CATALOG.md`](CATALOG.md) for the provider and licensing caveat.
