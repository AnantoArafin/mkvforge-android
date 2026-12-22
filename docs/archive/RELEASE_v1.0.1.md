# MKV Forge (old name: MKVToolNix for Android) v1.0.1

> **Old release, old name.** This version was published as "MKVToolNix for Android". That name was wrong: the app is independent and is not the official MKVToolNix app. The app is now called **MKV Forge**. Newer versions have the app ID `org.mkvforge.mobile` and install as a new app. The latest release is at https://github.com/AnantoArafin/mkvforge-android/releases/latest

Maintenance release. Fixes the native engine check on Android.

## Changelog

- Native tools now start through `/system/bin/linker64`. If that fails, the app tries a direct start.
- The engine check now shows the real error text when a tool does not start. Before, it showed only a generic message.
- The Check button now refreshes the engine status.
- Includes all needed support libraries in the APK. File names use plain `.so` names so Android extracts them on install.

## Notes

- Architecture: arm64-v8a only.
- Install over v1.0.0 to keep your data.
