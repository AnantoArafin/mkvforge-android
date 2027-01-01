# Changelog

## v2.3.16 — Direct file access and direct export

### Changed
- **No file copies on import.** The app opens picked files from their own folder and never copies them. "All files access" is now required. The system file picker fallback and cloud link import are removed.
- **Direct export.** Outputs are written straight into the chosen folder with a new name when that name already exists (for example `movie (1).mkv`). A cancel or failure deletes partial outputs. Existing files are never replaced.
- **Direct format change.** With no edits, FFmpeg reads the loaded file directly into the chosen folder. No temporary file is made. With edits, mkvmerge writes a temporary Matroska file in the app cache, and the file is deleted when the job ends.
- **Faster non-Matroska handling.** MP4, MOV, AVI and TS files open directly in Inspect and Lab. mkvmerge reads them where they are.
- **Extract needs Matroska.** Extract works on Matroska files only. Other files show a note to mux them to Matroska first.
- **Old temporary files.** Private copies left in staging by earlier versions are removed at app start. A killed job's cache folder is also removed at the next start.
- **Simpler job runner.** Removed the old content tree output path, staging copy code and unused helpers. Job file tokens and the direct-FFmpeg check are simpler.

## v2.3.15 — Append files and track timing

### Added
- **Append files.** The Lab Tracks tab has a new Append files card when two or more files are loaded. Tick a file to join it to the file before it. The first file of a group sets the output tracks. The card has an Auto, File and Track append mode picker. Files are joined with the mkvmerge `+` operator, and appended files show an "appended" note in the Input files list.
- **Track timing.** Tap a track on the Lab Metadata tab to set:
  - Delay in milliseconds and an optional stretch ratio (`o/p`) for `--sync`. A negative delay moves the track earlier.
  - Default duration with a unit picker (fps, ms, us, ns, s) for `--default-duration`.
  - Fix bitstream timing for video tracks for `--fix-bitstream-timing-information`.
  - A timestamps file for `--timestamps`, picked with the built-in file picker.
- **Timing checks.** The Output tab shows an error when a delay is not a whole number, or a stretch or default duration is not a positive number or fraction.

### Changed
- **Track counts.** Track counts and format checks now use the first file of each append group, because appended files add no output tracks.

## v2.3.14 — 9:16 screen layout fix

### Fixed
- **Narrow 9:16 screens.** Screen side padding is smaller on narrow phones (less than 380 dp wide), so text has more room.
- **Text in buttons.** Buttons now grow in height when the text wraps. Labels are no longer cut off.
- **Paired buttons.** Paired buttons use less side padding, so their labels fit on one line.
- **Home summary tiles.** The Home summary tiles are smaller and use less space.

## v2.3.13 — Performance improvements

### Changed
- **Faster import.** Import progress now updates in 1% steps instead of every copied chunk. Large files no longer freeze the screen.
- **Lighter job log.** The live log keeps only the newest lines and updates only when new output arrives. The log panel now draws only the lines on screen, so long logs scroll smoothly.
- **Quieter notifications.** The running-job notification updates at most twice per second.
- **Less background work.** The command preview is built only when the Output tab is open. The tip card does not auto-scroll in Lite mode. Error checking uses one pattern instead of a list.

## v2.3.12 — MediaInfo reading fix and app-update check hardening

### Fixed
- **MediaInfo reading.** Inspect now uses the MediaInfo library's Text output directly, with a file-descriptor fallback. Files that previously showed "MediaInfo could not read this file" now show full details on supported devices.
- **App update check.** The update check now prefers the GitHub release redirect page and falls back to the API, avoiding HTTP 403 rate-limit errors.

## v2.3.11 — Code simplification, stable FFmpeg check, tip card polish

### Changed
- **Code simplification.** The file-saving loop in the job runner is now a separate helper. Command builders now return raw paths; preview formatting applies display names separately.
- **FFmpeg update check.** Pre-release FFmpeg tags (such as n9.2-dev) are ignored, so the app no longer reports a false update.
- **Tip card.** The tip card dots now sit at the top right and are smaller.

## v2.3.10 — MediaInfo availability and core update check fix

