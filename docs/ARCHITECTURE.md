# Architecture

## Overview

```mermaid
flowchart TD
    A[User picks files] --> B[Stage to app-private storage]
    B --> C{Matroska?}
    C -- yes --> D[Run MKVToolNix tools]
    C -- no --> E[FFmpeg stream copy to MKV]
    E --> D
    D --> F[Write output to temp folder]
    F --> G[Copy to chosen output folder]
    G --> H[Show result window]
```

## Native tools

MKV Forge runs `mkvmerge`, `mkvinfo`, `mkvextract` and `mkvpropedit` from MKVToolNix 104.0. The binaries ship as `lib*.so` files in `app/src/main/jniLibs/arm64-v8a/`. RUNPATH is set to `${ORIGIN}` so each tool finds its libraries in the same folder.

## Staging

Android Storage Access Framework content is copied to app-private staging storage because the native tools need real file paths. Outputs go to a temp folder and are copied to the folder you choose (or straight to the default folder when that setting is on).

## Job service

One job runs at a time in a foreground `JobService` with a partial wake lock, so jobs keep running with the screen off. The UI observes the job state.

## FFmpeg flow

- Import: non-Matroska files get a Matroska working copy made with FFmpeg stream copy before Lab, Inspect or Extract use them.
- Export: for MP4, MOV, MPEG-TS, M4A, AVI, FLV and Ogg, mkvmerge first writes a Matroska file and FFmpeg then moves the streams into the new container. Video and audio are copied, never re-encoded.

## UI

The UI uses Jetpack Compose with Material 3. The tab bar becomes a side rail on wide screens.