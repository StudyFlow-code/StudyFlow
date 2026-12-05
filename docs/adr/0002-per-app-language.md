# ADR 0002: Per-app language (English, French, Arabic)

Status: accepted by the project owner (Phase 1, Milestone 2).

## Context

Users must pick English, French or Arabic independently of the phone language, on Android 8 (minSdk 26) and up. With no choice made, the app follows the device language if supported and otherwise uses English.

## What the official documentation says (developer.android.com, "Per-app language preferences")

- Android 13+ has `LocaleManager`; Android 12 and lower have only the AndroidX backport, `AppCompatDelegate.setApplicationLocales`, available from AppCompat 1.6.0.
- "If you're using Compose with `setApplicationLocales`, you must extend your activity from `AppCompatActivity`. Otherwise, setting the app locale won't work."
- `autoStoreLocales` makes AppCompat save the choice itself on Android 12 and lower. The docs warn it does one blocking disk read on the main thread.
- `generateLocaleConfig = true` plus `unqualifiedResLocale` in `res/resources.properties` generates the locale config the system language picker needs. The build fails if a hand-written `LocaleConfig` also exists.

## Decision

- Add `androidx.appcompat:appcompat:1.8.0` (Apache-2.0; latest stable at decision time, minSdk 23).
- `MainActivity` extends `AppCompatActivity`. The activity theme parents changed from platform Material themes to `Theme.AppCompat.Light.NoActionBar` and `Theme.AppCompat.NoActionBar` (still chosen by `values` / `values-night`).
- `autoStoreLocales` service in the manifest; no DataStore or Room for the language.
- `generateLocaleConfig = true`, `unqualifiedResLocale=en-US`, and `localeFilters` limited to `en`, `fr`, `ar`, so the generated config lists exactly the supported languages and unused library translations are dropped.
- `generateLocaleConfig` lists only languages found in the app's own resources (CI showed library translations do not add French or Arabic). So `values-fr` and `values-ar` each contain just `app_name` (the brand name, identical in every language) until Milestone 8 adds the translations. Lint's `MissingTranslation` is ignored in `values/strings.xml` only until then, with a comment to remove it.
- Domain stays pure Kotlin: `AppLanguage` (selection and fallback rules) and `LanguageRepository`. `DefaultLanguageRepository` talks to two small interfaces, implemented with AppCompat / `LocaleManagerCompat`, so the rules are unit-tested on the JVM.
- The real Settings screen waits for the navigation decision. A panel that lets the owner exercise the mechanism lives only in the `debug` source set (`DebugOverlay`; `src/release` has an empty version), so it is not in release builds. It is replaced by the reusable picker later.

## Consequences

- One new dependency and a theme parent change (Phase 0 code touched, with approval).
- French and Arabic strings and RTL polish are Milestone 8. Until then the app text stays English in every language, but Arabic still mirrors the layout direction automatically (`supportsRtl` is on).
- Android 8 to 12 behavior follows the documentation and cannot be tested on the owner's Android 13+ phone; the unit tests cover the selection logic, not the platform.
