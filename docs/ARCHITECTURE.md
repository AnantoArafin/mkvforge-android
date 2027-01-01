# Architecture

## Overview

```mermaid
flowchart TD
    A[User picks files] --> B[Use the original file path]
    B --> C{Export format}
    C -- Matroska --> D[mkvmerge writes to the chosen folder]
    C -- other format, no edits --> E[FFmpeg writes to the chosen folder]
    C -- other format, with edits --> F[mkvmerge writes a temp MKV, FFmpeg converts to the chosen folder]
    D --> G[Show result window]
    E --> G
    F --> G
```

## Native tools

MKV Forge runs `mkvmerge`, `mkvinfo`, `mkvextract` and `mkvpropedit` from MKVToolNix 104.0. The binaries ship as `lib*.so` files in `app/src/main/jniLibs/arm64-v8a/`. RUNPATH is set to `${ORIGIN}` so each tool finds its libraries in the same folder.

## Input files and staging

The bundled native tools need real file paths. The built-in file picker requires "All files access", so every picked file has a real path. The app opens a file from its own folder and never copies it. It has no route for cloud links such as Google Drive. All inputs open directly, including MP4, MOV, AVI and TS, because mkvmerge reads them where they are. No working copy is made at import. Only old staging copies from earlier app versions are removed from `filesDir/staging` at app start. When the user exports, the new file is written directly into the chosen folder with a unique name (for example `movie (1).mkv`). Existing files are never replaced. Output folder values are plain folder paths; old `content://` tree values from earlier versions are ignored.

## Job service

One job runs at a time in a foreground `JobService` with a partial wake lock, so jobs keep running with the screen off. The UI observes the job state.

## FFmpeg flow

- Import: no conversion. mkvmerge reads all supported containers directly.
- Export to MP4, MOV, MPEG-TS, M4A, AVI, FLV or Ogg: streams are copied, never re-encoded. Only text subtitles may change to `mov_text` for MP4 and MOV.
- With no edits, FFmpeg reads the loaded source file and writes the output directly into the chosen folder. No temporary file is made.
- With edits, mkvmerge applies them to a temporary Matroska file in the app cache. FFmpeg converts that file into the chosen folder. The temporary file is deleted at the end of the job.

## UI

The UI uses Jetpack Compose with Material 3. The tab bar becomes a side rail on wide screens.