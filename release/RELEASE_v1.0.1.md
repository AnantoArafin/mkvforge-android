Maintenance release. Fixes the native engine check on Android.

## Changelog

- Native tools now start through `/system/bin/linker64`. If that fails, the app tries a direct start.
- The engine check now shows the real error text when a tool does not start. Before, it showed only a generic message.
- The Check button now refreshes the engine status.
- Includes all needed support libraries in the APK. File names use plain `.so` names so Android extracts them on install.

## Notes

- Architecture: arm64-v8a only.
- Install over v1.0.0 to keep your data.
