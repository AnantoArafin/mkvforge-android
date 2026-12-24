# Privacy

MKV Forge has no analytics, no ads and no tracking. It collects no personal data.

## What is stored on the device

- App settings (theme, output folder, notification preferences).
- Staged copies of files you pick, in app-private storage.
- Job history and recent files (local only).

Nothing is uploaded.

## Network use

The app holds the `INTERNET` permission for three things only:

1. The app update checker reads the latest release of MKV Forge from the GitHub API. You can turn it off in **Settings → Updates**. It sends no data about you or your files.
2. In **Developer mode**, the core update check reads the public tag list of the MKVToolNix project from the Codeberg API and the FFmpeg release list from ffmpeg.org. It sends no data about you or your files.
3. **Report issue** and the release page buttons open a GitHub web page in your browser.

## Permissions

- **File access.** The built-in file picker needs permission to read and write files on the device. On Android 11 and newer this is the "All files access" switch in Android settings. On Android 10 and older it is the storage permission. The app uses this only to show your files, read the files you pick and save output to the folder you choose. If you do not allow it, you can still pick files with the Android system picker from the same screen.

## What is never sent

Your files, file names, device identifiers and usage data are never sent. All mux, inspect, extract, edit and convert work happens on the device and needs no network.