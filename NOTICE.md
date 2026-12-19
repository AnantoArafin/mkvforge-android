# Notices and licenses

## App identity

MKV Forge is an independent app. It is not the official MKVToolNix app, it is not connected to the MKVToolNix project, and it is not endorsed by that project or its author. The name MKVToolNix is used only to name the upstream command line tools that MKV Forge runs.

The app is built with AI tools (vibe coded). The project owner provides the ideas, direction and bug reports.

## App code

Copyright (C) 2026 AnantoArafin.

MKV Forge source code is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 2 of the License, or (at your option) any later version.

MKV Forge is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

The full license text is in [`LICENSE`](LICENSE), and it is also inside the app under **Settings → About → Licenses**.

Source code: <https://github.com/AnantoArafin/mkvforge-android>

## MKVToolNix command line tools

The bundled `mkvmerge`, `mkvinfo`, `mkvextract` and `mkvpropedit` binaries are version 104.0. They come from the Termux X11 package repository for aarch64:

- Package: `https://packages.termux.dev/apt/termux-x11/pool/main/m/mkvtoolnix/mkvtoolnix_104.0_aarch64.deb`
- Termux build recipe: <https://github.com/termux/termux-packages/tree/master/packages/mkvtoolnix>
- Upstream project: <https://codeberg.org/mbunkus/mkvtoolnix> (tag `release-104.0`)
- License: GNU General Public License, version 2 or later

### Changes made to the binaries

The source code of these tools was not changed. Only the packaging changed:

- RUNPATH was set to `$ORIGIN` so each tool finds the libraries in the same folder.
- Versioned shared library names such as `libQt6Core.so.6` were renamed to plain `.so` names, and the references to them were updated, so Android extracts and loads them.
- The files were renamed to `lib*.so` and placed in `app/src/main/jniLibs/arm64-v8a/`.

These changes are packaging changes for Android. They are documented here because the GNU GPL requires a notice that the files were changed.

### Source code offer

The complete corresponding source code for these GPL components is available:

1. From the upstream project at <https://codeberg.org/mbunkus/mkvtoolnix> (tag `release-104.0`), which is the same version that the Termux package builds.
2. From the Termux build recipe linked above, which shows how the binaries and libraries were compiled.
3. From this app repository, which contains the packaged binaries and the steps used to change them.

The app is distributed on the same GitHub repository that holds this source and notice, so the source is available from the same place as the binary.

## Bundled shared libraries

The `app/src/main/jniLibs/arm64-v8a/` folder also holds libraries that the tools need. Each library keeps its own license.

| Library | License | Source |
| --- | --- | --- |
| Qt 6 Core | LGPL-3.0 / GPL-3.0 (dual) | <https://code.qt.io/cgit/qt/> |
| libebml | LGPL-2.1 | <https://github.com/Matroska-Org/libebml> |
| libmatroska | LGPL-2.1 | <https://github.com/Matroska-Org/libmatroska> |
| libogg | BSD-3-Clause | <https://github.com/xiph/ogg> |
| libvorbis | BSD-3-Clause | <https://github.com/xiph/vorbis> |
| libFLAC | BSD-3-Clause | <https://github.com/xiph/flac> |
| OpenSSL (`libcrypto`) | Apache-2.0 | <https://github.com/openssl/openssl> |
| ICU | Unicode-3.0 | <https://github.com/unicode-org/icu> |
| glib | LGPL-2.1-or-later | <https://gitlab.gnome.org/GNOME/glib> |
| zlib | Zlib | <https://zlib.net/> |
| zstd | BSD-3-Clause | <https://github.com/facebook/zstd> |
| libdvdread | GPL-2.0-or-later | <https://code.videolan.org/videolan/libdvdread> |
| libgmp | LGPL-3.0-or-later / GPL-2.0-or-later (dual) | <https://gmplib.org/> |
| libiconv | LGPL-2.1-or-later | <https://www.gnu.org/software/libiconv/> |
| libpcre2 | BSD-3-Clause | <https://github.com/PCRE2Project/pcre2> |
| libdouble-conversion | BSD-3-Clause | <https://github.com/google/double-conversion> |
| Boost (filesystem, atomic) | BSL-1.0 | <https://www.boost.org/> |
| libc++ | Apache-2.0 WITH LLVM-exception | <https://libcxx.llvm.org/> |
| Termux support libraries (`libandroid-support`, `libandroid-posix-semaphore`, `libandroid-execinfo`) | See each Termux package | <https://github.com/termux/termux-packages> |

The libraries come from the Termux packages linked above. Their source is available from the upstream projects and from the Termux build recipes.

The Qt 6 libraries are used under the LGPL. The app source is public and can be rebuilt with modified versions of these libraries. The app does not stop you from replacing them.

## AndroidX, Jetpack Compose and Kotlin

The app uses AndroidX libraries, including Compose, Material 3, Activity, Lifecycle and Core, and the Kotlin standard library. These are licensed under the Apache License 2.0. The app also uses `kotlinx-coroutines`, licensed under the Apache License 2.0. `org.json` is used only in unit tests and is not part of the app.

## No warranty

The app and the bundled tools are provided "as is", without warranty of any kind. The authors and copyright holders are not liable for any damage or data loss that results from their use.
