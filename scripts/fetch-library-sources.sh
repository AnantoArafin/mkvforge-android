#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-2.0-or-later
# Copyright (C) 2026 AnantoArafin
#
# Downloads the pinned source tarballs of the bundled GPL and LGPL libraries
# listed in scripts/library-sources.txt, checks each SHA-256, and copies them
# into <output-directory>. Fails if the list is missing, a required package is
# not in it, or any download or hash check fails.
#
# usage: fetch-library-sources.sh <output-directory>

set -euo pipefail

[ "$#" -eq 1 ] || { echo "usage: $0 <output-directory>" >&2; exit 2; }
OUT="$1"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LIST="${LIBRARY_SOURCES_FILE:-$SCRIPT_DIR/library-sources.txt}"
REQUIRED=(qt6-qtbase libebml libmatroska glib libiconv libgmp libdvdread ffmpeg)

fail() { echo "error: $*" >&2; exit 1; }

[ -s "$LIST" ] || fail "$LIST is missing. Run: python3 -I scripts/pin-library-sources.py and commit the result."
mkdir -p "$OUT"

for pkg in "${REQUIRED[@]}"; do
    n=$(awk -F'\t' -v p="$pkg" '$1==p' "$LIST" | wc -l)
    [ "$n" -eq 1 ] || fail "$LIST must list '$pkg' exactly once (found $n)"
done

while IFS=$'\t' read -r pkg url sha name; do
    [ -n "$pkg" ] || continue
    case "$name" in */*|"") fail "bad file name for $pkg" ;; esac
    [[ "$sha" =~ ^[0-9a-f]{64}$ ]] || fail "bad SHA-256 for $pkg"
    echo "fetch: $url"
    curl -fsSL --retry 3 --retry-delay 2 --connect-timeout 30 -o "$OUT/$name" "$url" ||
        fail "download failed: $url"
    got=$(sha256sum "$OUT/$name" | cut -d' ' -f1)
    [ "$got" = "$sha" ] || fail "SHA-256 mismatch for $name: expected $sha, got $got"
done <"$LIST"
echo "library sources: $(ls "$OUT" | wc -l) files in $OUT"
