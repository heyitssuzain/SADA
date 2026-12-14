# Content filter policy

SADA uses a **metadata-based three-way filter** for dynamically discovered YouTube audio, with
an optional signed registry override. It no longer requires a human review of every recording.

## Decisions

| Decision | Playback | Queue | Download | Where it appears |
| --- | --- | --- | --- | --- |
| `ALLOW` | Yes | Yes | No, unless a registry offline grant exists | Home hero/rails, Search playable results, categories |
| `REVIEW` | No | No | No | Search "Needs review" section and local review queue only |
| `BLOCK` | No | No | No | Not shown as playable; counted as withheld |

## Evidence

The classifier inspects:

- title, description;
- tags when the provider exposes them;
- provider category metadata;
- creator/channel identity;
- the discovery category hint;
- the exact provider video id (identity, never permission).

Text is normalized with Unicode NFKC, case folding, Arabic diacritic removal, Arabic letter
variants, whitespace collapse, and word-boundary matching for Latin terms. Terms cover English,
Arabic, Urdu, Hindi and Roman Urdu variants for Naat, Nasheed, Manqabat, Hamd, Quran/Tilawat,
Durood/Salam, Bayan/Taqreer, lectures, Tafseer, Dua, Dhikr/Zikr and podcasts.

## Decision rules

`ALLOW` requires a **strong title-level** Islamic category phrase and no conflict:

- Naat / Nasheed / Manqabat / Hamd / Quran / Tilawat / Durood / Bayan / Taqreer / Dua / Zikr.
- An unfamiliar Arabic nasheed is allowed if its title contains the Arabic category phrase.
- Generic audio words such as music, song, audio, mp3 or video do not cause rejection.

`REVIEW` covers:

- weak title signals (for example only a name such as "Mustafa");
- description-only, tag-only or channel-only Islamic evidence;
- a strong title with an edit marker such as remix or slowed;
- conflicting metadata.

`BLOCK` covers clearly unrelated material: Bollywood/film/pop/romantic songs, anime OSTs,
mainstream releases, DJ remixes, sports, comedy, gaming and similar. A description mention of
Quran or Naat cannot rescue a blocked title.

A channel is never sufficient on its own. An Islamic channel publishing a neutral title is
`REVIEW`, not `ALLOW`.

## Registry overrides

The Room registry and signed manifests remain as an override layer:

- `APPROVED` entries are playable and may carry an offline grant;
- `SUSPENDED` and `REJECTED` override a metadata `ALLOW`;
- `PENDING` is not playable;
- signed updates still require RSA/SHA-256 over exact bytes and reject stale catalog versions.

Downloads remain registry-only. Dynamic `ALLOW` discoveries are streaming-only.

## Where enforcement happens

`IslamicContentGateway.authorizePlayback` and `evaluate` are called from:

- `MusicPlayerManager.playTrack`;
- `MusicPlayerManager.resolveAndStartPlayback`;
- `MusicPlayerManager.recoverWithFallback`;
- `MusicPlayerManager.playNext(track)` and `addToQueue(track)`;
- search, category discovery and the Home feed;
- `DownloadManager.downloadTrack`.

Re-resolution uses the same exact provider video id. If it cannot be resolved, playback fails
with an error; SADA never substitutes a different recording.

## Persistence

Discovery metadata is stored in Room with the track row. This lets a metadata-ALLOWed track be
re-authorised after process death without treating missing metadata as approval. The Home feed
cache stores metadata and artwork URLs only, never audio.

## Threat model

This is a best-effort client-side filter. It is **not** a fatwa, a scholarly endorsement, a
rights clearance or tamper-proof DRM. A modified APK can bypass it. It does reduce accidental
plays of unrelated mainstream music, and explicit registry suspension still wins.

## Review submissions

A `REVIEW` result can be queued locally from Search and exported as JSON from Settings. It does
not change registry status or become playable. A maintainer can use the exact provider id and
metadata in the catalog-update workflow in `docs/CATALOG_UPDATES.md`.