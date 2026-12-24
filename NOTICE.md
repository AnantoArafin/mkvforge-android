# Notices, licenses and source offer

## App identity

MKV Forge is an independent app. It runs the MKVToolNix command line tools and is not affiliated with or endorsed by the MKVToolNix project. The name MKVToolNix is used only to name the upstream command line tools that MKV Forge runs.

The MKVToolNix icons, logo and artwork are not used in this app. The MKV Forge icon is original.

The app is built with AI tools AI-assisted. The project owner provides the ideas, direction and bug reports. Copyright in the app code is claimed to the extent that the law allows for AI-assisted work, including the owner's direction, selection, arrangement and edits. The code is offered under the license below either way.

## App code

Copyright (C) 2026 AnantoArafin.

SPDX-License-Identifier: GPL-2.0-or-later

MKV Forge is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 2 of the License, or (at your option) any later version.

The full text of version 2 follows. The text of version 3 is in [`LICENSES/GPL-3.0.txt`](LICENSES/GPL-3.0.txt), because the app code is linked with Apache-2.0 libraries and is therefore distributed under GPL-3.0-or-later terms. The bundled native tools and libraries are separate programs under their own licenses. See [`NOTICE.md`](NOTICE.md).

MKV Forge is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

The full license text is in [`LICENSE`](LICENSE) and in [`LICENSES/GPL-2.0.txt`](LICENSES/GPL-2.0.txt). The app also shows it under **Settings → About → Licenses**.

Source code: <https://github.com/AnantoArafin/mkvforge-android>

## Licenses of the parts of the APK

The APK is a collection of separately licensed parts:

- **App code** (Kotlin, including the AndroidX, Jetpack Compose and Kotlin libraries it links): the MKV Forge source is GPL-2.0-or-later. Because it is linked with Apache-2.0 libraries, the compiled app is distributed under GPL-3.0-or-later terms.
- **Native tools and libraries** (the `lib*.so` files): separate programs and libraries. The app starts the tools as child processes and they load the libraries from the app's own folder. Each keeps its own license, listed below. The MKVToolNix tools are distributed here under GPL-2.0. The bundled FFmpeg program (`libffmpeg.so`) is under LGPL-2.1-or-later.

Nothing in this notice relicenses any component.

## MediaInfo library

