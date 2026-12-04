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
| Android Gradle Plugin | 9.3.1 | Newest AGP inside Kotlin 2.4.21's documented "fully supported" range (AGP 8.5.2 to 9.3.1). Also satisfies the Compose BOM's minimum of AGP 9.1.2. See "Why AGP 9.3.1 and Kotlin 2.4.21" below |
| Gradle | 9.6.0 | Inside both required ranges: AGP 9.3 needs at least 9.5.0, and Kotlin 2.4.21 supports up to 9.7.0 |
| Kotlin | 2.4.21 | Latest bug-fix release of the 2.4 line. 2.5.0 was deliberately not adopted just because it is newer |
| Gradle distribution checksum | `bbaeb2fe...529a01` | `distributionSha256Sum` for `gradle-9.6.0-bin.zip`, copied from https://gradle.org/release-checksums/ |
| Compose BOM | 2026.08.00 | Needs `compileSdk 37` and AGP 9.1.2 or newer. The newer 2026.11.01 needs `compileSdk 37.1`, which was not adopted |
| AndroidX Core / Activity / Lifecycle | 1.16.0 / 1.10.1 / 2.9.1 | Conservative, well-tested releases; upgrade deliberately later |
| JDK for CI | 17 | Minimum JDK required by AGP 9.x |

AGP 9 has built-in Kotlin support, so the separate `kotlin-android` plugin is not applied.

### Why AGP 9.3.1 and Kotlin 2.4.21

The first Phase 0 implementation used AGP 9.5.3, chosen only because it was the latest stable AGP patch.
An earlier version of this ADR wrongly said Google's notes *required* 9.5.3. They do not: the only hard
requirement is the Compose BOM's minimum of AGP 9.1.2.

An investigation then compared the official documentation:

- Kotlin's Gradle compatibility table lists AGP 8.5.2 to 9.3.1 as fully supported for Kotlin 2.4.20 to 2.4.21.
  No Kotlin version in that table lists AGP 9.5.x (even Kotlin 2.5.0 stops at AGP 9.4.1).
  Using newer AGP versions is allowed but "might" produce deprecation warnings or unsupported new features.
- Google documents that AGP 9.0 to 9.5 have a runtime dependency on Kotlin Gradle plugin 2.2.10 (default and minimum).
  A newer Kotlin Gradle plugin is used when a Kotlin plugin such as the Compose compiler plugin is declared at that
  version in the top-level `plugins` block (Gradle aligns the Kotlin Gradle plugin to it).

Decision: use **AGP 9.3.1 with Kotlin 2.4.21**, the only AGP/Kotlin pair we found that is both current and inside
a vendor-documented range. Gradle stays at 9.6.0 because it is within both ranges.

Trade-offs: AGP 9.3.1 is an older AGP line, so it will receive fewer updates. We accept this for a documented,
supported combination and will re-check the compatibility table at each Kotlin or AGP upgrade.

CI records the resolved Kotlin Gradle plugin version in the job summary and fails if it differs from the
version in `gradle/libs.versions.toml`, so we can see which Kotlin is really used (the Android notes say AGP's own default
would otherwise be 2.2.10).

## Consequences

- Positive: simple structure, fast CI, clear layering that tests protect.
- Negative: the Phase 0 versions could not be compiled locally (the sandbox blocks Google
  Maven, Maven Central and the Gradle plugin portal), so GitHub Actions is the first real build.
- Note: the AGP/Kotlin pair is inside Kotlin's documented range. Re-check the compatibility table when upgrading Kotlin or AGP.
- Follow-up: bump AndroidX libraries and move to Compose BOM 2026.11.x after checking AGP support.

## Not decided here

Navigation structure, design system, localization, database schema, sync design, Plus entitlements.
Each is decided in its own phase with the project owner's approval.
