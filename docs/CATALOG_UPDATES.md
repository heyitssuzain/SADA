# Catalog updates and review submissions

SADA keeps the verified registry in Room. The bundled asset seeds it, and an optional
**signed static manifest** can add, correct, suspend or reject individual recordings without
an APK update. There is no backend, no account, and no unsigned update path.

## Trust model

- Approval is per exact recording identity: `provider + recordingId`.
- A signature covers the exact UTF-8 bytes of the JSON manifest.
- A manifest whose `catalogVersion` is older than the highest installed catalog version is
  rejected.
- Individual entries are merged only when their `reviewedAt` is newer than the installed
  review. An older manifest can never reactivate a suspended recording.
- A malformed entry is dropped. A malformed manifest, unsupported `schemaVersion`, missing
  signature or bad signature is rejected as a whole.
- Classification and search keywords never write to this registry.

## Hosting convention

Host two files on ordinary static hosting (a GitHub Release asset, object storage, or any
HTTPS static host):

```text
https://example.org/sada/approved_recordings.json
https://example.org/sada/approved_recordings.json.sig
```

The `.sig` file contains the standard Base64 encoding of the RSA `SHA256withRSA` signature
over the manifest bytes. Set the app's build config fields:

```kotlin
buildConfigField("String", "REGISTRY_MANIFEST_URL", "\"https://example.org/sada/approved_recordings.json\"")
buildConfigField("String", "REGISTRY_PUBLIC_KEY", "\"<Base64 DER public key>\"")
```

When both fields are present:

- the app checks once at startup, off the main thread;
- **Settings → Check signed catalog updates** performs the same check on demand;
- a blank URL or key disables all catalog network traffic.

The manifest is capped at 4 MiB and the signature at 16 KiB.

## Manifest shape

```json
{
  "schemaVersion": 1,
  "catalogVersion": 4,
  "policyVersion": 1,
  "issuedAt": "2026-12-14",
  "entries": [
    {
      "recordingId": "KN4kvIhbLmQ",
      "provider": "YOUTUBE",
      "title": "Surat Al-Fatiha",
      "titleArabic": "سورة الفاتحة",
      "creator": "Mishary Rashid Alafasy",
      "category": "QURAN",
      "language": "ar",
      "durationSeconds": 0,
      "channel": "Alafasy",
      "status": "APPROVED",
      "offlinePermission": "NOT_PERMITTED",
      "reviewNote": "Exact recording identity and publishing channel checked.",
      "reviewedAt": "2026-12-14",
      "policyVersion": 1
    },
    {
      "recordingId": "SUSPENDED01",
      "provider": "YOUTUBE",
      "title": "Example",
      "creator": "Example",
      "category": "LECTURE",
      "language": "en",
      "status": "SUSPENDED",
      "offlinePermission": "NOT_PERMITTED",
      "reviewNote": "Suspended after a rights-holder request.",
      "reviewedAt": "2026-12-15",
      "policyVersion": 1
    }
  ]
}
```

`status` is one of `PENDING`, `APPROVED`, `REJECTED` or `SUSPENDED`. An `APPROVED` entry
without a review note and a parseable review date is demoted to `PENDING` by the mapper.
`offlinePermission` must be explicitly `GRANTED`; it is never inferred.

## Signing

```bash
openssl genrsa -out registry-private.pem 3072
openssl rsa -in registry-private.pem -pubout -outform DER -out registry-public.der
base64 -w0 registry-public.der > registry-public.b64

# Sign the exact bytes you will host.
openssl dgst -sha256 -sign registry-private.pem -out approved_recordings.json.sig approved_recordings.json
base64 -w0 approved_recordings.json.sig > approved_recordings.json.sig.b64
```

Host `approved_recordings.json` and rename `approved_recordings.json.sig.b64` to
`approved_recordings.json.sig`. Keep the private key offline.

To suspend a recording that is already installed, publish the same `recordingId` with
`status: "SUSPENDED"` and a `reviewedAt` later than the installed review. A stale manifest
that still says `APPROVED` with an older date will be ignored entry-by-entry.

## Review submission workflow

The candidate sheet in Search has **Queue for review**. It stores an exact-ID request in
local DataStore, including title, creator, channel, description, category, confidence and
classification signals. It does **not** approve or upload anything.

The user can export the queue as JSON from **Settings → Export review queue** and share it
with a maintainer. A maintainer then:

1. verifies the exact provider id and publishing channel manually;
2. checks category, language, rights/permission status and suitability;
3. adds a reviewed entry with an explicit note and `reviewedAt` date;
4. increments `catalogVersion`, signs the manifest and uploads both files;
5. confirms the app either accepts the newer manifest or reports a signature/version error.

No automated classifier, channel-level rule or title keyword can skip this human review.