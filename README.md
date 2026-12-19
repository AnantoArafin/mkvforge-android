# MKV Forge

Create, inspect, extract and edit Matroska files on Android.

> **Unofficial.** MKV Forge is an independent app. It is not connected to the MKVToolNix project and is not endorsed by it. It is built with AI tools: the project owner provides the ideas, direction and bug reports.

## Features

- **Home**: engine check, quick actions and recent files.
- **Mux**: add source files, choose tracks and edit per-track name, language, default and forced flags. Add attachments, chapters and tags, pick the container (MKV, WebM, MKA, MKS, MK3D), split output, and pass extra arguments. A readable command preview is shown before you run.
- **Inspect**: container, track, attachment and chapter details, plus the full `mkvinfo` tree.
- **Extract**: pull tracks, timestamps, attachments, chapters and tags into a folder.
- **Edit**: change the header title, per-track properties and chapters on a working copy, with a chapter timeline.

Everything runs on the device. No network is needed for any of these tasks.

## Install

1. Download the APK from the [latest release](https://github.com/AnantoArafin/mkvforge-android/releases/latest).
2. [Verify it](#verify-a-release).
3. Install it. It needs an arm64-v8a device on Android 9 (API 28) or newer.

## Verify a release

Releases are built by GitHub Actions from a `v*` tag and signed in a separate job. The build job has no secrets. The signing job does not check out the repository and runs no repository code. Each release has the APK, `MKVForge-source-vX.Y.Z.tar.gz` and `SHA256SUMS`.

```bash
sha256sum -c SHA256SUMS
apksigner verify --print-certs MKVForge-arm64-v8a-vX.Y.Z.apk
```

The signing certificate SHA-256 fingerprint must be:

```
DB:F4:3B:8C:38:10:B7:51:4E:42:AC:B5:4F:23:38:15:15:07:AA:CD:5B:E7:A3:16:C8:68:DB:A2:A2:0F:94:C6
```

A different fingerprint means the APK did not come from this pipeline. Do not install it.

## Known limits

- Only arm64-v8a devices are supported.
- Version 1.0.10 changed the app ID to `org.mkvforge.mobile`. It installs as a new app and does not update version 1.0.9.
- Version 1.0.11 is the first release signed with the project release key. Older APKs used the Android debug key, so uninstall the old app before you install 1.0.11.

## How it works

- The native tools come from the Termux `mkvtoolnix` 104.0 aarch64 package. They are bundled in `app/src/main/jniLibs/arm64-v8a/` as `lib*.so` files with RUNPATH set to `${ORIGIN}`. Versioned library names such as `libQt6Core.so.6` were rewritten to plain `.so` names so Android extracts and loads them.
- Android Storage Access Framework content is copied to app-private staging storage because the native tools need real file paths. Outputs go to a temp folder and are copied to the folder you choose.
- One job runs at a time in a foreground `JobService`. The UI observes the job state.
- The UI uses Jetpack Compose with Material 3.

## Build

You need JDK 17 and the Android SDK platform 36 with build-tools 36.0.0.

```bash
./gradlew :app:assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest      # JVM unit tests
./gradlew :app:assembleRelease        # unsigned release APK
```

Gradle never signs a release build. It reads no keystore and no environment variable, and it never falls back to the debug key. The release pipeline signs the APK in a separate job. See [`RELEASE_CHECKLIST.md`](RELEASE_CHECKLIST.md).

Toolchain: Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 2.2.21, Compose BOM 2025.12.01 (Material 3 1.4.0). The `MaterialExpressiveTheme` wrapper needs Material 3 1.5.0, which needs AGP 9.1 and compileSdk 37, so the app uses the Material 3 1.4.0 color, shape and type tokens.

## Privacy

MKV Forge has no analytics, no ads and no tracking, and it collects no personal data. It uses the internet for two things only:

1. In Developer mode, the core update check reads the public MKVToolNix tag list from the Codeberg API.
2. The About section loads the project owner's GitHub profile picture.

Both requests send nothing about you or your files.

## Licenses and source

MKV Forge is free software under the **GNU General Public License, version 2 or later** (`SPDX-License-Identifier: GPL-2.0-or-later`). Copyright (C) 2026 AnantoArafin. The full text is in [`LICENSE`](LICENSE).

The APK is a collection of separately licensed parts. The app code is GPL-2.0-or-later and, because it is linked with Apache-2.0 libraries, is distributed under GPL-3.0-or-later terms. The bundled MKVToolNix tools are separate programs, distributed here under GPL-2.0, and the bundled libraries keep their own licenses (GPL, LGPL, BSD, MIT, Apache-2.0 and others). Nothing here relicenses any component.

- [`NOTICE.md`](NOTICE.md) lists every bundled file with its version, license, copyright holder, upstream source and Termux build recipe.
- [`LICENSES/`](LICENSES) holds the full text of each license. The app shows them under **Settings → About → Licenses**.

### Source code offer

Every release publishes `MKVForge-source-vX.Y.Z.tar.gz` next to the APK. It holds the app source at the release tag, the upstream MKVToolNix 104.0 source, the upstream source of the other GPL and LGPL libraries, the pinned Termux build recipes and a `MANIFEST.txt` with the SHA-256 of every file. As a written offer, valid for at least three years from each release date, you can also ask for this source bundle in the repository's GitHub Issues.

### Replacing LGPL libraries

The LGPL libraries ship as separate `.so` files in `app/src/main/jniLibs/arm64-v8a/`. You can replace any of them with your own build, keep the plain file name and the `${ORIGIN}` RUNPATH, rebuild the APK, sign it with your own key and install it. The app does not restrict this. See [`NOTICE.md`](NOTICE.md) for the steps.

If you redistribute the app or its APK, you must also give the recipients the source code and the license notices, as the GPL requires.

## Credits

MKV Forge runs the `mkvmerge`, `mkvinfo`, `mkvextract` and `mkvpropedit` tools from [MKVToolNix](https://mkvtoolnix.download/) by Moritz Bunkus and contributors. The native builds come from the [Termux](https://github.com/termux/termux-packages) project. Thanks to every upstream author listed in [`NOTICE.md`](NOTICE.md).
