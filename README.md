# MKVToolNix for Android

> **Unofficial app.** This is not the official MKVToolNix app and it is not connected to the MKVToolNix project.
>
> **Made with AI (vibe coded).** The app is built with AI tools. The project owner provides the ideas, direction and bug reports.

An Android app that brings the MKVToolNix tools (`mkvmerge`, `mkvinfo`, `mkvextract`, `mkvpropedit`) to phones and tablets. It uses a Jetpack Compose UI with a Material 3 Expressive style: bold tonal colors, large rounded shapes, a heavy type scale, and animated screen transitions.

## Screens

- **Home** — engine check, quick actions, and recent files.
- **Mux** — add source files, choose tracks, edit per-track name, language, default and forced flags, add attachments, chapters, tags, input files, pick the container format (MKV, WebM, MKA, MKS, MK3D), split, and extra arguments. Shows a readable command preview.
- **Inspect** — container, track, attachment and chapter details from `mkvmerge -J`, plus the `mkvinfo` tree.
- **Extract** — pick tracks, timestamps, attachments, chapters and tags to extract to a folder.
- **Edit** — edit header title, per-track properties, and chapters with a chapter timeline; runs `mkvpropedit` on a working copy.

## How it works

- The native tools come from the Termux `mkvtoolnix` 104.0 aarch64 package. They are bundled in `app/src/main/jniLibs/arm64-v8a/` as `lib*.so` files with RUNPATH set to `$ORIGIN`. Versioned library names such as `libQt6Core.so.6` were rewritten to plain `.so` names so Android extracts and loads them.
- Android Storage Access Framework content is copied to app-private staging storage because the native tools need real file paths. Outputs go to a temp folder and are copied to the user-selected destination tree.
- One job runs at a time in a foreground `JobService`; the UI observes the job state.
- The app is arm64-v8a only and needs Android 9 (API 28) or newer.

## Build

You need JDK 17 and the Android SDK platform 36 and build-tools 36.0.0.

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Run the JVM unit tests with:

```bash
./gradlew :app:testDebugUnitTest
```

## Build setup

- Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 2.2.21
- Compose BOM 2025.12.01 (Compose UI 1.10.x, Material 3 1.4.0)
- The dedicated `MaterialExpressiveTheme` wrapper and public motion scheme are only available in Material 3 1.5.0, which needs AGP 9.1 and compileSdk 37. Material 3 1.4.0 exposes the color, shape and type tokens used for the expressive style.

## Known limits

- The native tools have not been run on a real ARM64 Android device in this workspace. Use Home → Check engine after installing to confirm all four tools start.
- Builds only the debug variant so far.
- Only arm64-v8a devices are supported.

## License

The app code is licensed under GNU GPL v2 (see `LICENSE`). The bundled MKVToolNix binaries and their libraries keep their own licenses; see `NOTICE.md`.
