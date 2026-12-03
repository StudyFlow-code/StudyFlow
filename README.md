# StudyFlow

**Study smarter. Know your next step.**

A smart, adaptive study planner and productivity app for students, starting with Moroccan
high-school students (2 Bac PC). Offline-first, built with Kotlin and Jetpack Compose.

> **Status: Phase 0 (foundation).** The app currently shows a single foundation screen.
> Design system, onboarding, planner, sync and other features arrive in later, separately approved phases.

## Requirements

- JDK 17 or newer
- Android SDK with platform 37 (Android Studio installs it; command-line builds can use
  `sdkmanager "platforms;android-37"`; Gradle can also download missing components after licenses are accepted)
- No other installation is needed: the Gradle wrapper downloads Gradle 9.6.0 on first use.

## Build and test

Run these from the repository root (use `gradlew.bat` on Windows):

```bash
./gradlew lintDebug            # Android Lint
./gradlew testDebugUnitTest    # JVM unit tests (no emulator needed)
./gradlew assembleDebug        # builds app/build/outputs/apk/debug/app-debug.apk
```

Install the debug APK on a device or emulator with `adb install app/build/outputs/apk/debug/app-debug.apk`.
Debug APKs are for testing only; they are signed with an automatic debug key.

## Continuous integration

`.github/workflows/ci.yml` runs lint, unit tests and the debug APK build on every pull request and on pushes
to `main` and `feature/**` branches. The debug APK is attached to the run as the
`studyflow-debug-apk` artifact and kept for 7 days. No emulator tests run in CI, and the workflow uses no secrets.

## Project structure

```
app/src/main/java/com/studyflow/app/
  domain/   plain Kotlin models and repository interfaces (no Android imports)
  data/     repository implementations (Room and Supabase arrive here in later phases)
  di/       manual dependency injection (AppContainer)
  ui/       Compose screens, ViewModels, UiState and Events, theme
app/src/test/                     JVM unit tests, including architecture rules
docs/adr/                         Architecture Decision Records
THIRD_PARTY_LICENSES.md           every third-party dependency and asset, with its license
```

Dependency direction: `ui -> domain <- data`. `ArchitectureRulesTest` enforces it.

## Development rules

- Work happens on feature branches and is merged only through pull requests approved by the project owner.
- Never commit signing keys, API secrets or service-role credentials.
- Only free resources with verified licenses are used. See `THIRD_PARTY_LICENSES.md`.

## License

No open-source license has been chosen yet, so all rights are reserved by default.
