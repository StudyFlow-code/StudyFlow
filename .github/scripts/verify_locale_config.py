#!/usr/bin/env python3
"""Checks what the debug build really generated for per-app language, instead of trusting the Gradle DSL.

Run after `./gradlew assembleDebug`. It fails when:
  * no generated locale config is found, or it does not list exactly English, French and Arabic,
  * the merged manifest does not reference a locale config,
  * the merged manifest lacks the AppCompat `autoStoreLocales` service (language persistence on Android 12 and lower),
  * the merged manifest still points the activity at a non-AppCompat theme chain (checked indirectly by the unit tests).
Prints a Markdown summary for the CI job summary.
"""
import glob
import re
import sys
import xml.etree.ElementTree as ET

ANDROID = "{http://schemas.android.com/apk/res/android}"
EXPECTED = {"en", "fr", "ar"}


def main() -> int:
    problems = []

    configs = sorted(glob.glob("app/build/**/*locale*config*.xml", recursive=True))
    configs = [c for c in configs if "/debug/" in c.replace("\\", "/") and "/generated/" in c.replace("\\", "/")]
    print("### Per-app language build output")
    print()
    languages = set()
    if not configs:
        problems.append("No generated locale config found under app/build/generated.")
    for path in configs:
        names = [e.get(ANDROID + "name") for e in ET.parse(path).getroot().iter("locale")]
        print(f"- `{path}` lists: {', '.join(names)}")
        languages |= {n.split("-")[0].lower() for n in names if n}
    if configs and languages != EXPECTED:
        problems.append(f"Generated locale config covers {sorted(languages)}, expected {sorted(EXPECTED)}.")

    manifests = sorted(glob.glob("app/build/intermediates/merged_manifests/debug/**/AndroidManifest.xml", recursive=True))
    if not manifests:
        problems.append("Merged debug manifest not found.")
    else:
        text = open(manifests[0], encoding="utf-8").read()
        has_config = re.search(r'android:localeConfig="@xml/[^"]+"', text) is not None
        has_store = "AppLocalesMetadataHolderService" in text and 'android:name="autoStoreLocales"' in text
        print(f"- merged manifest references a locale config: {has_config}")
        print(f"- merged manifest has the autoStoreLocales service: {has_store}")
        if not has_config:
            problems.append("Merged manifest has no android:localeConfig.")
        if not has_store:
            problems.append("Merged manifest has no autoStoreLocales service.")

    print()
    if problems:
        print("**FAILED**")
        for p in problems:
            print(f"- {p}")
        return 1
    print("**OK**: locale config lists English, French and Arabic; autoStoreLocales is present.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
