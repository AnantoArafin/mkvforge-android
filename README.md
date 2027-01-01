# MKV Forge

Create, inspect, extract and edit Matroska files on Android.

[![License: GPL-2.0](https://img.shields.io/badge/License-GPL--2.0-blue.svg)](LICENSE)
[![Latest release](https://img.shields.io/github/v/release/AnantoArafin/mkvforge-android)](https://github.com/AnantoArafin/mkvforge-android/releases/latest)
[![Android 9+](https://img.shields.io/badge/Android-9%2B-green.svg)]()
[![arm64-v8a](https://img.shields.io/badge/ABI-arm64--v8a-orange.svg)]()

> **Unofficial.** MKV Forge is an independent app. It runs the MKVToolNix command line tools and is not affiliated with or endorsed by the MKVToolNix project. It is built with AI tools: the project owner provides the ideas, direction and bug reports.

## Features

- **Home**: engine, MediaInfo and output folder status, quick actions, a daily tip and recent files.
- **Lab**: mux, edit, output and extract in one workspace, with tabs for Tracks, Metadata, Chapters & extras, Output and Extract.
- **Append files**: join files end to end on the Tracks tab, with Auto, File and Track append modes.
- **Track timing**: set delay, stretch, default duration, bitstream timing and a timestamps file per track on the Metadata tab.
- **Inspect**: MediaInfo sections (General, Video, Audio, Text, Menu), track details and the element tree.
- **Settings**: appearance, storage use, notifications, updates, engine and about.
- **Storage view**: see how much space the app cache and app data use, and clear old temporary files.
- **FFmpeg conversion**: export to other containers without re-encoding. With no edits, FFmpeg reads the file directly and makes no temporary copy.
- **Result window**: shows the outcome, time and full log, with options to copy or save the log.

## Screenshots

![Home screen](docs/images/home.png)
![Lab workspace](docs/images/lab.png)
![Inspect view](docs/images/inspect.png)
![Settings screen](docs/images/settings.png)

## Install

1. Download the APK from the [latest release](https://github.com/AnantoArafin/mkvforge-android/releases/latest).
2. [Verify it](#verify-a-release).
3. Install it. Needs an arm64-v8a device on Android 9 (API 28) or newer.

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

## Requirements and known limits

- arm64-v8a devices only.
- Android 9 (API 28) or newer.
- FFmpeg conversion uses stream copy only. No re-encoding.
- Text subtitles become mov_text for MP4 and MOV.
- One job runs at a time.
- Versions before 1.0.11 used the debug key. Uninstall them first.

## Privacy

MKV Forge has no analytics, ads or tracking. See [PRIVACY.md](PRIVACY.md).

## FAQ and troubleshooting

See [docs/FAQ.md](docs/FAQ.md).

## Licenses and source

MKV Forge is free software under GPL-2.0-or-later. See [NOTICE.md](NOTICE.md) for full details. Source is offered with every release and on request (anantoarafin@gmail.com). See [NOTICE.md](NOTICE.md#source-code-offer).

## Credits

MKV Forge is an independent app. It runs the MKVToolNix command line tools and is not affiliated with or endorsed by the MKVToolNix project. It runs the `mkvmerge`, `mkvinfo`, `mkvextract` and `mkvpropedit` tools from [MKVToolNix](https://mkvtoolnix.download/) by Moritz Bunkus and contributors. The native builds come from [Termux](https://github.com/termux/termux-packages). Container conversion uses [FFmpeg](https://ffmpeg.org/) 9.1 (LGPL-2.1-or-later). Inspect uses [MediaInfo](https://mediaarea.net/en/MediaInfo) (MediaInfoLib and ZenLib, BSD-2-Clause). Thanks to every upstream author listed in [NOTICE.md](NOTICE.md).