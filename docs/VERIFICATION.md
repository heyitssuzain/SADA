# Verification policy

SADA separates **discovery** from **approval**. Discovery can suggest a recording; only the registry can approve it.

## Statuses

| Status | Playback | Download | Shown in search |
| --- | --- | --- | --- |
| `PENDING` | No | No | Blocked (under review) |
| `APPROVED` | Yes | Only with `offlinePermission: GRANTED` | Yes |
| `REJECTED` | No | No | Blocked |
| `SUSPENDED` | No | No | Blocked |

A status change is evaluated on the next authorization check. There is no in-memory "approved forever" flag that survives a change.

## What counts as identity

A recording is identified by **provider + recording id**. In the bundled catalog the provider is `YOUTUBE` and the id is the exact video id, for example `KN4kvIhbLmQ`.

These are *not* identity:

- a title or a phrase in a title;
- a channel name or uploader;
- a thumbnail;
- a duration that happens to match;
- an AI/keyword classification;
- a playlist or category membership.

A search result that shares a title with an approved recording is a different identity. It cannot inherit approval.

## Review record

An approved entry must carry:

- `recordingId`, `provider`, `title`, `creator`, `category`, `language`;
- `status: APPROVED`;
- `reviewNote` of at least 8 characters describing the review;
- `reviewedAt` as a parseable date or ISO instant;
- `offlinePermission` (`GRANTED` or `NOT_PERMITTED`);
- `policyVersion` and a catalog version.

Validation **fails closed**:

- an `APPROVED` entry with a missing/short note or missing date is demoted to `PENDING`;
- an unknown category, provider, status or offline value is rejected;
- a malformed recording id is rejected;
- duplicate ids inside one manifest are rejected;
- a blank title or creator is rejected;
- incoming entries only replace older reviews.

The parser returns a rejected count so a bad catalog is visible rather than silently half-imported.

## Advisory classification

`ContentClassifier` looks for devotional language and known creators to decide whether an *unregistered* search result is worth showing a human as a candidate. Entertainment markers (remix, slowed, reverb, bass boosted, and similar) lower confidence.

It cannot approve, queue, play or download anything. Candidates are rendered separately and carry a lock/notice; tapping them explains that review is required.

When no approved recording exists, SADA shows an empty state. It does not fabricate an approved result and does not promote a candidate to fill the screen.

## Where the gate is enforced

`IslamicContentGateway.authorizePlayback` and `authorizeDownload` are called from:

- `MusicPlayerManager.playTrack` (direct play and playlist play);
- `MusicPlayerManager.resolveAndStartPlayback` (stream resolution);
- `MusicPlayerManager.recoverWithFallback` (retry/fallback re-resolution);
- `MusicPlayerManager.playNext(track)` and `addToQueue(track)`;
- `DownloadManager.downloadTrack`, which also covers retry and resume paths.

Re-resolution keeps the **same recording identity**. If the provider cannot resolve that identity, playback fails with an error; SADA does not swap in a different video.

## Canonical metadata

For approved results, display metadata comes from the registry, not from the search result. This prevents a reupload title from masquerading as the reviewed recording. Search results are only used to discover the id.

## Signed updates

The registry can be updated by a manifest that is verified with RSA/SHA-256 (`SHA256withRSA`) over the exact bytes before parsing. Unsigned, malformed or tampered manifests are rejected.

This build deliberately ships:

- `BuildConfig.REGISTRY_PUBLIC_KEY = ""` (no trust anchor);
- `BuildConfig.REGISTRY_MANIFEST_URL = ""` (no updater).

So the bundled asset is authoritative and the app never phones home for content policy. A future release can wire a signed update channel without changing the gate.

## Threat model — and what this is not

**It protects against:**

- accidentally playing a keyword-matched or mislabeled result;
- a reupload inheriting approval from a title;
- a suspended/rejected recording continuing to play from a stale queue;
- downloading content that was never granted offline permission;
- silently substituting a different stream when resolution fails.

**It does not protect against:**

- a modified APK that removes the checks;
- a rooted device or runtime hooking;
- someone with the signing key publishing a malicious registry update;
- provider-side changes or rights disputes;
- a reviewer making a bad editorial judgment.

The checks are client-side. They are a product and editorial control, **not tamper-proof DRM**.

## Reviewing a submission

1. Open the exact provider URL and confirm the id.
2. Confirm the title, reciter/creator, channel and category.
3. Decide whether this recording belongs in the collection.
4. Decide offline permission separately. If the provider's terms do not clearly allow a copy, keep `NOT_PERMITTED`.
5. Write a specific review note and date.
6. Import through the validated path; do not hand-edit Room rows.
