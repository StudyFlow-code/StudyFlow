#!/usr/bin/env python3
"""Records and checks which Kotlin Gradle plugin (KGP) and AGP versions Gradle really resolved.

Usage:  ./gradlew --quiet buildEnvironment | python3 .github/scripts/verify_kotlin_resolution.py

Why: AGP 9.0 to 9.5 ship built-in Kotlin with a default KGP of 2.2.10. This project declares the Compose
compiler plugin at the Kotlin version in gradle/libs.versions.toml, which should make Gradle align KGP to
that version. This script proves it, instead of trusting the documentation.

Scope: `buildEnvironment` shows the build-script classpath only. The Kotlin compiler and the app's own stdlib
are resolved later in separate configurations and are deliberately NOT reported here (the stdlib that does
appear in this tree is Gradle's own build-script Kotlin, which would be misleading).

It prints a Markdown summary (CI appends it to the job summary) and exits non-zero when:
  * no KGP is found in the build classpath,
  * the resolved KGP version differs from `kotlin` in gradle/libs.versions.toml,
  * the resolved AGP version differs from `agp` in gradle/libs.versions.toml,
  * the separate org.jetbrains.kotlin.android plugin is on the classpath (it conflicts with built-in Kotlin).
"""
import re
import sys
import tomllib
from pathlib import Path

CATALOG = Path("gradle/libs.versions.toml")

# group:artifact:version[ -> resolved]   (Gradle's dependency-tree notation)
COORD = re.compile(r"([A-Za-z0-9_.\-]+):([A-Za-z0-9_.\-]+):([^\s:]+)(?:\s+->\s+([^\s]+))?")

WATCHED = {
    "org.jetbrains.kotlin:kotlin-gradle-plugin": "Kotlin Gradle plugin (KGP)",
    "com.android.tools.build:gradle": "Android Gradle Plugin (AGP)",
    "org.jetbrains.kotlin.plugin.compose:org.jetbrains.kotlin.plugin.compose.gradle.plugin": "Compose compiler plugin",
    "org.jetbrains.kotlin.android:org.jetbrains.kotlin.android.gradle.plugin": "Separate kotlin-android plugin (must be absent)",
}


def resolved_versions(text: str) -> dict[str, set[str]]:
    found: dict[str, set[str]] = {key: set() for key in WATCHED}
    for line in text.splitlines():
        match = COORD.search(line)
        if not match:
            continue
        group, artifact, declared, resolved = match.groups()
        key = f"{group}:{artifact}"
        if key in found:
            found[key].add((resolved or declared).strip("{}"))
    return found


def main() -> int:
    versions = tomllib.loads(CATALOG.read_text())["versions"]
    expected_kotlin, expected_agp = versions["kotlin"], versions["agp"]
    found = resolved_versions(sys.stdin.read())

    kgp = found["org.jetbrains.kotlin:kotlin-gradle-plugin"]
    agp = found["com.android.tools.build:gradle"]
    legacy = found["org.jetbrains.kotlin.android:org.jetbrains.kotlin.android.gradle.plugin"]

    print("### Resolved Kotlin / AGP versions (from `./gradlew buildEnvironment`)")
    print()
    print("| Component | Resolved version(s) |")
    print("|---|---|")
    for key, label in WATCHED.items():
        print(f"| {label} | {', '.join(sorted(found[key])) or 'not present'} |")
    print()
    print(f"Expected from gradle/libs.versions.toml: Kotlin {expected_kotlin}, AGP {expected_agp}")

    problems = []
    if not kgp:
        problems.append("No Kotlin Gradle plugin found in the build classpath.")
    elif kgp != {expected_kotlin}:
        problems.append(f"Resolved KGP {sorted(kgp)} differs from catalog Kotlin {expected_kotlin}.")
    if agp != {expected_agp}:
        problems.append(f"Resolved AGP {sorted(agp)} differs from catalog AGP {expected_agp}.")
    if legacy:
        problems.append("The separate kotlin-android plugin is on the classpath; it conflicts with built-in Kotlin.")

    print()
    if problems:
        print("**FAILED**")
        for problem in problems:
            print(f"- {problem}")
        return 1
    print("**OK**: one KGP version, equal to the catalog; no separate kotlin-android plugin.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
