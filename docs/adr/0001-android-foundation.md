# ADR 0001: Android foundation

- **Status:** Proposed in Phase 0, pending project-owner approval of the pull request
- **Date:** 2026-12-03
- **Deciders:** Project owner (approved the plan), implemented by Claude

## Context

StudyFlow is an offline-first Android study planner built with a strict $0 budget, in phases.
Phase 0 must provide a build, test and CI foundation without starting any later-phase feature.

## Decisions

1. **Single `:app` module.** Splitting into modules adds build complexity that a small project
   does not need yet. Package boundaries are enforced by tests instead (see 5). Modules can be
   extracted later without rewriting code, because the layers are already separated.
2. **Kotlin + Jetpack Compose, MVVM with unidirectional data flow (UDF).** A `ViewModel`
   exposes one immutable `StateFlow<UiState>`; the screen reports user actions as `Event`s.
3. **Repository pattern.** The domain layer defines repository interfaces. The data layer
   implements them. Screens never see where data comes from, so Room (Phase 2) and Supabase
   (Phase 3) can be added behind the same interfaces.
4. **Manual dependency injection** through an `AppContainer`. Hilt and Koin were not adopted,
   because the project has a handful of dependencies and "no dependencies just because they
   are popular" is a project rule. Revisit when the object graph becomes hard to manage (Phase 2).
5. **Executable architecture rules.** `ArchitectureRulesTest` fails the build if `domain`
   imports Android, Compose, `data` or `ui`, or if `data` imports `ui`.
6. **Gradle Kotlin DSL and a version catalog** (`gradle/libs.versions.toml`) as the single place
   for versions.
7. **`minSdk 26`** (Android 8.0), approved by the project owner. `compileSdk` and `targetSdk` are 37.
8. **Room and WorkManager are deferred to Phase 2.** Nothing in Phase 0 uses a database or background work.
9. **Scope control.** No Supabase, authentication, ads, billing, signing secrets or
   production credentials. The home screen is a deliberately tiny proof of the architecture,
   not a design of the product. The temporary theme and launcher icon are replaced in Phase 1.
10. **`allowBackup="false"`** for now, so no study data is copied to cloud backups before a
    deliberate privacy decision is made (Phase 3 and 6).

## Toolchain versions and why

| Component | Version | Reason |
|---|---|---|
| Android Gradle Plugin | 9.5.3 | Latest stable 9.5 patch per the official AGP release notes at implementation time |
| Gradle | 9.6.0 | Minimum and default version required by AGP 9.5 |
| Kotlin | 2.4.21 | Latest bug-fix release of the 2.4 line (same support row as 2.4.20 in Kotlin's Gradle/AGP compatibility table). 2.5.0 was released the day before implementation and was deliberately not adopted |
| Gradle distribution checksum | `bbaeb2fe...529a01` | `distributionSha256Sum` for `gradle-9.6.0-bin.zip`, copied from https://gradle.org/release-checksums/ |
| Compose BOM | 2026.08.00 | Needs `compileSdk 37`. The newer 2026.11.01 needs `compileSdk 37.1`, which AGP 9.5 does not list as supported |
| AndroidX Core / Activity / Lifecycle | 1.16.0 / 1.10.1 / 2.9.1 | Conservative, well-tested releases; upgrade deliberately later |
| JDK for CI | 17 | Minimum JDK required by AGP 9.x |

AGP 9 has built-in Kotlin support, so the separate `kotlin-android` plugin is not applied.

## Consequences

- Positive: simple structure, fast CI, clear layering that tests protect.
- Negative: the Phase 0 versions could not be compiled locally (the sandbox blocks Google
  Maven, Maven Central and the Gradle plugin portal), so GitHub Actions is the first real build.
- Note: Kotlin's compatibility table lists AGP up to 9.3.1 as "fully supported" for Kotlin 2.4.20 to 2.4.21,
  while this project uses AGP 9.5.3 (the version Google's AGP notes require). CI builds, lints and tests pass
  with this combination; re-check the table when upgrading Kotlin or AGP.
- Follow-up: bump AndroidX libraries and move to Compose BOM 2026.11.x after checking AGP support.

## Not decided here

Navigation structure, design system, localization, database schema, sync design, Plus entitlements.
Each is decided in its own phase with the project owner's approval.
