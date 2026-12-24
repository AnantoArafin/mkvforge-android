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

Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 2.2.21, Compose BOM 2025.12.01 (Material 3 1.4.0). The `MaterialExpressiveTheme` wrapper needs Material 3 1.5.0, which needs AGP 9.1 and compileSdk 37, so the app uses the Material 3 1.4.0 color, shape and type tokens.

## FFmpeg rebuild

The prebuilt FFmpeg binary is committed in `app/src/main/jniLibs/arm64-v8a/libffmpeg.so`. To rebuild it, use the Android NDK r27 and the FFmpeg 9.1 source:

```bash
scripts/build-ffmpeg.sh /path/to/ffmpeg-9.1 /path/to/android-ndk-r27 \
    app/src/main/jniLibs/arm64-v8a/libffmpeg.so
```

## Native tools

The native tools come from the Termux `mkvtoolnix` 104.0 aarch64 package. They are bundled in `app/src/main/jniLibs/arm64-v8a/` as `lib*.so` files with RUNPATH set to `${ORIGIN}`. Versioned library names such as `libQt6Core.so.6` were rewritten to plain `.so` names so Android extracts and loads them. See [NOTICE.md](../NOTICE.md) for the full audit.