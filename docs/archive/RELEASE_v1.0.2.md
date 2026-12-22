# MKV Forge (old name: MKVToolNix for Android) v1.0.2

> **Old release, old name.** This version was published as "MKVToolNix for Android". That name was wrong: the app is independent and is not the official MKVToolNix app. The app is now called **MKV Forge**. Newer versions have the app ID `org.mkvforge.mobile` and install as a new app. The latest release is at https://github.com/AnantoArafin/mkvforge-android/releases/latest

Fixes the native engine error `cannot find "libQt6Core.so"`.

## Changelog

- Fixed the main native engine error: `cannot find "libQt6Core.so"`.
  - The bundled libraries used the run path `$ORIGIN`. Android's linker only accepts `${ORIGIN}`, so it did not find the library files next to each tool.
  - All 29 bundled libraries now use `${ORIGIN}`. Each tool and library finds its dependencies in the same folder.
- The engine strip on the Home screen is now a button. Tap it to check the engine again. It also shows more of the error text.

## Notes

- Architecture: arm64-v8a only.
- Install over an older version to keep your data.
