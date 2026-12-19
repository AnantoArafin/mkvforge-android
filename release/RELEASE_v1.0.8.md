# MKV Forge (old name: MKVToolNix for Android) v1.0.8

> **Old release, old name.** This version was published as "MKVToolNix for Android". That name was wrong: the app is independent and is not the official MKVToolNix app. The app is now called **MKV Forge**. Newer versions have the app ID `org.mkvforge.mobile` and install as a new app. The latest release is at https://github.com/AnantoArafin/mkvforge-android/releases/latest

Fixes a bug where an MKV file loaded fine in Inspect, but Extract and Edit said it was not a Matroska file.

## Cause

The bundled `mkvmerge` 104 writes the newer JSON identification layout (schema v20). In that layout:

- `container.properties.container_type` is a number (`17` = Matroska), not the word "Matroska".
- The readable container name is in `container.type`.
- `recognized` and `supported` are true/false values, not lists.

The app looked only for the word "Matroska", so it marked a real Matroska file as not Matroska. Inspect still worked because it shows any file type.

## Changelog

- Fixed the Matroska and WebM detection for the newer JSON layout.
- The app reads the container type number and the readable name. It also still reads the older text layout.
- The segment title shows again in Inspect.
- Container details show the readable name (for example "Matroska") instead of a number.

## Notes

- Architecture: arm64-v8a only.
- Install over an older version to keep your data.
- This app is unofficial. It is not the official MKVToolNix app. It is built with AI (vibe coded) from ideas, direction and bug reports by the project owner.
