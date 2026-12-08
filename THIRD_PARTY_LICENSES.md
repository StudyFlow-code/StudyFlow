# Third-Party Licenses

Every third-party library, tool, font, icon, animation or other asset used by StudyFlow
must be listed here with its license **before** it is merged. Only free resources with a
verified, compatible license are allowed. Prefer permissive licenses (Apache-2.0, MIT, BSD, OFL).

_Last updated: Phase 1, Milestone 5 second design pass (Lucide icon paths added)._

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

## Fonts shipped inside the app

Both fonts are licensed under the **SIL Open Font License 1.1** (free for apps, no attribution screen required, but the license text and copyright notice must travel with the font: the full texts are bundled in the APK at `assets/licenses/` and copied in `app/src/main/assets/licenses/`). Neither license declares a Reserved Font Name. Both files are used **unmodified**; their SHA-256 is recorded here and checked by a unit test and by CI. Source: the open Google Fonts repository (https://github.com/google/fonts, directory `ofl/`).

| Font | Version | Used for | File (`res/font/`) | Size | SHA-256 | Copyright / upstream |
|---|---|---|---|---|---|---|
| Manrope (variable, weights 200-800) | 4.505 | English and French text | `manrope_variable.ttf` | 164,700 bytes | `3ae11c49db0455a3cc33e37d380f20fdb8c7f8b41dc07625c177e3d87a9d6ae6` | Copyright 2019 The Manrope Project Authors, https://github.com/googlefonts/manrope |
| Vazirmatn (variable, weights 100-900) | 33.003 | Arabic text (also Latin letters and digits inside Arabic screens) | `vazirmatn_variable.ttf` | 241,328 bytes | `696249a2c74b39ffdef55de4df2809c5b639d3ff80d618d8160a095d2fd49dca` | Copyright 2015 The Vazirmatn Project Authors, https://github.com/rastikerdar/vazirmatn |

License texts: `app/src/main/assets/licenses/OFL-Manrope.txt` and `OFL-Vazirmatn.txt` (SIL OFL 1.1, https://openfontlicense.org). Font choice and comparison: `docs/typography.md`.

## Build tools (not shipped inside the app)

| Tool | Version | License | Purpose |
|---|---|---|---|
| Android Gradle Plugin | 9.3.1 | Apache-2.0 | Builds the Android app |
| Gradle | 9.6.0 | Apache-2.0 | Build system |
| Kotlin Gradle plugin / Compose compiler plugin | 2.4.21 | Apache-2.0 | Compiles Kotlin and Compose |
| Android Lint | bundled with AGP | Apache-2.0 | Static analysis |
| fontTools (Python, installed by CI only) | 4.67.0 | MIT | `.github/scripts/verify_fonts.py` checks font glyph coverage and that fonts are present unchanged in the APKs; `tools/brand/generate_brand_assets.py --check` confirms the logo files are up to date |
| Playwright for Python (developer machine only, never in CI or the app) | not pinned | Apache-2.0 | `tools/brand/render_preview.py` and `tools/components/render_component_preview.py` draw the preview sheets |
| lucide-static (npm, developer machine only, never in CI or the app) | 1.89.0 | ISC | Source of the vendored SVGs in `third_party/lucide/`; copied once, not installed by any build |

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

**StudyFlow logo, symbol and launcher icon** (Phase 1, Milestone 4): original artwork drawn for this project. The symbol is built from two circles and a dot with plain geometry (no third-party artwork, icon set, template or stock asset), and every file is generated by `tools/brand/generate_brand_assets.py`. It belongs to the StudyFlow project and carries no third-party license.

The wordmark "StudyFlow" in the logo files is the Manrope Bold glyph outlines of the bundled, unmodified `manrope_variable.ttf` (SIL OFL 1.1, listed above; no Reserved Font Name). The OFL allows embedding the font's outlines in artwork; the license text already ships in `assets/licenses/`. Nothing else in the logo comes from a font.

**Lucide icons** (Phase 1, Milestone 5): 16 line icons (arrow, chevron, add, check, close, warning, progress, focus, plan, achieve, book, bell, timer, trending, document, trophy) taken from Lucide 1.89.0, https://lucide.dev, https://github.com/lucide-icons/lucide. License: ISC, Copyright (c) 2026 Lucide Icons and Contributors; the icons Lucide marks as derived from Feather are also under the MIT license, Copyright (c) 2013-present Cole Bemis. Both notices are in `third_party/lucide/LICENSE`, and the same text ships inside the app as `assets/licenses/Lucide-ISC-MIT.txt`. Only the SVG path data of these 16 icons is used (the original SVGs are kept unchanged in `third_party/lucide/icons/`); `tools/icons/generate_lucide_icons.py` turns them into `GlyphPaths.kt` (about 3 KB), and CI checks that the file is up to date. No icon library is a dependency of the app.

The empty-state illustration, the atmosphere (glows and wave lines), the progress visuals and the loading dots are original drawings in Compose code made for this project and carry no third-party license.

Resources that were considered and not used (with their licenses and sizes) are listed in `docs/visual-resources.md`. No other icons, illustrations, animations or 3D assets from third parties are integrated.

## Notes

- Versions marked "transitive" are chosen by the libraries above and may change when those are updated.
- Licenses were recorded from the projects' published terms at the time of writing. Re-verify
  them whenever a dependency is added or upgraded. This file is not legal advice.
- No paid, proprietary or subscription-based resource is used.