This product uses [MediaInfo](https://mediaarea.net/en/MediaInfo) library, Copyright (c) 2002-2026 [MediaArea.net SARL](mailto:info@mediaarea.net).

The Inspect screen reads the file with the full MediaInfoLib library, so it shows the same terms and value formats as the MediaInfo app. The library is shipped inside the Android wrapper `io.github.marlboro-advance:mediainfo-android` version 1.0.2:

- Maven Central file: `https://repo1.maven.org/maven2/io/github/marlboro-advance/mediainfo-android/1.0.2/mediainfo-android-1.0.2.aar`
- SHA-256 of that file: `24ec0a447c10a1b7bf51d006811d2b43ef2ac73d9753f4d763e7ca8fe9212d33`
- Wrapper source: <https://github.com/marlboro-advance/mediainfoAndroid> (BSD-2-Clause)
- MediaInfoLib source: <https://github.com/MediaArea/MediaInfoLib> (BSD-2-Clause for MediaInfoLib; the bundled ZenLib part is zlib)
- MediaInfoLib version in the wrapper: 22.05
- License: BSD-2-Clause, [`LICENSES/BSD-2-Clause.txt`](LICENSES/BSD-2-Clause.txt) and <https://mediaarea.net/en/MediaInfo/License>.

Only the `arm64-v8a` files from the wrapper are in the APK: `libmediainfo.so` (MediaInfoLib) and `libzen.so` (ZenLib). They are loaded in the app process by the wrapper through `System.loadLibrary`. They are not part of `app/src/main/jniLibs/`; Gradle copies them in from the AAR at build time. This notice is also part of the app's license screen.

## Bundled MKVToolNix command line tools

The bundled `mkvmerge`, `mkvinfo`, `mkvextract` and `mkvpropedit` binaries are MKVToolNix version 104.0. They come from the Termux X11 package repository for aarch64:

- Package file: `mkvtoolnix_104.0_aarch64.deb`
- URL: <https://packages.termux.dev/apt/termux-x11/pool/main/m/mkvtoolnix/mkvtoolnix_104.0_aarch64.deb>
- SHA-256 of that file: `64664cb612013f02d05b6bc9aacdbcba38370ff9588af08bddbff6a129ea5030`
- Build recipe: Termux `x11-packages/mkvtoolnix/build.sh` at commit `236adff1c05d676246d68da95618706dc2ede258`
- Recipe source: <https://github.com/termux/termux-packages/blob/236adff1c05d676246d68da95618706dc2ede258/x11-packages/mkvtoolnix/build.sh>
- Upstream project: <https://codeberg.org/mbunkus/mkvtoolnix> (tag `release-104.0`, verified to exist)
- License: GNU General Public License, version 2. The project README says "GPL v2". The Debian copyright file lists GPL-2+ (version 2 or later). MKV Forge takes the stricter reading and distributes the tools under GPL-2.0 terms, which both readings allow.

### Changes made to the binaries

The source code of these tools was not changed. Only the packaging changed:

- RUNPATH was set to `${ORIGIN}` so each tool finds the libraries in the same folder.
- Versioned shared library names such as `libQt6Core.so.6` were renamed to plain `.so` names, and the SONAME and the references to them were updated, so Android extracts and loads them.
- The files were renamed to `lib*.so` and placed in `app/src/main/jniLibs/arm64-v8a/`.

These changes are packaging changes for Android. They are documented here because the GNU GPL requires a notice that the files were changed.

## Bundled shared libraries (complete list)

This is the complete audit of `app/src/main/jniLibs/arm64-v8a/`. All 30 files are listed. Each library keeps its own license. Versions are the Termux package versions; each bundled file was checked against the matching Termux package build (file size and version strings match).

Termux package index used: `https://packages.termux.dev/apt/termux-main/dists/stable/main/binary-aarch64/Packages` and `https://packages.termux.dev/apt/termux-x11/dists/x11/main/binary-aarch64/Packages`, both read on 2026-12-19. Build recipes pinned at the termux-packages commit `236adff1c05d676246d68da95618706dc2ede258`.

| Bundled file(s) | Termux package and `.deb` file | Version | License (SPDX) | Upstream source |
| --- | --- | --- | --- | --- |
| `libmkvmerge.so`, `libmkvinfo.so`, `libmkvextract.so`, `libmkvpropedit.so` | `mkvtoolnix_104.0_aarch64.deb` (termux-x11) | 104.0 | GPL-2.0 (see above) | <https://codeberg.org/mbunkus/mkvtoolnix> |
| `libffmpeg.so` | built from source (see FFmpeg section below) | 9.1 | LGPL-2.1-or-later | <https://ffmpeg.org/> |
| `libQt6Core.so` | `qt6-qtbase_6.12.1-1_aarch64.deb` | 6.12.1-1 | LGPL-3.0-only (used under LGPL-3.0) | <https://code.qt.io/cgit/qt/qtbase.git> |
| `libebml.so` | `libebml_1.4.7_aarch64.deb` | 1.4.7 | LGPL-2.1-only | <https://github.com/Matroska-Org/libebml> |
| `libmatroska.so` | `libmatroska_1.7.2_aarch64.deb` | 1.7.2 | LGPL-2.1-only | <https://github.com/Matroska-Org/libmatroska> |
| `libogg.so` | `libogg_1.3.6-1_aarch64.deb` | 1.3.6-1 | BSD-3-Clause | <https://github.com/xiph/ogg> |
| `libvorbis.so` | `libvorbis_1.3.7-4_aarch64.deb` | 1.3.7-4 | BSD-3-Clause | <https://github.com/xiph/vorbis> |
| `libFLAC.so` | `libflac_1.5.0-1_aarch64.deb` | 1.5.0-1 | BSD-3-Clause | <https://github.com/xiph/flac> |
| `libcrypto.so` | `openssl_1:4.1.1_aarch64.deb` | 4.1.1 | Apache-2.0 | <https://github.com/openssl/openssl> |
| `libicudata.so`, `libicui18n.so`, `libicuuc.so` | `libicu_79.1_aarch64.deb` | 79.1 | Unicode-3.0 | <https://github.com/unicode-org/icu> |
| `libglib-2.0.so` | `glib_2.90.3_aarch64.deb` | 2.90.3 | LGPL-2.1-or-later | <https://gitlab.gnome.org/GNOME/glib> |
| `libz.so` | `zlib_1.4_aarch64.deb` | 1.4 | Zlib | <https://zlib.net/> |
| `libzstd.so` | `zstd_1.6.0_aarch64.deb` | 1.6.0 | BSD-3-Clause | <https://github.com/facebook/zstd> |
| `libdvdread.so` | `libdvdread_7.1.1_aarch64.deb` | 7.1.1 | GPL-2.0-or-later | <https://code.videolan.org/videolan/libdvdread> |
| `libgmp.so` | `libgmp_6.3.0-2_aarch64.deb` | 6.3.0-2 | LGPL-3.0-or-later OR GPL-2.0-or-later | <https://gmplib.org/> |
| `libiconv.so` | `libiconv_1.19.1_aarch64.deb` | 1.19.1 | LGPL-2.1-or-later | <https://www.gnu.org/software/libiconv/> |
| `libpcre2-8.so`, `libpcre2-16.so` | `pcre2_10.50_aarch64.deb` | 10.50 | BSD-3-Clause | <https://github.com/PCRE2Project/pcre2> |
| `libdouble-conversion.so` | `double-conversion_3.4.0_aarch64.deb` | 3.4.0 | BSD-3-Clause | <https://github.com/google/double-conversion> |
| `libboost_atomic.so`, `libboost_filesystem.so` | `boost_1:1.92.0_aarch64.deb` | 1.92.0 | BSL-1.0 | <https://www.boost.org/> |
| `libc++_shared.so` | `libc++_30_aarch64.deb` | 30 (LLVM) | Apache-2.0 WITH LLVM-exception | <https://libcxx.llvm.org/> |
| `libandroid-support.so` | `libandroid-support_29-1_aarch64.deb` | 29-1 | Apache-2.0 AND MIT | <https://github.com/termux/libandroid-support> |
| `libandroid-posix-semaphore.so` | `libandroid-posix-semaphore_0.1-4_aarch64.deb` | 0.1-4 | MIT | <https://github.com/termux/termux-packages/tree/236adff1c05d676246d68da95618706dc2ede258/packages/libandroid-posix-semaphore> |
| `libandroid-execinfo.so` | `libandroid-execinfo_0.1-3_aarch64.deb` | 0.1-3 | BSD-2-Clause | <https://github.com/termux/termux-packages/tree/236adff1c05d676246d68da95618706dc2ede258/packages/libandroid-execinfo> |

Other Termux packages that the `mkvtoolnix` package or its libraries depend on (`cmark`, `freetype`, `harfbuzz`, `libpng`, `libffi`, `libbz2`, `xz-utils`, `krb5` and the X11 libraries) do not ship a separate file in this app. They are either linked statically into the files above or not used by the code paths the app runs. No other native library is included.

The full text of every license above is in [`LICENSES/`](LICENSES). OpenSSL 3 and later use the Apache License 2.0, so `LICENSES/Apache-2.0.txt` is the OpenSSL license text.

## Copyright notices of bundled libraries

The license texts in [`LICENSES/`](LICENSES) are the standard texts. The copyright holders of the bundled components are:

- MKVToolNix: Moritz Bunkus and contributors.
- FFmpeg: the FFmpeg developers.
- Qt 6 Core: The Qt Company Ltd. and other Qt contributors.
- libebml and libmatroska: Moritz Bunkus, Steve Lhomme, the Matroska non-profit organization and other contributors.
- libogg, libvorbis, libFLAC: Xiph.Org Foundation and contributors (libFLAC also Josh Coalson).
- OpenSSL (`libcrypto`): The OpenSSL Project Authors.
- ICU (`libicu*`): Unicode, Inc. and others.
- GLib: the GNOME contributors.
- zlib: Jean-loup Gailly and Mark Adler.
- zstd: Meta Platforms, Inc. and affiliates.
- libdvdread: the libdvdread contributors.
- GMP (`libgmp`) and libiconv: Free Software Foundation, Inc. and contributors.
- PCRE2: University of Cambridge, Philip Hazel and Zoltan Herczeg.
- double-conversion: Google Inc. and the V8 project authors.
- Boost: the Boost authors.
- libc++ (`libc++_shared`): the LLVM Project contributors.
- libandroid-support, libandroid-posix-semaphore, libandroid-execinfo: Termux contributors and the original authors named in those packages.

The exact copyright lines are in each upstream source tree and in the pinned Termux recipes. This list names the holders and does not replace those notices.

## Third-party code inside Qt

Qt 6 Core contains small third-party components with their own notices (for example forkfd, TinyCBOR, and Unicode and timezone data). The Qt Company lists them with their licenses in "Licenses Used in Qt" and "Qt Attributions" at <https://doc.qt.io/qt-6/licenses-used-in-qt.html>. Those notices apply to `libQt6Core.so`, and the matching source is in the Qt source tarball named above.

## Trademarks

MKVToolNix, Matroska, Termux, Android, Qt and all other product names are trademarks of their respective owners. They are used here only to say what the app works with. MKV Forge is not affiliated with, endorsed by or sponsored by any of them.

## App dependencies and build tools

These are linked into the app code. All are licensed under Apache-2.0 (`LICENSES/Apache-2.0.txt`), except MediaInfo. Where a dependency ships a NOTICE file, it stays with that dependency.

- Kotlin standard library and kotlinx.coroutines: JetBrains s.r.o. and contributors.
- AndroidX (core-ktx, activity-compose, lifecycle, documentfile), Jetpack Compose and Material 3: The Android Open Source Project.
- Material Icons (`material-icons-extended`): Google LLC and The Android Open Source Project.
- MediaInfo Android wrapper (`io.github.marlboro-advance:mediainfo-android:1.0.2`): BSD-2-Clause, with MediaInfoLib and ZenLib inside (see the MediaInfo section above). Its JNI wrapper code is in `classes.jar` and its native files are `libmediainfo.so` and `libzen.so`.

Not shipped in the APK: the Gradle wrapper (Apache-2.0, Gradle Inc.) and the test libraries JUnit 4 (EPL-1.0) and `org.json`.

## Source code offer

The source code for every GPL and LGPL component in a release is available:

1. As a release asset: `MKVForge-source-vX.Y.Z.tar.gz` on the release page <https://github.com/AnantoArafin/mkvforge-android/releases>. The bundle holds this app's source at the release tag, the upstream MKVToolNix 104.0 source, the upstream source tarballs of the other GPL and LGPL libraries (Qt 6 Core, libebml, libmatroska, GLib, libiconv, libgmp and libdvdread, in `upstream/libraries/`, each checked against the SHA-256 pinned in the Termux recipe), the pinned Termux build recipes and patches, and `MANIFEST.txt` with the version and SHA-256 of every file.
2. As a written offer, valid for at least three years from each release date: ask for the source bundle, or for the source of any component listed above, in the repository's GitHub Issues (<https://github.com/AnantoArafin/mkvforge-android/issues>) or by email to anantoarafin@gmail.com. You will get it for no more than the cost of physically providing it.
3. From the upstream projects listed above, and from the Termux build recipes at the pinned commit.

The app is distributed on the same GitHub repository that holds this source and notice, so the source is available from the same place as the binary.

## Bundled FFmpeg command line tool

The bundled `libffmpeg.so` is FFmpeg version 9.1 for aarch64, built from the official FFmpeg source as a position-independent executable. It links against the Android system libraries `libc.so` and `libm.so`, so it can start on Android 9 and newer:

- Source: <https://ffmpeg.org/releases/ffmpeg-9.1.tar.xz>
- SHA-256 of that source file: `1a4d394ae63d190a526cd052eb4415c156b5c5e2df37efab41a7de0b8fde2433`
- License: LGPL-2.1-or-later. The build has no GPL or nonfree parts and no video or audio encoders. It only copies streams between containers and converts text subtitles. The build flags are in `scripts/build-ffmpeg.sh`.
- License text: [`LICENSES/LGPL-2.1.txt`](LICENSES/LGPL-2.1.txt).

The FFmpeg source is also part of every source bundle (`MKVForge-source-vX.Y.Z.tar.gz`), under `upstream/libraries/`.

## Replacing LGPL libraries

The LGPL libraries that the app uses (Qt 6 Core, libebml, libmatroska, glib, libiconv, libgmp and the FFmpeg program `libffmpeg.so`) ship as separate `.so` files in `app/src/main/jniLibs/arm64-v8a/`. The app does not restrict replacement of these libraries.

To use a modified library:

1. Build your version of the library for `arm64-v8a` with the Android NDK.
2. Replace the matching `lib*.so` file in `app/src/main/jniLibs/arm64-v8a/`. Keep the file name plain (no version suffix) and set the SONAME to that plain name.
3. Set the RUNPATH of the new file and of the tools to `${ORIGIN}`.
4. Rebuild the APK with `./gradlew :app:assembleRelease`.
5. Sign the APK with your own key and install it on your device.

## Privacy and network use

MKV Forge has no analytics, no ads and no tracking. The app does not collect or send personal data.

The app holds the `INTERNET` permission for these requests only:

1. The app update checker reads the latest release of MKV Forge from the GitHub API (`https://api.github.com/repos/AnantoArafin/mkvforge-android/releases/latest`). When you tap the update button, the app downloads the release APK from the GitHub release page into its private cache folder and opens the Android installer. This uses the `REQUEST_INSTALL_PACKAGES` permission ("Install unknown apps"). You can turn the check off in **Settings → Updates**. It sends no data about you or your files.
2. In **Developer mode**, the core update check reads the public tag list of the MKVToolNix project from the Codeberg API (`https://codeberg.org/api/v1/repos/mbunkus/mkvtoolnix/tags`) and the FFmpeg release list from `https://ffmpeg.org/releases/`. It sends no data about you or your files.
3. **Report issue** and the release page buttons open a GitHub web page in your browser.

All other work (mux, inspect, extract, edit, convert) happens on the device and needs no network.

## Verifying a release

Releases are built by GitHub Actions and signed in a separate job, from the tag. The build job has no signing key. The signing job does not check out this repository and runs no code from it. The APK signing certificate SHA-256 fingerprint is published in the README. To check a downloaded APK:

```bash
apksigner verify --print-certs MKVForge-arm64-v8a-vX.Y.Z.apk
sha256sum -c SHA256SUMS
```

The certificate SHA-256 must match the value in the README and in the release notes:

```
DB:F4:3B:8C:38:10:B7:51:4E:42:AC:B5:4F:23:38:15:15:07:AA:CD:5B:E7:A3:16:C8:68:DB:A2:A2:0F:94:C6
```

## No warranty

The app and the bundled tools are provided "as is", without warranty of any kind. The authors and copyright holders are not liable for any damage or data loss that results from their use.
