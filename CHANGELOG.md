# Changelog

## v1.0.12 — License and source fixes

- Corrected the license notices.
  - The release notes no longer say the combined APK is GPL-3.0-or-later. The APK is now described as separately licensed parts.
  - The app code is GPL-2.0-or-later. It is distributed under GPL-3.0-or-later terms because of the linked Apache-2.0 libraries.
  - The bundled MKVToolNix tools are separate programs under GPL-2.0.
- Added the copyright holders of the app and the bundled libraries to `NOTICE.md`.
- Added the Qt third-party attribution pointer and the Qt trademark notice to `NOTICE.md`.
- The source bundle now includes the upstream source of every bundled GPL and LGPL library.
  - `scripts/library-sources.txt` pins each tarball with its SHA-256 value, and the bundle step fails if a source is missing.
- Cleaned up the old releases.
  - Old release notes now say they are superseded.
  - The debug-signed APKs are removed from the old releases. The tags and notes stay.

## v1.0.11 — Bug fixes, notification prompt and the signed release pipeline

- Fixed the notification prompt so it shows on the first launch.
  - The app now shows the one-time **Allow notifications** question on the first launch after install or upgrade, on every Android version.
  - The "already shown" flag is saved only after you answer **Allow** or **Not now**. Nothing can save the flag before you see the dialog.
- Fixed the notification text in Developer mode. The warning under the core update checker now goes away or comes back at once when you change the notification permission, also when you change it in Android settings and return to the app.
- Fixed the spacing on the Inspect, Extract and Edit tabs. The title and the main card now have the same space below the top bar as Home and Mux.
- Added the Settings button to the top bar of every tab. You can open Settings from Home, Mux, Inspect, Extract and Edit.

- Every source file now carries an `SPDX-License-Identifier: GPL-2.0-or-later` header and the copyright line.
- Added `LICENSES/` with the full text of every license used by the app and the bundled libraries: GPL-2.0, GPL-3.0, LGPL-2.1, LGPL-3.0, Apache-2.0, BSD-2-Clause, BSD-3-Clause, BSL-1.0, MIT, Zlib, Unicode-3.0 and the LLVM exception.
- The app now shows each license text under **Settings → About → Licenses**.
- `NOTICE.md` now lists all 30 bundled native files with their exact Termux package, version, license and upstream source. It also states that the combined APK is distributed under GPL-3.0-or-later terms.
- Added the source code offer and the steps to replace an LGPL library.
- Added a privacy statement to the README and to the About section: no analytics, no tracking, and only two network requests (the core update check and the owner profile picture).
- Added `scripts/make-source-bundle.sh`, which builds `MKVForge-source-<tag>.tar.gz` with the app source, the upstream MKVToolNix source, the pinned Termux recipes and a manifest with SHA-256 values.
- Added `.github/workflows/release.yml`. A `v*` tag now builds, signs, checks and publishes the APK, the source bundle and `SHA256SUMS`. The workflow has two jobs: an unsigned build job with no secrets, and a signing job that has the `release` environment secrets but does not check out the repository. A tag with a `-` in it becomes a pre-release.
- Gradle never signs a release build. `:app:assembleRelease` always writes an unsigned APK and reads no keystore and no environment variable, so local and CI builds never need a secret.
- The app now asks for notification permission on the first launch, with a short explanation and an **Allow** or **Not now** choice. The question is not asked again.
- Added `RELEASE_CHECKLIST.md` and `RELEASES_CLEANUP.md`.
- Added Qt third-party attribution pointer and a trademark notice to `NOTICE.md`. Removed a committed `.pyc` file.
- License audit fixes: the notice no longer says the whole APK is GPL-3.0-or-later. It now describes the APK as separately licensed parts. MKVToolNix is listed as GPL-2.0 (the project README says GPL v2; Debian lists GPL-2+). Added copyright holders of the bundled libraries, the Apache-2.0 app dependencies and an accurate source offer.
- Added `scripts/pin-library-sources.py` and `scripts/fetch-library-sources.sh`. The source bundle now includes the upstream source of every bundled GPL and LGPL library, checked against pinned SHA-256 values, and the bundle step fails if they are missing.

## v1.0.10 — New project name and clear license notices

- Renamed the project and the app to **MKV Forge**. The old name used the MKVToolNix name, which belongs to the upstream project.
  - The app label, About screen, notifications, log file name and GitHub repository use the new name.
  - The app ID changes from `org.mkvtoolnix.mobile` to `org.mkvforge.mobile`. The new version installs as a separate app and does not update version 1.0.9.
