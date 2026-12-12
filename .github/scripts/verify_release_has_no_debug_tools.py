#!/usr/bin/env python3
"""Proves debug-only UI is in the debug APK and absent from the release APK.

Scans EVERY entry of both APKs (dex files, resources.arsc, compiled XML, assets, anything else), not just dex, for:
  * the debug UI's own text: "DEBUG language" (language panel), "DEBUG component showcase" (showcase screen),
    "DEBUG motion demonstration" (the motion demo) and the "Component showcase" button label;
  * showcase sample copy in English, French and Arabic (strings that exist only in ShowcaseCopy.kt);
  * showcase identifiers: the package path `ui/debug/showcase/` and the class names ShowcaseSpecimensKt,
    ComponentShowcaseKt and ShowcaseCopy;
  * entry NAMES containing "showcase" (an asset or resource shipped by mistake).
Text is searched as UTF-8 (dex, assets) and as UTF-16LE (the string pools of resources.arsc and binary XML).
Finding every marker in the debug APK shows the check is not vacuous (positive control); finding any in release
means debug tools leaked into production (negative control).

Limitations, stated plainly: R8 renames and removes classes in release, so the class-name markers mostly matter
if someone disables shrinking; the strings are the strong signal. A leak that shares none of these strings (for
example a renamed copy of the showcase with new text) would not be caught here; the source-set unit tests
(ComponentShowcaseSourceSetTest) are the second line of defence. Entries that are themselves archives (nested
zips) are searched as raw bytes, which only finds uncompressed content.

Usage: verify_release_has_no_debug_tools.py <debug.apk> <release.apk>
"""
import sys
import zipfile
from typing import Dict, List

# name -> text. Every one must appear in the debug APK. tests/test_verify_release.py checks each literal against the
# Kotlin sources, so a marker cannot silently rot when the showcase text changes.
TEXT_MARKERS: Dict[str, str] = {
    "debug language panel": "DEBUG language",
    "showcase screen title": "DEBUG component showcase",
    "showcase button label": "Component showcase",
    "motion demonstration title": "DEBUG motion demonstration",
    "showcase sample copy (en)": "Review the chapter on differential equations",
    "showcase sample copy (fr)": "Réviser le chapitre sur les équations différentielles",
    "showcase sample copy (ar)": "مراجعة الفصل الخاص بالمعادلات التفاضلية",
    "showcase package path": "ui/debug/showcase/",
    "showcase class ShowcaseSpecimensKt": "ShowcaseSpecimensKt",
    "showcase class ComponentShowcaseKt": "ComponentShowcaseKt",
    "showcase class ShowcaseCopy": "ShowcaseCopy",
}
NAME_MARKER = "showcase"


def scan(apk: str) -> Dict[str, List[str]]:
    """{marker name: [APK entries it was found in]}; entry-name hits are reported under 'entry name contains showcase'."""
    needles = {name: (text.encode("utf-8"), text.encode("utf-16-le")) for name, text in TEXT_MARKERS.items()}
    found: Dict[str, List[str]] = {name: [] for name in TEXT_MARKERS}
    found["entry name contains showcase"] = []
    with zipfile.ZipFile(apk) as z:
        for info in z.infolist():
            if info.is_dir():
                continue
            if NAME_MARKER in info.filename.lower():
                found["entry name contains showcase"].append(info.filename)
            data = z.read(info.filename)
            for name, (utf8, utf16) in needles.items():
                if utf8 in data or utf16 in data:
                    found[name].append(info.filename)
    return found


def main() -> int:
    debug_apk, release_apk = sys.argv[1], sys.argv[2]
    in_debug, in_release = scan(debug_apk), scan(release_apk)
    print("### Debug tools in built APKs")
    print()
    print("| marker | debug APK | release APK |")
    print("| --- | --- | --- |")
    for name in TEXT_MARKERS:
        print(f"| {name} | {'found' if in_debug[name] else 'MISSING'} (expected found) | "
              f"{'LEAKED in ' + ', '.join(in_release[name]) if in_release[name] else 'absent'} (expected absent) |")
    leaked_names = in_release["entry name contains showcase"]
    print(f"| entry names containing 'showcase' | n/a | {'LEAKED: ' + ', '.join(leaked_names) if leaked_names else 'none'} |")
    print()
    leaked = [n for n, where in in_release.items() if where]
    missing = [n for n in TEXT_MARKERS if not in_debug[n]]
    print(f"Scanned {len(TEXT_MARKERS)} text/identifier markers in every entry of both APKs.")
    if not leaked and not missing:
        print("**OK**: the debug panel and the component showcase ship only in the debug APK.")
        return 0
    if leaked:
        print(f"**FAILED**: debug tools leaked into release: {', '.join(leaked)}.")
    if missing:
        print(f"**FAILED**: the debug APK lacks {', '.join(missing)}, so this check proves nothing for them.")
    return 1


if __name__ == "__main__":
    sys.exit(main())
