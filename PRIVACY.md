# Privacy

MKV Forge has no analytics, no ads and no tracking. It collects no personal data.

## What is stored on the device

- App settings (theme, output folder, notification preferences).
- Temporary job files in app-private storage, deleted when the job ends. The app opens picked files from their own folder and does not copy them. A new file is written only when you export, into the folder you choose.
- The downloaded update APK, in the app cache folder, until it is installed or the cache is cleared.
- Job history and recent files (local only).

Nothing is uploaded.

## Network use

The app holds the `INTERNET` permission for three things only:

1. The app update checker reads the latest release of MKV Forge from the GitHub API. When you tap the update button, the app downloads the release APK from GitHub into its private cache folder and opens the Android installer. You can turn the check off in **Settings → Updates**. It sends no data about you or your files.
2. In **Developer mode**, the core update check reads the public tag list of the MKVToolNix project from the Codeberg API, the FFmpeg release list from ffmpeg.org, and the public MediaInfoLib tag list from the GitHub API. It sends no data about you or your files.
3. **Report issue** and the release page buttons open a GitHub web page in your browser.

## Permissions

- **File access.** The built-in file picker needs permission to read and write files on the device. On Android 11 and newer this is the "All files access" switch in Android settings. On Android 10 and older it is the storage permission. The app uses this only to show your files, read the files you pick and save output to the folder you choose. You must allow it to pick files. The app has no system-picker fallback and no cloud link import.
- **Install updates.** The built-in updater needs the "Install unknown apps" permission ("Allow from this source") to open the Android installer for its own update APK. It installs only the MKV Forge update that you tap **Update** to download. Android checks that the signature matches the installed app before it installs an update.

## What is never sent

Your files, file names, device identifiers and usage data are never sent. All mux, inspect, extract, edit and convert work happens on the device and needs no network.