### Fixed
- **MediaInfo availability.** MediaInfo no longer shows as unavailable on devices where the native library loads. The library version is now read correctly.
- **Core update check.** The core-packages update check no longer times out on slow networks, and FFmpeg/MediaInfo tag versions are parsed correctly.
- **Inspect details.** The Inspect banner now distinguishes a file MediaInfo could not read from a device without MediaInfo.

## v2.3.9 — Selectable app-update installers

### Added
- **Installer choice.** App updates can now use the system installer, a chosen installed third-party installer, Shizuku, or Dhizuku. The preferred installer is saved and shown in Settings.
- **File provider.** Update APKs are shared with external installers through a FileProvider.

### Changed
- **Settings screenshots.** Regenerated the in-app screenshots to match the current UI.

## v2.3.8 — Tip carousel and Inspect crash fix

### Fixed
- **Inspect crash.** MediaInfo no longer closes a file descriptor owned by Android, which caused a native SIGABRT when loading a file on Inspect.
- **Crash log size.** Crash logs are capped at 64 KB and cleaned of control characters, so they load faster.

### Changed
- **Tip card.** Tips now scroll automatically and manually, with dots showing progress.

## v2.3.7 — Engine card and crash log polish

### Changed
- **Engine card.** The whole card is now one button that refreshes the engine. Package rows share one height and spacing. The header is larger and bold. Status text now reads `vX.Y.Z - Ready`.
- **Crash log loading.** The crash log now loads on a background thread, so startup stays responsive. Native signal crashes are also recovered.

## v2.3.6 — Crash log capture on next launch

### Fixed
- **Crash log on next launch.** A crash while loading a file on the Inspect tab is now saved, including native crashes that never reach the Java handler, so the crash popup shows it on the next start.
- **Inspect error handling.** `inspectUri` now catches all throwables, saves the crash report with context, and shows the error instead of leaving no log.
- **Crash log writes.** Crash log files are now flushed and synced to disk before rename, so a sudden process death does not lose the log.
- **No repeat reports.** After a crash log is shown and closed, the same system crash is not reported again.

## v2.3.5 — MediaInfo checks the Android library

### Changed
- **MediaInfo updater uses the Android library repo.** It now checks the marlboro-advance Android library instead of the upstream C++ repo, so it only reports versions that have an Android library.

## v2.3.4 — Faster core update checks

### Changed
- **Faster FFmpeg check.** FFmpeg now uses the GitHub tags API instead of downloading and scanning the full releases page.
- **Shorter timeouts.** All core update network calls now time out after 2 seconds.

## v2.3.3 — Keep MediaInfo in the core updater

### Changed
- **Core updater keeps MediaInfo.** The MediaInfo network check is back, so you can see if a newer MediaInfo library is available.
- **MediaInfo installed version.** The bundled MediaInfo library is 22.05 from AAR 1.0.2. The updater compares it with the latest MediaInfoLib release.

## v2.3.2 — Inspect crash fix, Home card layout, faster core checks

### Changed
- **Home engine card.** The card now has "Core packages" and "Status" column headers, so package names and their version and ready status line up.
- **Core update checks.** The MediaInfo network check is removed from the core updater; MediaInfo is shown in the engine card and updates with the app. Network timeouts are shorter.

### Fixed
- **Inspect crash.** MediaInfo no longer calls Inform when the file could not be opened, which avoids a native crash.
- **MediaInfo availability.** The MediaInfo version text and Home status use the bundled library version.

## v2.3.1 — Home engine card, faster core checks and MediaInfo fixes

### Changed
- **Home engine card.** The engine card no longer shows the ABI text. It now has a "Core packages & status" header and lists MKV Tools, FFmpeg and MediaInfo with their version and ready or not ready status.
- **Faster core update checks.** The three core update checks now run at the same time, with shorter network timeouts.
- **MediaInfo update check.** The MediaInfo check now uses the GitHub release redirect first and falls back to the tags API.

### Fixed
- **MediaInfo version.** The bundled MediaInfo version now matches MediaInfoLib 22.05 inside AAR 1.0.2.
- **MediaInfo read path.** Inspect now opens the file by path first and falls back to a file descriptor when that fails, so MediaInfo is not shown as unavailable.

## v2.3.0 — MediaInfo fix, Home rework and bug recorder