- Fixed the license and copyright notices.
  - The app code is now stated as GNU GPL v2 **or later**, which matches the GPL tools it runs.
  - `NOTICE.md` now names the correct upstream source, lists every bundled library with its license and source link, and lists the changes made to the binaries.
  - The app now shows the notices and the full GPL v2 text under **Settings → About → Licenses**.
  - The README now explains the source code offer that the GPL requires when the app ships GPL binaries.
- Removed the claim that the app is MKVToolNix. The app now says that it is independent and that MKVToolNix is the name of the upstream tools only.

## v1.0.9 — Developer mode, core update alerts and About section

- Added **Developer mode**.
  - To turn it on, open **Settings**, scroll to **About**, and tap the version text **7 times**. A hint shows how many taps are left after the third tap.
  - A new **Developer mode** card appears in Settings. Tap **Turn off** to leave developer mode.
- Added **core library update alerts** in Developer mode.
  - The app reads the latest MKVToolNix release tag from the official Codeberg repository and compares it with the bundled core version (104.0).
  - When a newer core release exists, the app posts a system notification. Tap the notification to open the release page.
  - The Developer mode card shows the bundled core version, the latest release, and the list of bundled core dependencies (tools and support libraries).
  - **Check for core updates** runs the check at once. The check also runs when the app opens in developer mode and when you turn developer mode on.
  - **Test notification** sends a test alert so you can check that notifications work on your phone. The app asks for notification permission when needed.
- Added an **About** section in Settings.
  - Shows the project owner's GitHub profile picture and name.
  - Shows the app version, engine version and interface details.
  - **GitHub repository** and **Owner profile** buttons open the links in your browser. Tap the profile picture to open the owner's profile too.
- Added the internet permission. The app uses it only for the core update check and the owner profile picture.

## v1.0.8 — Fix MKV detection for Extract and Edit

- Fixed a bug where a real Matroska (`.mkv`) file loaded fine in Inspect, but Extract and Edit said it was not a Matroska file.
  - The bundled `mkvmerge` 104 writes a newer JSON layout. In that layout the container type is a number (17 = Matroska) and the name is in a separate field. The app now reads both the number and the name.
  - The app also still reads the older text format.
- The file title now shows again in Inspect. The newer JSON layout stores it in a different field.
- Container details now show the readable name (for example "Matroska") instead of a number.

## v1.0.7 — Clear AI and unofficial notice

- Added a clear notice in the app: this is **not** the official MKVToolNix app and it is **not** connected to the MKVToolNix project.
- Added a clear notice in the app: the app is built with AI (vibe coded). The project owner provides the ideas, direction and bug reports.
- The notice appears on the Home screen and in Settings. It is also in `README.md` and `NOTICE.md`.

## v1.0.6 — Smoothness and speed pass

This release makes the app faster and lighter on memory, so it runs smoother on older phones. All tools and features stay the same.

- **Faster start-up check.** The four native tools now report their versions at the same time instead of one by one.
- **Faster file import.** The app reads the file name and size in one query instead of three. It also skips the extra `mkvmerge -i` process when a file has no attachments.
- **Less work on the main thread.** File name lookup now runs on a background thread, so the screen does not stall during import.
- **Faster output reading.** Native tool output is read in blocks instead of one character at a time. Progress lines use pre-built parsers, which lowers CPU use during long jobs.
- **Lower memory use.** The app keeps the compact identification JSON instead of building a second pretty-printed copy.
- **Smother screens.** State classes are marked stable, each screen only listens to its own state, and job progress updates no longer redraw the whole app. The command preview, extraction plan and validation result are cached and only rebuilt when their input changes.
- **The log recorder stops on time.** After the 60-second window, logging switches off fully and costs no CPU.

## v1.0.5 — Bug report log and one import for all tabs

- Added an in-app **Bug report log** recorder in Settings.
  - Tap **Start 60-second recording** to record app activity for one minute.
  - The log includes device details, tool commands, native tool output, job results, imports and messages.
  - You can stop the recording early.
  - After the recording, tap **Copy log text** to copy the log as text, or **Save as TXT file** to save it as a `.txt` file.
- One file import now fills **Inspect**, **Extract** and **Edit** together. After you import a file in one of these tabs, the other two tabs are ready to use it. You do not need to import it again.

## v1.0.4 — Stress test for the native engine

- Added a **Run stress test** button in Settings under Native engine. It runs on the phone and checks:
  - 3 rounds of repeated starts for all 4 tools (12 launches).
  - 3 rounds with all 4 tools started at the same time (12 launches).
  - A full engine probe after the load.
  - The error path for a missing input file.
  - Streamed output from `mkvmerge --help`.
  - Stop of a running tool.
- The stress test shows live progress and a pass or fail report for each check. A **Copy stress result** button copies the report to the clipboard.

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
