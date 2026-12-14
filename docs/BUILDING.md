# Building

## Toolchain

| Tool | Version |
| --- | --- |
| JDK | 17 |
| Gradle | 8.11.1 |
| Android Gradle Plugin | 8.7.3 |
| Kotlin | 2.0.21 |
| KSP | 2.0.21-1.0.28 |
| compileSdk / targetSdk | 35 |
| minSdk | 26 (Android 8.0) |
| Compose BOM | 2024.12.01 |
| Media3 | 1.5.1 |
| Room | 2.6.1 |

No Gradle wrapper is vendored. Use Gradle 8.11.1 directly or let CI install it.

## Local build

```bash
git clone https://github.com/heyitssuzain/SADA.git
cd SADA
echo "sdk.dir=/absolute/path/to/Android/Sdk" > local.properties

gradle testDebugUnitTest
gradle assembleDebug
gradle assembleRelease
```

Outputs:

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

The tests are plain JVM tests and do not need an emulator.

## CI

`.github/workflows/android-apk.yml` runs on push to `main`, pull requests, version tags and
manual dispatch:

1. Checkout, JDK 17.
2. Use the runner's preinstalled Android SDK and write `local.properties`.
3. Set up Gradle 8.11.1.
4. `testDebugUnitTest`.
5. `assembleDebug` and `assembleRelease`.
6. Verify the release APK signature with `apksigner`.
7. Upload both APKs (and the test report on failure).

Pushing a `v*` tag also triggers the `Publish GitHub Release` job, which publishes the
verified release APK and its SHA-256 checksum. Download artifacts from any workflow run;
GitHub requires a signed-in account to download plain artifacts from a public repository,
but release assets are public.

## Signing

The repository includes a **demo** release keystore:

- file: `keystore/sada-release.jks`
- alias: `sada`
- credentials: `keystore.properties` (committed; this is a public demo key)

The key is a 4096-bit RSA key with a 10,000-day validity. It is public on purpose so CI and
forks can produce installable APKs. It is **not** suitable for store distribution.

`app/build.gradle.kts` accepts `KEYSTORE_FILE`, `STORE_PASSWORD`, `KEY_ALIAS` and
`KEY_PASSWORD` from the environment before falling back to `keystore.properties`.

For a real release:

1. Generate a private keystore outside the repository.
2. Provide `KEYSTORE_FILE`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` as CI secrets.
3. Mount the keystore as a base64 secret and decode it in the workflow.
4. Never commit a production key or its password.

## Releases

Pushing a tag that starts with `v` (for example `v1.0.0`) runs the full build and then a
`Publish GitHub Release` job. That job verifies the release APK with `apksigner`, renames it
to `SADA-<tag>-release.apk`, writes a SHA-256 file, and publishes both as GitHub Release
assets using the workflow's `GITHUB_TOKEN`. No personal token is required.

```bash
git tag -a v1.0.0 -m "SADA v1.0.0"
git push origin v1.0.0
```

## Registry updates

The shipped app uses the bundled asset:

```
app/src/main/assets/registry/approved_recordings.json
```

`ensureSeeded()` always reads it and merges entries. An incoming review only replaces an existing row when `reviewedAt` is newer, so a suspension is not undone by an older bundled file or manifest.

A signed update path is implemented:

- `RegistryRepository.applySignedManifest(rawJson, signatureBase64, publicKeyBase64)`
- `RegistryUpdater` fetches `REGISTRY_MANIFEST_URL` and the detached `.sig` file.
- `BuildConfig.REGISTRY_PUBLIC_KEY` and `REGISTRY_MANIFEST_URL` are blank by default.
- A blank URL/key means no catalog network traffic. When configured, the app checks once
  at startup and from **Settings → Check signed catalog updates**.

To enable it:

1. Generate an RSA key pair.
2. Put the Base64 DER public key in `REGISTRY_PUBLIC_KEY` (build config field).
3. Sign the exact UTF-8 bytes of the manifest with `SHA256withRSA`, Base64-encode the signature.
4. Host the manifest and a sibling `<manifest-url>.sig` file.
5. Increment `catalogVersion` for a new catalog and use newer review dates for changed entries.
6. Reject stale versions, unsupported schemas, malformed entries and invalid signatures.

See [`CATALOG_UPDATES.md`](CATALOG_UPDATES.md) for the manifest shape, signing commands,
revocation rules and the review-export workflow.

Example with OpenSSL:

```bash
openssl genrsa -out registry-private.pem 3072
openssl rsa -in registry-private.pem -pubout -outform DER -out registry-public.der
base64 -w0 registry-public.der > registry-public.b64

openssl dgst -sha256 -sign registry-private.pem -out manifest.sig registry.json
base64 -w0 manifest.sig > manifest.sig.b64
```

Keep the private key offline. A compromised signing key can authorize content.

## Versioning

- `versionCode` / `versionName` live in `app/build.gradle.kts`.
- Bump `versionCode` for every installable update.
- The registry `catalogVersion` is metadata for review provenance, not an app version.

## Troubleshooting

| Symptom | Check |
| --- | --- |
| `SDK location not found` | `local.properties` points at a real SDK with platform 35. |
| KSP/Room error | Room version and KSP plugin must stay compatible with Kotlin 2.0.21. |
| Compose compiler error | `org.jetbrains.kotlin.plugin.compose` must match the Kotlin version. |
| APK installs as a different app | Reuse the same signing key and application id. |
| Registry empty | Check Settings for a seed error; inspect `approved_recordings.json`. |