### Added
- **Three rows in the Home status card.** The card now shows MKV Tools, FFmpeg and MediaInfo. The output folder row is gone from Home.
- **Tip is the last card.** The daily tip now sits at the bottom of Home, after the recent files.
- **Stress test covers more.** FFmpeg and MediaInfo are now part of the stress test, so a failed library shows up there.
- **Bug record captures errors.** The in-app bug record now keeps error messages even when recording is not active.

### Changed
- **MediaInfo library version.** The bundled MediaInfo version is now 25.09, matching the library inside the app. The update checker compares against this version.
- **Home is simpler.** The about note at the bottom of Home is gone.
- **MediaInfo text read.** Inspect tries more text views when the default one is empty, so more files show full details.

### Fixed
- **MediaInfo availability.** Fixed the bundled version mismatch and improved the read path so MediaInfo shows on Inspect.

## v2.2.0 — Output tab, Storage settings and a fuller Home

### Added
- **Output tab in Lab.** The Output settings are a tab now, next to Extract. The tab shows the output name, format, split, destination, command preview and the rename button. Tap the bottom Output card to open the **Rename output** window, which also lets you change the output folder.
- **Save log to a file.** Every log view now has a **Save log** button. Pick a folder in the built-in picker and the app writes the log file there directly.
- **Storage section in Settings.** The old General section is now **Storage**. It shows how much space the app uses: staged files, cache, other app data and the total. It has **Clear staged files** and **Clear cache** buttons, plus the output folder card. Cache clear is blocked while a job runs.
- **MediaInfo in engine checks.** Settings → Engine shows the MediaInfo library version. Developer mode also checks the latest MediaInfoLib release. Home has a compact status card with the engine state, MediaInfo state and the current output folder.
- **Tip card on Home.** A short tip card sits above the recent files. The tip changes each day.

### Changed
- **Home recent files show one file.** The list sits at the bottom of Home, below the other cards. A **Show all N files** button opens the rest.
- **Smaller toast gap.** The toast now sits closer to the bottom tab bar.
- **Auto format uses the name only.** A typed file extension in the output name no longer changes the format while the format is on Auto. The extension picks the format only when you rename the output.
- **More room on portrait screens.** The app frame has no side spacing and square corners in portrait. Landscape keeps the 6 dp frame and rounded corners.
- **Copied link is shown.** Long-press on the GitHub link shows a toast and the About card shows the exact link. Tap the link to copy it again.
- **About lists MediaInfo.** The bundled core line in About now includes the MediaInfo version.

### Fixed
- **Inspect MediaInfo read.** Inspect now calls the MediaInfo library directly, with a text-view fallback for newer library versions. Files that showed no MediaInfo details before now show the full report. The app log records the MediaInfo result.
- **Removing a Lab file clears its traces.** Removing a file from the Lab also clears it from Inspect, recent files and temporary files.

## v2.1.6 — MediaInfo Inspect, temporary files and a compact Lab

### Added
- **Inspect with the full MediaInfo library.** Inspect now reads each file with MediaInfo, the library behind the MediaInfo app. The tabs follow the MediaInfo sections: **General**, **Video**, **Audio**, **Text** (subtitle tracks), **Menu** (chapters) and **Element tree**. Each section shows the same field names and value formats as MediaInfo, for example "Format profile", "1 920 pixels" or "1 h 2 min". Attachments are listed under **Menu**, because MediaInfo does not list them. If MediaInfo cannot start on a device, a warning shows and the mkvmerge details are used instead.
- **Output rename button.** A pencil button on the bottom Output card opens a small **Rename output** window. Change the file name and the extension. The extension also picks the output format.
- **Live job log.** A running job shows a live log window with progress, **Copy log**, **Hide log** and **Cancel job**. The **Log** button on the running banner opens it again.

