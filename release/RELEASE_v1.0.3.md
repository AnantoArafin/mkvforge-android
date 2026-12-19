# MKV Forge (old name: MKVToolNix for Android) v1.0.3

> **Old release, old name.** This version was published as "MKVToolNix for Android". That name was wrong: the app is independent and is not the official MKVToolNix app. The app is now called **MKV Forge**. Newer versions have the app ID `org.mkvforge.mobile` and install as a new app. The latest release is at https://github.com/AnantoArafin/mkvforge-android/releases/latest

Fixes the native engine error `cannot find "libQt6Core.so"`.

## Changelog

- Fixed the real cause of `cannot find "libQt6Core.so"`:
  - The library file is named `libQt6Core.so`, but its internal library name (SONAME) was still `libQt6Core.so.6`. The tools need the Qt_6 version symbols from `libQt6Core.so`, so the linker rejected the library.
  - The internal library name now matches the file name for all 9 libraries that had a version suffix (`libQt6Core.so`, `libcrypto.so`, `libdvdread.so`, `libglib-2.0.so`, `libicudata.so`, `libicui18n.so`, `libicuuc.so`, `libz.so`, `libzstd.so`).
- Added a **Copy error message** button under the engine error in Settings. It copies the full error text to the clipboard.
- The engine error text is no longer cut off at 160 characters.
- The version text in Settings now reads the real app version.

## Notes

- Architecture: arm64-v8a only.
- Install over an older version to keep your data.
