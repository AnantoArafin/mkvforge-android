#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-2.0-or-later
# Copyright (C) 2026 AnantoArafin
#
# Builds the source bundle for one release tag:
#   MKVForge-source-<tag>.tar.gz
#
# The bundle holds:
#   - the app source at the tag (git archive)
#   - the upstream MKVToolNix 104.0 source tarball
#   - the pinned upstream source tarballs of the bundled GPL and LGPL libraries
#     (scripts/library-sources.txt, made by scripts/pin-library-sources.py)
#   - the pinned Termux build recipes and patches for mkvtoolnix and every
#     bundled library
#   - MANIFEST.txt with versions and the SHA-256 of every file
#
# The script exits non-zero on any download or check failure, so it never
# writes an empty or partial bundle.

set -euo pipefail

usage() {
    echo "usage: $0 <tag> [output-directory]" >&2
    echo "example: $0 v1.0.11 release" >&2
    exit 2
}

[ "$#" -ge 1 ] || usage
TAG="$1"
OUT_DIR="${2:-release}"
OUT_DIR="$(mkdir -p "$OUT_DIR" && cd "$OUT_DIR" && pwd)"

case "$TAG" in
    v*) ;;
    *) echo "error: the tag must start with 'v', got '$TAG'" >&2; exit 2 ;;
esac

CORE_VERSION="104.0"
CORE_TAG="release-${CORE_VERSION}"
# Hash of mkvtoolnix_104.0_aarch64.deb from the Termux X11 repository.
CORE_DEB_SHA256="64664cb612013f02d05b6bc9aacdbcba38370ff9588af08bddbff6a129ea5030"
TERMUX_COMMIT="236adff1c05d676246d68da95618706dc2ede258"

# Termux packages that provide a bundled file, plus the two Qt packages the
# mkvtoolnix recipe uses.
PACKAGES=(
    mkvtoolnix
    qt6-qtbase
    libebml
    libmatroska
    libogg
    libvorbis
    libflac
    openssl
    libicu
    glib
    zlib
    zstd
    libdvdread
    libgmp
    libiconv
    pcre2
    double-conversion
    boost
    libc++
    libandroid-support
    libandroid-posix-semaphore
    libandroid-execinfo
)

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

WORK_DIR="$(mktemp -d)"
trap 'rm -rf "$WORK_DIR"' EXIT

STAGE="$WORK_DIR/MKVForge-source-$TAG"
mkdir -p "$STAGE/upstream" "$STAGE/termux-packages" "$STAGE/source"

fail() {
    echo "error: $*" >&2
    exit 1
}

fetch() {
    local url="$1" dest="$2"
    echo "fetch: $url"
    curl -fSL --retry 3 --retry-delay 2 --connect-timeout 30 -o "$dest" "$url" ||
        fail "download failed: $url"
    [ -s "$dest" ] || fail "download is empty: $url"
}

echohash() {
    sha256sum "$1" | cut -d' ' -f1
}

# 1. App source at the tag.
echo "archiving app source at $TAG"
git -C "$REPO_ROOT" rev-parse -q --verify "refs/tags/$TAG" >/dev/null ||
    fail "tag $TAG does not exist in $REPO_ROOT"
git -C "$REPO_ROOT" archive --format=tar --prefix="app-source/" "$TAG" |
    tar -x -C "$STAGE/source" || fail "git archive failed for tag $TAG"
[ -f "$STAGE/source/app-source/app/build.gradle.kts" ] ||
    fail "app source archive is missing app/build.gradle.kts"

# 2. Upstream MKVToolNix source for the bundled core version.
CORE_TARBALL="$STAGE/upstream/mkvtoolnix-${CORE_TAG}.tar.gz"
fetch "https://codeberg.org/mbunkus/mkvtoolnix/archive/${CORE_TAG}.tar.gz" "$CORE_TARBALL"
gzip -t "$CORE_TARBALL" || fail "the MKVToolNix tarball is not a valid gzip file"
CORE_LIST="$WORK_DIR/core-list.txt"
tar -tzf "$CORE_TARBALL" >"$CORE_LIST" || fail "could not list the MKVToolNix tarball"
grep -q 'src/merge/mkvmerge.cpp' "$CORE_LIST" ||
    fail "the MKVToolNix tarball does not look like the MKVToolNix source"

# 2b. Upstream source tarballs of the bundled GPL and LGPL libraries, from the
# pinned list. This fails the whole bundle if the list is missing or any hash
# does not match, so a release never ships without them.
"$SCRIPT_DIR/fetch-library-sources.sh" "$STAGE/upstream/libraries" ||
    fail "could not collect the library sources"

# 3. Termux build recipes and patches at the pinned commit.
TERMUX_TARBALL="$WORK_DIR/termux-packages-$TERMUX_COMMIT.tar.gz"
fetch "https://codeload.github.com/termux/termux-packages/tar.gz/$TERMUX_COMMIT" "$TERMUX_TARBALL"
gzip -t "$TERMUX_TARBALL" || fail "the Termux tarball is not a valid gzip file"

TERMUX_LIST="$WORK_DIR/termux-list.txt"
tar -tzf "$TERMUX_TARBALL" >"$TERMUX_LIST" || fail "could not list the Termux tarball"

