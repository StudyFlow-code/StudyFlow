#!/usr/bin/env python3
"""Verifies the bundled fonts from the font files and from the built APKs.

Usage: verify_fonts.py <apk> [<apk> ...]     (run after assembleDebug / assembleRelease)

Checks (fails on any problem):
  * Manrope covers French (accents, oe/ae ligatures, guillemets, euro, degree), Latin digits and has tnum.
  * Vazirmatn covers the standard Arabic letters, diacritics, Arabic punctuation, Arabic-Indic and Latin
    digits, the Darija letters (ڭ ڤ پ گ), the joining features (init, medi, fina, rlig) and tnum.
  * Both have a weight axis that covers 400 to 700.
  * Each given APK contains both font files byte-for-byte (SHA-256 equal), so nothing altered or dropped them.
Prints a Markdown summary for the CI job summary.
"""
import hashlib
import sys
import zipfile
from pathlib import Path

from fontTools.ttLib import TTFont

FONT_DIR = Path("app/src/main/res/font")
FRENCH = "àâäçéèêëîïôöùûüÿœæÀÂÄÇÉÈÊËÎÏÔÖÙÛÜŸŒÆ«»’–—…°€·"
LATIN_EXTRA = "0123456789%:/+-×÷="
ARABIC_LETTERS = [chr(c) for c in list(range(0x0621, 0x063B)) + list(range(0x0641, 0x064B))]
ARABIC_MARKS = [chr(c) for c in range(0x064B, 0x0653)]
ARABIC_DIGITS = "٠١٢٣٤٥٦٧٨٩"
ARABIC_PUNCT = "،؛؟"
DARIJA = "ڭڤپگچ"


def missing(cmap, text):
    return "".join(ch for ch in text if ord(ch) not in cmap)


def features(font):
    gsub = font["GSUB"].table if "GSUB" in font else None
    return {r.FeatureTag for r in gsub.FeatureList.FeatureRecord} if gsub else set()


def weight_range(font):
    for axis in font["fvar"].axes if "fvar" in font else []:
        if axis.axisTag == "wght":
            return axis.minValue, axis.maxValue
    return None


def main() -> int:
    apks = sys.argv[1:]
    problems = []
    print("### Bundled fonts")
    print()

    manrope_path, vazir_path = FONT_DIR / "manrope_variable.ttf", FONT_DIR / "vazirmatn_variable.ttf"
    manrope, vazir = TTFont(manrope_path), TTFont(vazir_path)

    m_cmap = manrope.getBestCmap()
    for label, text in (("French letters and symbols", FRENCH), ("Latin digits and symbols", LATIN_EXTRA)):
        gone = missing(m_cmap, text)
        print(f"- Manrope, {label}: {'complete' if not gone else 'MISSING ' + gone}")
        if gone:
            problems.append(f"Manrope lacks {gone!r}")
    if "tnum" not in features(manrope):
        problems.append("Manrope has no tnum feature")

    v_cmap = vazir.getBestCmap()
    checks = (
        ("standard Arabic letters", "".join(ARABIC_LETTERS)), ("Arabic diacritics", "".join(ARABIC_MARKS)),
        ("Arabic-Indic digits", ARABIC_DIGITS), ("Arabic punctuation", ARABIC_PUNCT),
        ("Darija letters", DARIJA), ("Latin digits", LATIN_EXTRA), ("French letters", FRENCH),
    )
    for label, text in checks:
        gone = missing(v_cmap, text)
        print(f"- Vazirmatn, {label}: {'complete' if not gone else 'MISSING ' + gone}")
        if gone:
            problems.append(f"Vazirmatn lacks {label}: {gone!r}")
    v_features = features(vazir)
    for tag in ("init", "medi", "fina", "rlig", "tnum"):
        if tag not in v_features:
            problems.append(f"Vazirmatn has no {tag} feature")
    print(f"- Vazirmatn joining and number features present: {all(t in v_features for t in ('init','medi','fina','rlig','tnum'))}")

    for name, font in (("Manrope", manrope), ("Vazirmatn", vazir)):
        wr = weight_range(font)
        print(f"- {name} weight axis: {wr}")
        if not wr or wr[0] > 400 or wr[1] < 700:
            problems.append(f"{name} weight axis {wr} does not cover 400-700")

    expected = {hashlib.sha256(p.read_bytes()).hexdigest(): p.name for p in (manrope_path, vazir_path)}
    for apk in apks:
        with zipfile.ZipFile(apk) as z:
            found = {hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist() if n.lower().endswith(".ttf")}
        ok = set(expected) <= found
        print(f"- `{Path(apk).name}` contains both font files unchanged: {ok}")
        if not ok:
            problems.append(f"{apk} lacks or altered: {[n for h, n in expected.items() if h not in found]}")

    print()
    if problems:
        print("**FAILED**")
        for p in problems:
            print(f"- {p}")
        return 1
    print("**OK**: font coverage verified, fonts present unchanged in every APK checked.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
