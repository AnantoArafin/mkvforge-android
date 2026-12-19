# Notices, licenses and source offer

## App identity

MKV Forge is an independent app. It is not the official MKVToolNix app, it is not connected to the MKVToolNix project, and it is not endorsed by that project or its author. The name MKVToolNix is used only to name the upstream command line tools that MKV Forge runs.

The app is built with AI tools (vibe coded). The project owner provides the ideas, direction and bug reports.

## App code

Copyright (C) 2026 AnantoArafin.

SPDX-License-Identifier: GPL-2.0-or-later

MKV Forge source code is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 2 of the License, or (at your option) any later version.

MKV Forge is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

The full license text is in [`LICENSE`](LICENSE) and in [`LICENSES/GPL-2.0.txt`](LICENSES/GPL-2.0.txt). The app also shows it under **Settings → About → Licenses**.

Source code: <https://github.com/AnantoArafin/mkvforge-android>

## License of the combined APK

The combined APK includes components under LGPL-3.0 and Apache-2.0 and is therefore distributed under GPL-3.0-or-later terms.

This does not change the license of the app source code, which stays GPL-2.0-or-later, and it does not change the license of any bundled component.

## Bundled MKVToolNix command line tools

The bundled `mkvmerge`, `mkvinfo`, `mkvextract` and `mkvpropedit` binaries are MKVToolNix version 104.0. They come from the Termux X11 package repository for aarch64:

- Package file: `mkvtoolnix_104.0_aarch64.deb`
- URL: <https://packages.termux.dev/apt/termux-x11/pool/main/m/mkvtoolnix/mkvtoolnix_104.0_aarch64.deb>
- SHA-256 of that file: `64664cb612013f02d05b6bc9aacdbcba38370ff9588af08bddbff6a129ea5030`
- Build recipe: Termux `x11-packages/mkvtoolnix/build.sh` at commit `236adff1c05d676246d68da95618706dc2ede258`
- Recipe source: <https://github.com/termux/termux-packages/blob/236adff1c05d676246d68da95618706dc2ede258/x11-packages/mkvtoolnix/build.sh>
- Upstream project: <https://codeberg.org/mbunkus/mkvtoolnix> (tag `release-104.0`, verified to exist)
- License: GNU General Public License, version 2 or later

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
| `libmkvmerge.so`, `libmkvinfo.so`, `libmkvextract.so`, `libmkvpropedit.so` | `mkvtoolnix_104.0_aarch64.deb` (termux-x11) | 104.0 | GPL-2.0-or-later | <https://codeberg.org/mbunkus/mkvtoolnix> |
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

## Source code offer

The complete corresponding source code for every GPL and LGPL component in a release is available:

1. As a release asset: `MKVForge-source-vX.Y.Z.tar.gz` on the release page <https://github.com/AnantoArafin/mkvforge-android/releases>. The bundle holds this app's source at the release tag, the upstream MKVToolNix 104.0 source, the pinned Termux build recipes and patches, and `MANIFEST.txt` with the version and SHA-256 of every file.
2. As a written offer, valid for at least three years from each release date: ask for the source in the repository's GitHub Issues (<https://github.com/AnantoArafin/mkvforge-android/issues>) and you will get the same source bundle.
3. From the upstream projects listed above, and from the Termux build recipes at the pinned commit.

The app is distributed on the same GitHub repository that holds this source and notice, so the source is available from the same place as the binary.

## Replacing LGPL libraries

The LGPL libraries that the app uses (Qt 6 Core, libebml, libmatroska, glib, libiconv, libgmp) ship as separate `.so` files in `app/src/main/jniLibs/arm64-v8a/`. The app does not restrict replacement of these libraries.

To use a modified library:

1. Build your version of the library for `arm64-v8a` with the Android NDK.
2. Replace the matching `lib*.so` file in `app/src/main/jniLibs/arm64-v8a/`. Keep the file name plain (no version suffix) and set the SONAME to that plain name.
3. Set the RUNPATH of the new file and of the tools to `${ORIGIN}`.
4. Rebuild the APK with `./gradlew :app:assembleRelease`.
5. Sign the APK with your own key and install it on your device.

## Privacy and network use

MKV Forge has no analytics, no ads and no tracking. The app does not collect or send personal data.

The app holds the `INTERNET` permission for two requests only:

1. In **Developer mode**, the core update check reads the public tag list of the MKVToolNix project from the Codeberg API (`https://codeberg.org/api/v1/repos/mbunkus/mkvtoolnix/tags`). It sends no data about you or your files.
2. The About section loads the project owner's GitHub profile picture from `https://github.com/AnantoArafin.png`. It sends no data about you or your files.

All other work (mux, inspect, extract, edit) happens on the device and needs no network.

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
