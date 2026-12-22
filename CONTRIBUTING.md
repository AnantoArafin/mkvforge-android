# Contributing

## Build and test

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

See [docs/BUILDING.md](docs/BUILDING.md) for prerequisites.

## Code style

- Kotlin with Jetpack Compose. Follow the existing style.
- Keep changes small and focused.
- No emojis, no marketing language.

## License headers

Every source file must start with:

```kotlin
// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin
```

## Secrets and workflows

- Never commit secrets, keystores or tokens.
- Do not change `.github/workflows/` in a pull request. Workflow changes are
  reviewed by the owner in the GitHub web UI.