### Changed
- **Output is a bottom sheet.** The Output tab is gone. Tap the bottom Output card to open an **Output settings** sheet with the output name, format, split, destination and command preview.
- **Compact Metadata tab.** Each track is one short row with its name, codec and language. Tap a row to edit the name and language. **Extra mkvmerge arguments** starts folded. The tab needs much less scrolling.
- **Temporary working files.** The private file copies act as temporary files now. They are deleted when a job is saved, when the session ends, and at the next app start when no job runs. Failed or cancelled jobs keep their files. The output name, format, split and destination stay.
- **Extract uses the Lab files.** The Extract tab shows the files loaded in Lab. With two or more files, chips at the top pick the source. The separate Extract file picker is gone.
- **Inspect opens the Lab file.** When Inspect has no file yet, it shows the first ready Lab file by itself.
- **File picker starts in the last import folder.** The built-in picker opens where you picked the last file.
- **Roomier edges.** Screen side padding is a little wider and page headers have more space above the title.
- **App size.** The release APK grows from 32.3 MB to 35.7 MB (about 3.4 MB) because the arm64 MediaInfo files are inside it.
- **Licenses.** NOTICE.md now lists the MediaInfo library (BSD-2-Clause) and its wrapper.

## v2.1.5 — Built-in app updater

### Added
- **Built-in app updater.** When a new version is found in **Settings → Updates**, the **Update to vX.Y.Z** button downloads the release APK in the app and opens the Android installer. A progress bar shows the download.
- **Permission first.** If "Install unknown apps" is off, the app opens the Android setting for it. When you come back with the switch on, the download starts by itself.
- **Saved update file.** The downloaded APK stays in the app cache folder. If the install is cancelled or the app restarts, the button becomes **Install vX.Y.Z** and the app does not download the file again. Old update files are removed, and the cached file is deleted after a successful install or when the cache is cleared.
- **Update file checks.** Before the installer opens, the app checks the file size and the SHA-256 checksum from GitHub. It also checks that the file is MKV Forge and has the release version. The **Open the release page** button stays as a fallback.

### Privacy
- **PRIVACY.md and NOTICE.md** now list the update APK download and the "Install unknown apps" permission.

## v2.1.4 — Built-in file picker and FFmpeg 9.1

### Added
- **Built-in file picker.** Every file and folder button in the app now opens the app's own file manager instead of the Android picker. It opens on Internal storage and lists other storage such as an SD card. Folders come first, and each file shows its size and date. Go up a folder with the arrow button, or back to the storage list with the storage button. You can pick one file, mark several files, or choose the current folder as the output folder.
- **File access screen.** On the first use, the picker asks for file access with an **Allow access** button. On Android 11 and newer this opens the "All files access" switch. On Android 10 and older it asks for the storage permission. The screen also has an **Open system file picker instead** button, so you can always pick files without this permission.

### Changed
- **Output folder can be a plain folder path.** When you choose a folder in the built-in picker, the app saves output there directly. If a file with the same name already exists, the app adds " (1)", " (2)" and so on, so it never overwrites a file. A folder chosen earlier with the system picker still works.
- **FFmpeg updated to 9.1.** The bundled FFmpeg used for container conversion and non-Matroska imports is now version 9.1 (LGPL-2.1-or-later), the latest stable release. It still copies video and audio without re-encoding.

### Privacy
- **PRIVACY.md** now lists the file access permission and what the app uses it for.

## v2.1.3 — Crash popup and a Settings crash fix

### Added
- **Crash log popup.** When the app crashes, it saves the error details to a private file. On the next start, a popup opens with the crash log, the app version, the device and the Android version. Copy the log or save it as a TXT file to report the problem. The popup has **Copy log**, **Save as TXT** and **Close** buttons.

### Fixed
- **Settings crash after opening About.** Opening another section while About was open could close the app. Settings now uses a plain scroll layout, so switching sections no longer hits the crash.

## v2.1.2 — A working FFmpeg, FFmpeg update checks and a real drag

### Changed
- **About: the owner picture is inside the app.** It shows at once, with no network request. Tap the picture or the name to open the owner page.
- **Core update check includes FFmpeg.** In developer mode the check now reads MKVToolNix and FFmpeg. Each one shows its latest version, a note when a newer release exists, and a button to its release page.
- **Track drag follows the finger.** The dragged track moves with the drag, one row at a time, and stops at the top and the bottom of the list.
- **Default and Forced boxes sit outside the track rows.** The tracks share one card with a **D** and an **F** column and a short legend, so the two flags are easy to compare down the list.
- **Inspect and Extract keep the last file.** If Android closes the app in the background, the app opens the last file again instead of asking for a new import.

### Fixed
- **FFmpeg could not start on Android 15.** The bundled FFmpeg is now a position-independent file that links the system C library. Android can run it again, so container conversion and non-Matroska imports work.

