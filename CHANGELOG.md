# Changelog

## v1.0.3 — Fix the Qt6 library name and add a copy button

- Fixed the real cause of `cannot find "libQt6Core.so"`:
  - The library file is named `libQt6Core.so`, but its internal library name (SONAME) was still `libQt6Core.so.6`. The tools need the Qt_6 version symbols from `libQt6Core.so`, so the linker rejected the library.
  - The internal library name now matches the file name for all 9 libraries that had a version suffix (`libQt6Core.so`, `libcrypto.so`, `libdvdread.so`, `libglib-2.0.so`, `libicudata.so`, `libicui18n.so`, `libicuuc.so`, `libz.so`, `libzstd.so`).
- Added a **Copy error message** button under the engine error in Settings. It copies the full error text to the clipboard.
- The engine error text is no longer cut off at 160 characters.
- The version text in Settings now reads the real app version.

## v1.0.2 — Native tools load their libraries

- Fixed the main native engine error: `cannot find "libQt6Core.so"`.
  - The bundled libraries used the run path `$ORIGIN`. Android's linker only accepts `${ORIGIN}`, so it did not find the library files next to each tool.
  - All 29 bundled libraries now use `${ORIGIN}`. Each tool and library finds its dependencies in the same folder.
- The engine strip on the Home screen is now a button. Tap it to check the engine again. It also shows more of the error text.

## v1.0.0 — Initial release

First public build of MKVToolNix for Android.

- Jetpack Compose UI with a Material 3 Expressive look.
- Four tools with native binaries bundled for `arm64-v8a`:
  - Mux (`mkvmerge`)
  - Inspect (`mkvinfo`)
  - Extract (`mkvextract`)
  - Edit headers and chapters (`mkvpropedit`)
- Background jobs with progress and notifications.
- Native engine status check on the Home screen.

## v1.0.1 — Native engine fix

- Native tools now start through `/system/bin/linker64`. If that fails, the app tries a direct start.
- The engine check now shows the real error text when a tool does not start. Before, it showed only a generic message.
- The Check button now refreshes the engine status.
- Includes all needed support libraries in the APK. File names use plain `.so` names so Android extracts them on install.
