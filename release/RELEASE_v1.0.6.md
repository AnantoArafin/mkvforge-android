# MKV Forge (old name: MKVToolNix for Android) v1.0.6

> **Old release, old name.** This version was published as "MKVToolNix for Android". That name was wrong: the app is independent and is not the official MKVToolNix app. The app is now called **MKV Forge**. Newer versions have the app ID `org.mkvforge.mobile` and install as a new app. The latest release is at https://github.com/AnantoArafin/mkvforge-android/releases/latest

Smoothness and speed pass. This release makes the app faster and lighter on memory, so it runs smoother on older phones. All tools and features stay the same.

## What changed

- **Faster start-up check.** The four native tools now report their versions at the same time instead of one by one.
- **Faster file import.** The app reads the file name and size in one query instead of three. It also skips the extra `mkvmerge -i` process when a file has no attachments.
- **Less work on the main thread.** File name lookup now runs on a background thread, so the screen does not stall during import.
- **Faster output reading.** Native tool output is read in blocks instead of one character at a time. Progress lines use pre-built parsers, which lowers CPU use during long jobs.
- **Lower memory use.** The app keeps the compact identification JSON instead of building a second pretty-printed copy.
- **Smoother screens.** State classes are marked stable, each screen only listens to its own state, and job progress updates no longer redraw the whole app. The command preview, extraction plan and validation result are cached and only rebuilt when their input changes.
- **The log recorder stops on time.** After the 60-second window, logging switches off fully and costs no CPU.

## Install

Download `MKVToolNix-arm64-v8a-v1.0.6.apk` and install it on an arm64 Android phone (Android 9 or newer).
