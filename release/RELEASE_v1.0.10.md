# MKV Forge v1.0.10

This release renames the project and fixes the license notices.

## New name

- The app and the project are now **MKV Forge**. The old name used the MKVToolNix name, which belongs to the upstream project.
- MKVToolNix is named only as the source of the `mkvmerge`, `mkvinfo`, `mkvextract` and `mkvpropedit` tools that the app runs.
- The app has a new app ID, `org.mkvforge.mobile`. It installs as a new app and does not update version 1.0.9. Remove the old app after you install this one.

## License fixes

- The app code is stated as GNU GPL v2 or later.
- `NOTICE.md` now gives the correct upstream source, every bundled library with its license and source link, and the exact changes made to the binaries.
- The full notices and the GPL v2 text are inside the app: **Settings → About → Licenses**.
- The README explains how to get the source, as the GPL requires for the bundled tools.

## Download

Download `MKVForge-arm64-v8a-v1.0.10.apk` and install it on an arm64 Android phone (Android 9 or newer).

## Notes

- This app is independent. It is not the official MKVToolNix app and is not connected to the MKVToolNix project.
- The app is built with AI (vibe coded) from ideas, direction and bug reports by the project owner.
- Source code: https://github.com/AnantoArafin/mkvforge-android
