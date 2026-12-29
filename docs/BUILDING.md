# Building MKV Forge

## Prerequisites

- JDK 17
- Android SDK platform 36 with build-tools 36.0.0

## Build commands

```bash
./gradlew :app:assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest      # JVM unit tests
./gradlew :app:assembleRelease        # unsigned release APK
```

Gradle never signs a release build. It reads no keystore and no environment variable, and it never falls back to the debug key. The release pipeline signs the APK in a separate job. See [docs/RELEASING.md](RELEASING.md).

## Toolchain

Gradle 9.9.4 (through the checked-in wrapper), Android Gradle Plugin 9.5.3, Compose compiler plugin 2.5.0, and Compose BOM 2025.12.01 (Material 3 1.4.0). AGP 9 compiles Kotlin itself, so the app does not apply the standalone Kotlin Android plugin. The `MaterialExpressiveTheme` wrapper requires a newer Material 3/AGP toolchain, so the app currently uses the Material 3 1.4.0 color, shape and type tokens through `MaterialTheme`.

## FFmpeg rebuild

The prebuilt FFmpeg binary is committed in `app/src/main/jniLibs/arm64-v8a/libffmpeg.so`. To rebuild it, use the Android NDK r27 and the FFmpeg 9.1 source:

```bash
scripts/build-ffmpeg.sh /path/to/ffmpeg-9.1 /path/to/android-ndk-r27 \
    app/src/main/jniLibs/arm64-v8a/libffmpeg.so
```

## Native tools

The native tools come from the Termux `mkvtoolnix` 104.0 aarch64 package. They are bundled in `app/src/main/jniLibs/arm64-v8a/` as `lib*.so` files with RUNPATH set to `${ORIGIN}`. Versioned library names such as `libQt6Core.so.6` were rewritten to plain `.so` names so Android extracts and loads them. See [NOTICE.md](../NOTICE.md) for the full audit.