PREFIX="termux-packages-$TERMUX_COMMIT"
PATTERNS=()
for pkg in "${PACKAGES[@]}"; do
    if grep -q "^$PREFIX/packages/$pkg/" "$TERMUX_LIST"; then
        PATTERNS+=("$PREFIX/packages/$pkg/*")
    elif grep -q "^$PREFIX/x11-packages/$pkg/" "$TERMUX_LIST"; then
        PATTERNS+=("$PREFIX/x11-packages/$pkg/*")
    else
        fail "Termux has no recipe for '$pkg' at commit $TERMUX_COMMIT"
    fi
done
for extra in scripts ndk-patches; do
    grep -q "^$PREFIX/$extra/" "$TERMUX_LIST" && PATTERNS+=("$PREFIX/$extra/*")
done
for extra in LICENSE.md build-package.sh; do
    grep -q "^$PREFIX/$extra$" "$TERMUX_LIST" && PATTERNS+=("$PREFIX/$extra")
done

tar -xzf "$TERMUX_TARBALL" -C "$STAGE/termux-packages" \
    --wildcards --strip-components=1 "${PATTERNS[@]}" ||
    fail "could not extract the Termux recipes from the pinned commit"

for pkg in "${PACKAGES[@]}"; do
    if [ ! -d "$STAGE/termux-packages/packages/$pkg" ] &&
        [ ! -d "$STAGE/termux-packages/x11-packages/$pkg" ]; then
        fail "missing Termux recipe for package '$pkg' at $TERMUX_COMMIT"
    fi
done
[ -f "$STAGE/termux-packages/x11-packages/mkvtoolnix/build.sh" ] ||
    fail "missing the mkvtoolnix build recipe"

# 4. Manifest with versions and the SHA-256 of every file in the bundle.
MANIFEST="$STAGE/MANIFEST.txt"
{
    echo "MKV Forge source bundle"
    echo "Tag: $TAG"
    echo "Created (UTC): $(date -u '+%Y-%m-%dT%H:%M:%SZ')"
    echo "Created by: scripts/make-source-bundle.sh"
    echo
    echo "App license: GPL-2.0-or-later (distributed under GPL-3.0-or-later terms because of linked Apache-2.0 libraries)"
    echo "Bundled native tools and libraries: separate programs, each under its own license (see NOTICE.md)"
    echo "App repository: https://github.com/AnantoArafin/mkvforge-android"
    echo
    echo "Library source tarballs (GPL and LGPL libraries, including FFmpeg 9.1): upstream/libraries/, pinned in scripts/library-sources.txt"
    echo "FFmpeg build flags: scripts/build-ffmpeg.sh (LGPL-2.1-or-later, no GPL parts, no video or audio encoders)"
    echo "Bundled core: MKVToolNix $CORE_VERSION"
    echo "Core upstream tag: $CORE_TAG"
    echo "Core source URL: https://codeberg.org/mbunkus/mkvtoolnix"
    echo "Core .deb: mkvtoolnix_${CORE_VERSION}_aarch64.deb"
    echo "Core .deb SHA-256: $CORE_DEB_SHA256"
    echo "Termux recipes commit: $TERMUX_COMMIT"
    echo
    echo "Bundled libraries and their Termux packages:"
    cat <<'EOF'
libQt6Core.so                     qt6-qtbase 6.12.1-1
libebml.so                        libebml 1.4.7
libmatroska.so                    libmatroska 1.7.2
libogg.so                         libogg 1.3.6-1
libvorbis.so                      libvorbis 1.3.7-4
libFLAC.so                        libflac 1.5.0-1
libcrypto.so                      openssl 4.1.1
libicudata.so libicui18n.so libicuuc.so   libicu 79.1
libglib-2.0.so                    glib 2.90.3
libz.so                           zlib 1.4
libzstd.so                        zstd 1.6.0
libdvdread.so                     libdvdread 7.1.1
libgmp.so                         libgmp 6.3.0-2
libiconv.so                       libiconv 1.19.1
libpcre2-8.so libpcre2-16.so      pcre2 10.50
libdouble-conversion.so           double-conversion 3.4.0
libboost_atomic.so libboost_filesystem.so  boost 1.92.0
libc++_shared.so                  libc++ 30
libandroid-support.so             libandroid-support 29-1
libandroid-posix-semaphore.so     libandroid-posix-semaphore 0.1-4
libandroid-execinfo.so            libandroid-execinfo 0.1-3
EOF
    echo
    echo "Files (SHA-256 is of the file as it appears in this bundle):"
    (cd "$STAGE" && find . -type f ! -name MANIFEST.txt -print0 |
        sort -z | xargs -0 sha256sum)
} >"$MANIFEST"

BUNDLE="$OUT_DIR/MKVForge-source-$TAG.tar.gz"
rm -f "$BUNDLE"
tar -czf "$BUNDLE" -C "$WORK_DIR" "MKVForge-source-$TAG" ||
    fail "could not write $BUNDLE"
[ -s "$BUNDLE" ] || fail "the source bundle is empty"

echo "source bundle: $BUNDLE"
echo "size: $(wc -c <"$BUNDLE") bytes"
echo "sha256: $(echohash "$BUNDLE")"
