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

## What is never sent

Your files, file names, device identifiers and usage data are never sent. All mux, inspect, extract, edit and convert work happens on the device and needs no network.