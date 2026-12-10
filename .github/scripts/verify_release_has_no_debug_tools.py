#!/usr/bin/env python3
"""Proves debug-only UI is in the debug APK and absent from the release APK.

Looks for the debug UI's own text inside the dex files of both APKs: the language panel ("DEBUG language") and the
component showcase ("DEBUG component showcase", the "Component showcase" button and a sample-copy string). Finding it in
debug shows the check is not vacuous; finding it in release means debug tools leaked into production.
Usage: verify_release_has_no_debug_tools.py <debug.apk> <release.apk>
"""
import sys
import zipfile

MARKERS = {
    "debug language panel": b"DEBUG language",
    "component showcase screen": b"DEBUG component showcase",
    "component showcase button": b"Component showcase",
    "component showcase sample copy": b"Review the chapter on differential equations",
}


def found_markers(apk: str) -> dict:
    with zipfile.ZipFile(apk) as z:
        dex = [z.read(n) for n in z.namelist() if n.endswith(".dex")]
    return {name: any(marker in d for d in dex) for name, marker in MARKERS.items()}


def main() -> int:
    debug_apk, release_apk = sys.argv[1], sys.argv[2]
    in_debug, in_release = found_markers(debug_apk), found_markers(release_apk)
    print("### Debug tools in built APKs")
    print()
    for name in MARKERS:
        print(f"- {name}: debug APK {in_debug[name]} (expected True), release APK {in_release[name]} (expected False)")
    print()
    leaked = [n for n, v in in_release.items() if v]
    missing = [n for n, v in in_debug.items() if not v]
    if not leaked and not missing:
        print("**OK**: the debug panel and the component showcase ship only in the debug APK.")
        return 0
    if leaked:
        print(f"**FAILED**: debug tools leaked into release: {', '.join(leaked)}.")
    if missing:
        print(f"**FAILED**: debug APK lacks {', '.join(missing)}, so this check proves nothing for them.")
    return 1


if __name__ == "__main__":
    sys.exit(main())
