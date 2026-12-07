#!/usr/bin/env python3
"""Checks the launcher icon as it was really packaged into each APK (not just the source files).

Usage: verify_launcher_icon.py APK [APK ...]   (run after assembleDebug / assembleRelease)

For every APK it asks aapt2 (Android SDK build-tools) which icon the manifest uses, then checks that this
icon is an adaptive icon with background, foreground and monochrome layers that all resolve to the expected
drawables, and that those drawables and the logo vectors are in the APK. Prints a Markdown summary.
"""
import glob
import os
import re
import subprocess
import sys

EXPECTED_LAYERS = {
    "background": "drawable/ic_launcher_background",
    "foreground": "drawable/ic_launcher_foreground",
    "monochrome": "drawable/ic_launcher_monochrome",
}
EXPECTED_RESOURCES = list(EXPECTED_LAYERS.values()) + [
    "drawable/logo_symbol_on_dark", "drawable/logo_symbol_on_light",
    "drawable/logo_primary_on_dark", "drawable/logo_primary_on_light",
]


def find_aapt2():
    roots = [os.environ.get("ANDROID_HOME"), os.environ.get("ANDROID_SDK_ROOT"), "/usr/local/lib/android/sdk"]
    for root in filter(None, roots):
        found = sorted(glob.glob(os.path.join(root, "build-tools", "*", "aapt2")))
        if found:
            return found[-1]
    raise SystemExit("FAILED: aapt2 not found (is the Android SDK installed?)")


def run(aapt2, *args):
    result = subprocess.run([aapt2, *args], capture_output=True, text=True)
    if result.returncode != 0:
        raise SystemExit(f"FAILED: aapt2 {' '.join(args[:2])} -> {result.stderr.strip()[:400]}")
    return result.stdout


def check(aapt2, apk):
    problems = []
    badging = run(aapt2, "dump", "badging", apk)
    icons = re.findall(r"application-icon-\d+:'([^']+)'", badging)
    m = re.search(r"application: .*? icon='([^']+)'", badging)
    if m:
        icons.append(m.group(1))
    xml_icons = sorted({i for i in icons if i.endswith(".xml")})
    if not xml_icons:
        return [f"no XML (adaptive) launcher icon found, badging icons: {sorted(set(icons))}"], []

    resources = run(aapt2, "dump", "resources", apk)
    names_by_id = {}
    for rid, name in re.findall(r"resource (0x[0-9a-fA-F]+) (?:\w+:)?(\w+/\w+)", resources):
        names_by_id[rid.lower()] = name
    for wanted in EXPECTED_RESOURCES:
        if wanted not in names_by_id.values():
            problems.append(f"resource {wanted} is not in the APK")
    if "color/ic_launcher_background" in names_by_id.values():
        problems.append("the old placeholder color/ic_launcher_background is still in the APK")

    layers_seen = {}
    for icon in xml_icons:
        tree = run(aapt2, "dump", "xmltree", "--file", icon, apk)
        if "E: adaptive-icon" not in tree:
            problems.append(f"{icon} is not an <adaptive-icon>")
            continue
        for layer in EXPECTED_LAYERS:
            block = re.search(rf"E: {layer} .*?\n((?:\s+A: .*\n)+)", tree)
            ref = re.search(r"drawable\(0x[0-9a-f]+\)=@(0x[0-9a-fA-F]+)", block.group(1)) if block else None
            if not ref:
                problems.append(f"{icon} has no <{layer}> drawable")
            else:
                layers_seen[layer] = names_by_id.get(ref.group(1).lower(), ref.group(1))
    for layer, expected in EXPECTED_LAYERS.items():
        if layers_seen.get(layer) != expected:
            problems.append(f"<{layer}> resolves to {layers_seen.get(layer)}, expected {expected}")
    return problems, xml_icons


def main():
    apks = sys.argv[1:]
    if not apks:
        raise SystemExit("usage: verify_launcher_icon.py APK [APK ...]")
    aapt2 = find_aapt2()
    print("### Launcher icon packaging")
    print()
    failed = False
    for apk in apks:
        problems, icons = check(aapt2, apk)
        name = os.path.basename(apk)
        if problems:
            failed = True
            print(f"- `{name}`: FAILED")
            for p in problems:
                print(f"  - {p}")
        else:
            print(f"- `{name}`: OK, adaptive icon `{icons[0]}` with background, foreground and monochrome layers; logo vectors present")
    if failed:
        sys.exit(1)


if __name__ == "__main__":
    main()
