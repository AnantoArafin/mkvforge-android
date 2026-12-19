# Third-party notices

## Unofficial app and AI disclosure

This app is not the official MKVToolNix app and is not connected to the MKVToolNix project. It is built with AI tools (vibe coded). The project owner provides the ideas, direction and bug reports.

## MKVToolNix

The bundled `mkvmerge`, `mkvinfo`, `mkvextract` and `mkvpropedit` binaries are version 104.0, taken from the Termux X11 package repository for aarch64:

- Package: `https://packages.termux.dev/apt/termux-x11/pool/main/m/mkvtoolnix/mkvtoolnix_104.0_aarch64.deb`
- Source code: `https://codeberg.org/mfeb/mkvtoolnix`
- License: GNU General Public License v2 or later

The binaries were modified: RUNPATH was set to `$ORIGIN`, and versioned shared library names were changed to plain `.so` names.

## Bundled shared libraries

The app also bundles library files from Termux packages needed by MKVToolNix, including Qt 6, libebml, libmatroska, libogg, libvorbis, libFLAC, libcrypto, libicu, glib, zlib, zstd, libdvdread, libgmp, libiconv, libpcre2, libdouble-conversion, libboost_filesystem, libc++ and Termux support libraries. Each library keeps its own license; see the Termux package metadata and upstream projects for details.

## Jetpack Compose and AndroidX

This app uses AndroidX libraries, including Compose, Material 3, Activity, Lifecycle and Core, licensed under the Apache License 2.0.
