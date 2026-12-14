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

`.github/workflows/android-apk.yml` runs on push, pull request and manual dispatch:

1. Checkout, JDK 17.
2. Use the runner's preinstalled Android SDK and write `local.properties`.
3. Set up Gradle 8.11.1.
4. `testDebugUnitTest`.
5. `assembleDebug` and `assembleRelease`.
6. Upload both APKs (and the test report on failure).

Download artifacts from the workflow run. GitHub requires a signed-in account to download artifacts from a public repository.

## Signing

The repository includes a **demo** keystore:

- file: `keystore/sada-upload.jks`
- alias: `sada`
- store/key password: `sada-audio`

That key is public on purpose so CI and forks can produce installable APKs. It is **not** suitable for store distribution.

For a real release:

1. Generate a private keystore outside the repository.
2. Provide `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` as CI secrets.
3. Replace the `storeFile` path, or mount the keystore as a base64 secret and decode it in the workflow.
4. Never commit a production key or its password.

## Registry updates

The shipped app uses the bundled asset:

```
app/src/main/assets/registry/approved_recordings.json
```

`ensureSeeded()` always reads it and merges entries. An incoming review only replaces an existing row when `reviewedAt` is newer, so a suspension is not undone by an older bundled file or manifest.

A signed update path exists but is not wired:

- `RegistryRepository.applySignedManifest(rawJson, signatureBase64, publicKeyBase64)`
- `BuildConfig.REGISTRY_PUBLIC_KEY` is blank.
- `BuildConfig.REGISTRY_MANIFEST_URL` is blank.
- No WorkManager job or network fetch invokes it.

To enable it:

1. Generate an RSA key pair.
2. Put the Base64 DER public key in `REGISTRY_PUBLIC_KEY` (build config field).
3. Sign the exact UTF-8 bytes of the manifest with `SHA256withRSA`, Base64-encode the signature.
4. Host both the manifest and signature; verify over the **raw bytes**, not a re-serialized JSON object.
5. Increment review dates for changed entries. Equal/older dates are ignored by design.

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
