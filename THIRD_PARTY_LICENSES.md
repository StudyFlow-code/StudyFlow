# Third-Party Licenses

Every third-party library, tool, font, icon, animation or other asset used by StudyFlow
must be listed here with its license **before** it is merged. Only free resources with a
verified, compatible license are allowed. Prefer permissive licenses (Apache-2.0, MIT, BSD, OFL).

_Last updated: Phase 1, Milestone 2 (per-app language)._

## Libraries shipped inside the app

| Library | Version | License | Purpose | Source |
|---|---|---|---|---|
| AndroidX Core KTX (`androidx.core:core-ktx`) | 1.16.0 | Apache-2.0 | Kotlin extensions for Android framework APIs | https://developer.android.com/jetpack/androidx |
| AndroidX AppCompat (`androidx.appcompat:appcompat`) | 1.8.0 | Apache-2.0 | Per-app language (`AppCompatDelegate.setApplicationLocales`, `AppCompatActivity`) on Android 8-12 and 13+ | https://developer.android.com/jetpack/androidx/releases/appcompat |
| AndroidX Activity Compose (`androidx.activity:activity-compose`) | 1.10.1 | Apache-2.0 | `ComponentActivity`, `setContent`, edge-to-edge | https://developer.android.com/jetpack/androidx |
| AndroidX Lifecycle Runtime Compose | 2.9.1 | Apache-2.0 | `collectAsStateWithLifecycle` | https://developer.android.com/jetpack/androidx |
| AndroidX Lifecycle ViewModel Compose | 2.9.1 | Apache-2.0 | `ViewModel` support for MVVM | https://developer.android.com/jetpack/androidx |
| Jetpack Compose BOM | 2026.08.00 | Apache-2.0 | Aligns versions of all Compose libraries | https://developer.android.com/jetpack/compose |
| Compose UI, Foundation | via BOM (1.12) | Apache-2.0 | UI toolkit | https://developer.android.com/jetpack/compose |
| Compose Material 3 | via BOM | Apache-2.0 | Base components (temporary in Phase 0; Phase 1 builds the StudyFlow design system) | https://developer.android.com/jetpack/compose |
| Kotlin standard library | 2.4.21 | Apache-2.0 | Language runtime | https://github.com/JetBrains/kotlin |
| kotlinx.coroutines | transitive | Apache-2.0 | Asynchronous code and `Flow` | https://github.com/Kotlin/kotlinx.coroutines |

## Build tools (not shipped inside the app)

| Tool | Version | License | Purpose |
|---|---|---|---|
| Android Gradle Plugin | 9.3.1 | Apache-2.0 | Builds the Android app |
| Gradle | 9.6.0 | Apache-2.0 | Build system |
| Kotlin Gradle plugin / Compose compiler plugin | 2.4.21 | Apache-2.0 | Compiles Kotlin and Compose |
| Android Lint | bundled with AGP | Apache-2.0 | Static analysis |

## Test-only libraries (not shipped inside the app)

| Library | Version | License | Purpose |
|---|---|---|---|
| JUnit 4 | 4.13.2 | EPL-1.0 | Unit-test framework |
| Hamcrest Core | transitive of JUnit | BSD-3-Clause | Assertion matchers |
| kotlinx-coroutines-test | 1.10.2 | Apache-2.0 | Testing coroutines and `Flow` |

## CI tooling (GitHub Actions, not shipped)

`actions/checkout`, `actions/setup-java`, `actions/upload-artifact` and `gradle/actions/setup-gradle`
are open-source actions (MIT or Apache-2.0) used only inside the CI workflow.

## Fonts, icons, illustrations, animations, 3D assets

None integrated yet. The temporary placeholder launcher icon (a simple purple circle on navy)
was drawn for this project and contains no third-party artwork. Phase 1 replaces it with the
original StudyFlow logo and icon.

## Notes

- Versions marked "transitive" are chosen by the libraries above and may change when those are updated.
- Licenses were recorded from the projects' published terms at the time of writing. Re-verify
  them whenever a dependency is added or upgraded. This file is not legal advice.
- No paid, proprietary or subscription-based resource is used.
