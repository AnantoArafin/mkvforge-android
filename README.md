# MKV Forge

> **Independent app.** MKV Forge is not the official MKVToolNix app. It is not connected to the MKVToolNix project and is not endorsed by it.
>
> **Made with AI (vibe coded).** The app is built with AI tools. The project owner provides the ideas, direction and bug reports.

MKV Forge is an Android app that puts the MKVToolNix command line tools (`mkvmerge`, `mkvinfo`, `mkvextract`, `mkvpropedit`) on phones and tablets. It uses a Jetpack Compose UI with a Material 3 Expressive style: bold tonal colors, large rounded shapes, a heavy type scale, and animated screen transitions.

The name MKVToolNix appears in this project only to name the upstream tools that the app runs.

## Screens

- **Home** — engine check, quick actions, and recent files.
- **Mux** — add source files, choose tracks, edit per-track name, language, default and forced flags, add attachments, chapters, tags, input files, pick the container format (MKV, WebM, MKA, MKS, MK3D), split, and extra arguments. Shows a readable command preview.
- **Inspect** — container, track, attachment and chapter details from `mkvmerge -J`, plus the `mkvinfo` tree.
- **Extract** — pick tracks, timestamps, attachments, chapters and tags to extract to a folder.
- **Edit** — edit header title, per-track properties, and chapters with a chapter timeline; runs `mkvpropedit` on a working copy.

## How it works

- The native tools come from the Termux `mkvtoolnix` 104.0 aarch64 package. They are bundled in `app/src/main/jniLibs/arm64-v8a/` as `lib*.so` files with RUNPATH set to `${ORIGIN}`. Versioned library names such as `libQt6Core.so.6` were rewritten to plain `.so` names so Android extracts and loads them.
- Android Storage Access Framework content is copied to app-private staging storage because the native tools need real file paths. Outputs go to a temp folder and are copied to the user-selected destination tree.
- One job runs at a time in a foreground `JobService`; the UI observes the job state.
- The app is arm64-v8a only and needs Android 9 (API 28) or newer.

## Build

You need JDK 17 and the Android SDK platform 36 and build-tools 36.0.0.

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Run the JVM unit tests with:

```bash
./gradlew :app:testDebugUnitTest
```

### Release build

Gradle never signs a release build. Run:

```bash
./gradlew :app:assembleRelease
```

The task writes an **unsigned** APK to
`app/build/outputs/apk/release/app-release-unsigned.apk`. It reads no keystore
and no environment variable, so a local or CI Gradle build never needs a
secret. Gradle never falls back to the debug key.

The release pipeline signs the APK in a second job that has no repository code.
See [`RELEASE_CHECKLIST.md`](RELEASE_CHECKLIST.md).

## Build setup

- Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 2.2.21
- Compose BOM 2025.12.01 (Compose UI 1.10.x, Material 3 1.4.0)
- The dedicated `MaterialExpressiveTheme` wrapper and public motion scheme are only available in Material 3 1.5.0, which needs AGP 9.1 and compileSdk 37. Material 3 1.4.0 exposes the color, shape and type tokens used for the expressive style.

## Known limits

- Only arm64-v8a devices are supported.
- Version 1.0.10 changed the app ID to `org.mkvforge.mobile`. It installs as a new app and does not update version 1.0.9.
- Version 1.0.11 is the first release signed with the project release key. Older APKs used the Android debug key, so uninstall the old app before you install 1.0.11.

## License and source

MKV Forge is free software under the **GNU General Public License, version 2 or later** (`SPDX-License-Identifier: GPL-2.0-or-later`). The full text is in [`LICENSE`](LICENSE). Copyright (C) 2026 AnantoArafin.

The app bundles the MKVToolNix command line tools and their libraries. Each file keeps its own license. [`NOTICE.md`](NOTICE.md) lists every one of them with its exact version, license, upstream source and the Termux build recipe. [`LICENSES/`](LICENSES) holds the full text of each license, and the app shows them under **Settings → About → Licenses**.

The APK is a collection of separately licensed parts. The app code is GPL-2.0-or-later and, because it is linked with Apache-2.0 libraries, is distributed under GPL-3.0-or-later terms. The bundled MKVToolNix tools are separate programs, distributed here under GPL-2.0, and the bundled libraries keep their own licenses (GPL, LGPL, BSD, MIT, Apache-2.0 and others). Nothing here relicenses any component.

### Source code offer

Every release publishes `MKVForge-source-vX.Y.Z.tar.gz` next to the APK. It holds the app source at the release tag, the upstream MKVToolNix 104.0 source, the upstream source of the other GPL and LGPL libraries, the pinned Termux build recipes and a `MANIFEST.txt` with the SHA-256 of every file. As a written offer, valid for at least three years from each release date, you can also ask for this source bundle in the repository's GitHub Issues.

### Replacing LGPL libraries

The LGPL libraries ship as separate `.so` files in `app/src/main/jniLibs/arm64-v8a/`. You can replace any of them with your own build, keep the plain file name and the `${ORIGIN}` RUNPATH, rebuild the APK, sign it with your own key and install it. The app does not restrict this. See [`NOTICE.md`](NOTICE.md) for the steps.

## Privacy

MKV Forge has no analytics, no ads and no tracking, and it collects no personal data. It uses the internet for two things only:

1. In Developer mode, the core update check reads the public MKVToolNix tag list from the Codeberg API.
2. The About section loads the project owner's GitHub profile picture.

Both requests send nothing about you or your files. Mux, inspect, extract and edit work fully offline.

## Verify releases

Releases are built by GitHub Actions and signed in a separate job, from a `v*` tag. The build job has no secrets. The signing job does not check out the repository and runs no repository code. Each release page has the APK, `MKVForge-source-vX.Y.Z.tar.gz` and `SHA256SUMS`.

```bash
sha256sum -c SHA256SUMS
apksigner verify --print-certs MKVForge-arm64-v8a-vX.Y.Z.apk
```

The signing certificate SHA-256 fingerprint must be:

```
DB:F4:3B:8C:38:10:B7:51:4E:42:AC:B5:4F:23:38:15:15:07:AA:CD:5B:E7:A3:16:C8:68:DB:A2:A2:0F:94:C6
```

A different fingerprint means the APK did not come from this pipeline. Do not install it. The same value is in the release notes and in the job summary of the Actions run.

If you redistribute the app or its APK, you must also give the recipients the source code and the license notices, as the GPL requires.
