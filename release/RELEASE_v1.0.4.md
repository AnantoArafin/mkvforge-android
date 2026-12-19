Adds an in-app stress test for the native engine.

## Changelog

- Added a **Run stress test** button in Settings under Native engine. It runs on the phone and checks:
  - 3 rounds of repeated starts for all 4 tools (12 launches).
  - 3 rounds with all 4 tools started at the same time (12 launches).
  - A full engine probe after the load.
  - The error path for a missing input file.
  - Streamed output from `mkvmerge --help`.
  - Stop of a running tool.
- The stress test shows live progress and a pass or fail report for each check. A **Copy stress result** button copies the report to the clipboard.

## Notes

- Architecture: arm64-v8a only.
- Install over an older version to keep your data.
- Open Settings, scroll to Native engine, tap **Run stress test**, then tap **Copy stress result** and send the text if any check fails.
