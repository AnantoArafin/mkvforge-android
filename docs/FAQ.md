# FAQ

## Why arm64 only?

The bundled MKVToolNix and FFmpeg binaries are built for arm64-v8a. Older or 32-bit devices are not supported.

## Why are there several update checks?

One checks for a new app release on GitHub. The Developer mode check looks for newer MKVToolNix core libraries on Codeberg, newer FFmpeg releases on ffmpeg.org, and newer MediaInfoLib tags on GitHub. They are separate because the app and the tools update on different schedules.

## Does it re-encode video or audio?

No. FFmpeg conversion uses stream copy only. Video and audio are never re-encoded.

## Where do outputs go?

Outputs are written directly into the folder you choose, with a new name when a file with that name exists. No input file is copied. For a format change with edits, a temporary Matroska file is kept in the app cache during the job and deleted at the end. You can set a default output folder in Settings to skip the folder question.

## Why does it ask for notification permission?

MKV Forge asks Android directly when a job needs it. It never shows its own permission dialog. Notifications tell you when a job finishes.

## How do I verify the APK?

Download `SHA256SUMS` and run `sha256sum -c SHA256SUMS`. Then run `apksigner verify --print-certs` and compare the certificate SHA-256 with the value in the README.

## How do I request the source code?

Ask in the repository's GitHub Issues. The source bundle is also published as a release asset named `MKVForge-source-vX.Y.Z.tar.gz`.

## How do I report a bug?

Use the **Report issue** button in Settings, or open an issue on GitHub. Include the app version, Android version, device and steps to reproduce. A bug report log can be recorded in Settings.