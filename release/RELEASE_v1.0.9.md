# MKV Forge (old name: MKVToolNix for Android) v1.0.9

> **Old release, old name.** This version was published as "MKVToolNix for Android". That name was wrong: the app is independent and is not the official MKVToolNix app. The app is now called **MKV Forge**. Newer versions have the app ID `org.mkvforge.mobile` and install as a new app. The latest release is at https://github.com/AnantoArafin/mkvforge-android/releases/latest

Adds Developer mode with core library update alerts, and an About section in Settings.

## Developer mode

To turn on Developer mode, open **Settings**, scroll to **About**, and tap the version text **7 times**. A hint shows how many taps are left after the third tap. A new **Developer mode** card then appears in Settings. Tap **Turn off** to leave Developer mode.

In Developer mode:

- **Core library update alerts.** The app reads the latest MKVToolNix release tag from the official Codeberg repository and compares it with the bundled core version (104.0). When a newer core release exists, the app posts a system notification. Tap the notification to open the release page.
- The card shows the bundled core version, the latest release, and the bundled core dependencies (tools and support libraries).
- **Check for core updates** runs the check at once. The app also checks when it opens in Developer mode and when you turn Developer mode on.
- **Test notification** sends a test alert. The app asks for notification permission when needed.

## About section

- Shows the project owner's GitHub profile picture and name.
- Shows the app version, engine version and interface details.
- **GitHub repository** and **Owner profile** buttons open the links in your browser. Tap the profile picture to open the owner's profile too.

## Notes

- The app now asks for the internet permission. It uses the internet only for the core update check and the owner profile picture.
- Architecture: arm64-v8a only.
- Install over an older version to keep your data.
- This app is unofficial. It is not the official MKVToolNix app. It is built with AI (vibe coded) from ideas, direction and bug reports by the project owner.
