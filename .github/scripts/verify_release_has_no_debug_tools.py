#!/usr/bin/env python3
"""Proves debug-only UI is in the debug APK and absent from the release APK.

Looks for the panel's own text ("DEBUG language") inside the dex files of both APKs. Finding it in
debug shows the check is not vacuous; finding it in release means debug tools leaked into production.
Usage: verify_release_has_no_debug_tools.py <debug.apk> <release.apk>
"""
import sys
import zipfile

MARKER = b"DEBUG language"


def contains_marker(apk: str) -> bool:
    with zipfile.ZipFile(apk) as z:
        return any(MARKER in z.read(n) for n in z.namelist() if n.endswith(".dex"))


def main() -> int:
    debug_apk, release_apk = sys.argv[1], sys.argv[2]
    in_debug, in_release = contains_marker(debug_apk), contains_marker(release_apk)
    print("### Debug tools in built APKs")
    print()
    print(f"- debug APK contains the debug panel: {in_debug} (expected True)")
    print(f"- release APK contains the debug panel: {in_release} (expected False)")
    print()
    if in_debug and not in_release:
        print("**OK**: the debug panel ships only in the debug APK.")
        return 0
    print("**FAILED**: " + ("debug tools leaked into release." if in_release else "debug APK lacks the panel, so this check proves nothing."))
    return 1


if __name__ == "__main__":
    sys.exit(main())