## v2.1.1 — Tighter Lab, cleaner Inspect and a fixed FFmpeg

### Changed
- **Lab input files card.** The imported files and the add options sit in one card. The card shows a file count, starts folded after the first import, folds again when a new file lands, and **Add** opens a small menu with **Add one file** and **Add many files**. The Lab sub-tabs are now under this card.
- **Inspect is flatter.** The big file card is gone and a plain line shows the file name, container, title, tracks, duration and size. The track mix with the Other count moved to the top, and the duplicate stat rows are gone.
- **Settings starts on About.** Only the About section is open. The engine, output and theme pills at the top are gone.
- **Home recent files show three.** A **Show all** button opens the rest, and a **Clear all** button empties the list. Staged files are kept.
- **The bottom tab bar is smaller.** Lower padding and smaller icons.
- **Smoother track drag.** Rows glide to their new place, and the dragged row lifts with a small scale and shadow.

### Fixed
- **FFmpeg could not start.** The bundled FFmpeg is a static file. Android often installs it without the execute bit, and the system linker cannot run a static file. The app now sets the execute bit and runs the file itself first. The Engine list shows FFmpeg again, with the real error text when it still fails.

## v2.1.0 — Revamped tabs and a clearer Home

### Changed
- **Home is a compact dashboard.** One action card starts a job or opens the Lab workspace and shows the file, track and output counts. A quiet strip shows the native engine, and the recent files list shows what you opened last. The large hero, the steps strip and the quick-tool cards are gone.
- **Lab asks how to import first.** Before a file is added, the Lab shows two clear choices: import one file or import multiple files. The sub-tabs and the output dock appear only after a file is imported.
- **Tracks are one compact row each.** A keep box, the track type, the codec, a drag handle, and small Default and Forced boxes sit on the same row. Track names and languages moved to the Metadata tab.
- **Metadata is grouped by track type.** Video, audio, subtitle and other tracks each get their own section.
- **Settings sections open one at a time.** The old tab pills are replaced by a vertical list. A status strip shows the engine, the output folder and the theme.
- **Inspect shows more before you pick a file.** The empty state explains what the inspector shows and lists the supported formats. A loaded file shows counts for video, audio and subtitle tracks.
- **Smaller page titles** on every tab, with a tighter layout.
- **Build:** Android Gradle Plugin 9 and Gradle 9.9. The Kotlin Android plugin is gone because AGP 9 compiles Kotlin itself.

### Fixed
- **Lab output dock:** the Start job button no longer sits on the screen before any file is imported.
- **Track flags:** the Default and Forced boxes now report their checked state to screen readers.

## v2.0.2 — Documentation and notice updates

### Added
- Community files: SECURITY.md, CONTRIBUTING.md, CODE_OF_CONDUCT.md, issue templates, PR template, CODEOWNERS, dependabot.yml, .editorconfig, .gitattributes.
- Documentation: BUILDING.md, ARCHITECTURE.md, RELEASING.md, FAQ.md, PRIVACY.md.

### Changed
- README.md is now a short user-facing page. Build, architecture and release details moved to docs/.
- NOTICE.md: added libffmpeg.so row to the bundled-files table; added FFmpeg copyright holder.
- LICENSE is now the unmodified GPL-2.0 text. The custom header moved to NOTICE.md.
- Wording: MKV Forge is an independent app. It runs the MKVToolNix command line tools and is not affiliated with or endorsed by the MKVToolNix project.

### Fixed
- Count of files in jniLibs verified as 30.

## v2.0.1 — Small fixes

- **About: the owner row is back.** The name, the GitHub picture and the link to the owner page sit at the top of About again.
- **Report issue:** a long press on the button copies the repository link. A normal tap still opens the Issues page.
- **FFmpeg:** the engine check tried only the system linker first. A static FFmpeg can refuse the linker, so the check now also runs the file itself. The FFmpeg line shows its version again, and says "Not available on this device" when both ways fail.
- **App updates:** when the GitHub API answers with HTTP 403 (rate limit), the check now reads the latest release from the release page redirect. The check no longer fails in this case.

## v2.0.0 — New Lab workspace, four tabs and FFmpeg conversion

