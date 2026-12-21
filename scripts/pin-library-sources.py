#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-2.0-or-later
# Copyright (C) 2026 AnantoArafin
#
# Pins the upstream source tarballs of the GPL and LGPL libraries that MKV Forge
# bundles. It reads the Termux build recipes at the pinned commit as TEXT (it
# never runs them), downloads each source tarball, checks it against the SHA-256
# in the recipe, and writes scripts/library-sources.txt.
#
# Run it once, and again whenever the Termux commit or a package version changes:
#   python3 -I scripts/pin-library-sources.py
# Then commit scripts/library-sources.txt.
#
# Output lines: package <TAB> url <TAB> sha256 <TAB> file name
# The FFmpeg tarball (used by scripts/build-ffmpeg.sh) is pinned here too,
# because it does not come from a Termux recipe.

import fnmatch
import hashlib
import io
import re
import sys
import tarfile
import urllib.request
from pathlib import Path

TERMUX_COMMIT = "236adff1c05d676246d68da95618706dc2ede258"
PACKAGES = [
    "qt6-qtbase",
    "libebml",
    "libmatroska",
    "glib",
    "libiconv",
    "libgmp",
    "libdvdread",
]
OUT = Path(__file__).resolve().parent / "library-sources.txt"


def fetch(url: str) -> bytes:
    print("fetch:", url, file=sys.stderr)
    req = urllib.request.Request(url, headers={"User-Agent": "mkvforge-pin/1"})
    with urllib.request.urlopen(req, timeout=120) as r:
        return r.read()


def strip_prefix(value: str, pattern: str, longest: bool) -> str:
    rng = range(len(value), -1, -1) if longest else range(len(value) + 1)
    for i in rng:
        if fnmatch.fnmatchcase(value[:i], pattern):
            return value[i:]
    return value


def strip_suffix(value: str, pattern: str, longest: bool) -> str:
    rng = range(len(value) + 1) if longest else range(len(value), -1, -1)
    for i in rng:
        if fnmatch.fnmatchcase(value[i:], pattern):
            return value[:i]
    return value


BRACED = re.compile(r"\$\{(\w+)(?:(%%|%|##|#)([^}]*))?\}")
PLAIN = re.compile(r"\$(\w+)")


def expand(text: str, env: dict) -> str:
    for _ in range(10):
        def braced(m):
            name, op, pat = m.group(1), m.group(2), m.group(3)
            if name not in env:
                raise ValueError(f"unknown variable {name}")
            val = env[name]
            if op == "%":
                return strip_suffix(val, pat, False)
            if op == "%%":
                return strip_suffix(val, pat, True)
            if op == "#":
                return strip_prefix(val, pat, False)
            if op == "##":
                return strip_prefix(val, pat, True)
            return val

        new = BRACED.sub(braced, text)
        def plain(m):
            if m.group(1) not in env:
                raise ValueError(f"unknown variable {m.group(1)}")
            return env[m.group(1)]

        new = PLAIN.sub(plain, new)
        if new == text:
            return new
        text = new
    raise ValueError("expansion did not settle")


def parse_recipe(text: str):
    env = {}
    for line in text.splitlines():
        m = re.match(r"^(\w+)=(.*)$", line)
        if not m:
            continue
        name, value = m.group(1), m.group(2).strip()
        if name != "TERMUX_PKG_VERSION" and not name.startswith("_") and name not in (
                "TERMUX_PKG_SRCURL", "TERMUX_PKG_SHA256"):
            continue
        if "$(" in value or "`" in value or value.startswith("("):
            if name in ("TERMUX_PKG_SRCURL", "TERMUX_PKG_SHA256", "TERMUX_PKG_VERSION"):
                raise ValueError(f"{name} is not a plain value; pin this package by hand")
            continue
        if len(value) >= 2 and value[0] == value[-1] and value[0] in "\"'":
            value = value[1:-1]
        try:
            env[name] = expand(value, env)
        except ValueError:
            if name in ("TERMUX_PKG_SRCURL", "TERMUX_PKG_SHA256", "TERMUX_PKG_VERSION"):
                raise
    for need in ("TERMUX_PKG_SRCURL", "TERMUX_PKG_SHA256"):
        if need not in env:
            raise ValueError(f"recipe has no {need}")
    url = env["TERMUX_PKG_SRCURL"]
    if not url.startswith("https://") or url.startswith("git+"):
        raise ValueError(f"unsupported source URL: {url}")
    sha = env["TERMUX_PKG_SHA256"].lower()
    if not re.fullmatch(r"[0-9a-f]{64}", sha):
        raise ValueError(f"bad SHA-256: {sha}")
    return url, sha


def main() -> int:
    tarball = fetch(f"https://codeload.github.com/termux/termux-packages/tar.gz/{TERMUX_COMMIT}")
    wanted = {f"termux-packages-{TERMUX_COMMIT}/packages/{p}/build.sh": p for p in PACKAGES}
    recipes = {}
    with tarfile.open(fileobj=io.BytesIO(tarball), mode="r:gz") as tf:
        for member in tf:
            if member.name in wanted:
                recipes[wanted[member.name]] = tf.extractfile(member).read().decode("utf-8")
    lines = []
    failed = False
    for pkg in PACKAGES:
        try:
            if pkg not in recipes:
                raise ValueError("recipe not found at the pinned commit")
            url, sha = parse_recipe(recipes[pkg])
            data = fetch(url)
            got = hashlib.sha256(data).hexdigest()
            if got != sha:
                raise ValueError(f"SHA-256 mismatch: recipe {sha}, download {got}")
            name = url.rsplit("/", 1)[-1].split("?")[0]
            lines.append(f"{pkg}\t{url}\t{sha}\t{name}")
            print(f"ok: {pkg} {name}", file=sys.stderr)
        except Exception as exc:  # noqa: BLE001
            failed = True
            print(f"FAILED: {pkg}: {exc}", file=sys.stderr)
    if failed:
        print("Nothing written. Fix the failed packages (add them to the file by hand) and run again.",
              file=sys.stderr)
        return 1
    # FFmpeg comes from ffmpeg.org, not Termux, so it is pinned here by hand.
    # Keep it in step with scripts/build-ffmpeg.sh and NOTICE.md.
    lines.append(
        "ffmpeg\thttps://ffmpeg.org/releases/ffmpeg-7.1.tar.xz\t"
        "40973d44970dbc83ef302b0609f2e74982be2d85916dd2ee7472d30678a7abe6\t"
        "ffmpeg-7.1.tar.xz"
    )
    OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"wrote {OUT}", file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
