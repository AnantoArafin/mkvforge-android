Fixes the native engine error `cannot find "libQt6Core.so"`.

## Changelog

- Fixed the main native engine error: `cannot find "libQt6Core.so"`.
  - The bundled libraries used the run path `$ORIGIN`. Android's linker only accepts `${ORIGIN}`, so it did not find the library files next to each tool.
  - All 29 bundled libraries now use `${ORIGIN}`. Each tool and library finds its dependencies in the same folder.
- The engine strip on the Home screen is now a button. Tap it to check the engine again. It also shows more of the error text.

## Notes

- Architecture: arm64-v8a only.
- Install over an older version to keep your data.
