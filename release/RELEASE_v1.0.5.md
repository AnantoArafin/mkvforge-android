# MKV Forge (old name: MKVToolNix for Android) v1.0.5

> **Old release, old name.** This version was published as "MKVToolNix for Android". That name was wrong: the app is independent and is not the official MKVToolNix app. The app is now called **MKV Forge**. Newer versions have the app ID `org.mkvforge.mobile` and install as a new app. The latest release is at https://github.com/AnantoArafin/mkvforge-android/releases/latest

Adds an in-app bug report log recorder and shares one import across all single-file tabs.

## Changelog

- Added an in-app **Bug report log** recorder in Settings.
  - Tap **Start 60-second recording** to record app activity for one minute.
  - The log includes device details, tool commands, native tool output, job results, imports and messages.
  - You can stop the recording early.
  - After the recording, tap **Copy log text** to copy the log as text, or **Save as TXT file** to save it as a `.txt` file.
- One file import now fills **Inspect**, **Extract** and **Edit** together. After you import a file in one of these tabs, the other two tabs are ready to use it. You do not need to import it again.

## Notes

- Architecture: arm64-v8a only.
- Install over an older version to keep your data.
- To report a bug: open Settings, scroll to Bug report log, tap **Start 60-second recording**, repeat the problem, then copy the log text or save it as a TXT file.