- **New four-tab layout: Home, Lab, Inspect and Settings.**
  - The old Mux, Edit and Extract tabs are now one **Lab** workspace with its own sub-tabs.
  - Settings is a full tab now. The gear button on other tabs is gone.
- **Lab: mux, edit and extract in one place.**
  - Sub-tabs: **Tracks**, **Metadata**, **Chapters & extras**, **Output** and **Extract**.
  - **Tracks**: an input-files card to add or remove files, tick boxes to keep or drop each track, and a drag handle to change the output track order. **All** and **None** buttons select or clear all tracks at once, and each file has its own controls too.
  - Track name, language, default and forced flags are edited right on the track card.
  - **Metadata**: segment title, keep-from-source toggles, global tags file and extra mkvmerge arguments.
  - **Chapters & extras**: edit the chapter list (titles and times), pick a chapter file, and add or remove attachments.
  - **Output**: output name, container format, split and destination, with a live command preview.
  - **Extract**: the old Extract screen now lives in the Lab. The Inspect tab also has an **Extract** shortcut.
- **Output format follows MKVToolNix rules.**
  - **Auto** is the default. It picks **MKV** when a video track is kept, **MKA** when only audio is kept, and **MKS** when only subtitles remain.
  - You can also pick WebM, MKA, MKS, MK3D, or MP4, MOV, MPEG-TS, M4A, AVI, FLV and Ogg. Typing an extension like `.mp4` in the output name also picks that format.
- **Bundled light FFmpeg 7.1 (LGPL-2.1-or-later).**
  - Import a non-Matroska file (MP4, MOV, AVI, TS and more): FFmpeg makes a Matroska working copy first, then Lab, Inspect and Extract work on it.
  - Export to MP4, MOV, MPEG-TS, M4A, AVI, FLV or Ogg: mkvmerge writes a Matroska file, then FFmpeg moves the streams into the new container. Video and audio are copied, never re-encoded. Text subtitles are converted to mov_text for MP4 and MOV.
  - The FFmpeg build has no video or audio encoders, so it stays small (about 4 MB). Its build script is `scripts/build-ffmpeg.sh`, and its source is part of the source bundle.
- **Inspect reorganized by category.**
  - New sub-tabs: **General**, **Video**, **Audio**, **Subtitles**, **Chapters & extras** and **Element tree**.
  - Each track of a type is shown as its own card, so files with many tracks stay readable. Chapters and attachments share one tab.
  - **Use in Lab** replaces the old Edit header button.
- **Settings rebuilt with sub-tabs: Appearance, General, Notifications, Updates, Engine and About.**
  - **Appearance**: theme mode, **Material You** colors (Android 12+), six colour palettes, and **Lite mode**.
  - **Lite mode** turns off the background glow, gradient hero, colour fades and screen slide animations for a lighter load.
  - **General**: a **Use this folder as default** switch with the output folder row right below it. When it is on, exports save straight there and skip the folder question.
  - **Notifications**: a push notification switch. If Android has notifications blocked, the switch opens Android's notification settings. It also has a **Disable battery optimization** button for long jobs with the screen off.
  - **Updates**: a built-in app update checker. It reads the latest GitHub release of MKV Forge, shows if a new version exists, and opens the release page. You can also turn off the check at start.
  - **About**: cleaned up and matched to the repo. **Report issue** opens the GitHub Issues page, and **Licenses** sits next to it in the same row.
- **Job result window.**
  - When a job finishes, a full window opens inside the app. It shows success or failure, the time it took, the saved files, and the full log.
  - Failed jobs show the log in red. You can copy the log or save it as a `.txt` file.
- **System notifications without an app-made prompt.**
  - The old first-launch **Allow notifications** dialog is gone. The app asks Android directly when a job needs permission.
  - A finished, failed or cancelled job posts a high-priority system notification that pops up by itself.
- **Screen-off jobs.**
  - Jobs now hold a partial wake lock while they run, together with the foreground service, so they keep going when the screen is off.
- **Tablets and landscape.**
  - On wide screens the tab bar becomes a side rail, and the content is centred with a maximum width.
- **App frame.**
  - The whole app now has a small padding and rounded screen corners.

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
- Added a clear notice in the app: the app is built with AI tools. The project owner provides the ideas, direction and bug reports.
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
