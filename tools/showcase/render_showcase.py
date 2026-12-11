#!/usr/bin/env python3
"""Generates the StudyFlow component showcase previews (a Python SIMULATION, not Android screenshots).

    python3 tools/showcase/render_showcase.py            # (re)generate docs/showcase/*.png and previews.json
    python3 tools/showcase/render_showcase.py --check    # verify the committed previews are complete and current

The previews depend on the Kotlin design sources, the font files, this tool and the manifest; `inputs_sha256` in
previews.json is a hash of exactly those, so --check fails when any of them changed since the PNGs were made.
PNG bytes are not hashed (they can differ between Pillow/FreeType versions); sizes and presence are checked instead.
"""
import argparse
import hashlib
import json
import sys
import time
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

from PIL import Image  # noqa: E402

import sheets  # noqa: E402
import specimens  # noqa: E402
import text as textlib  # noqa: E402
import tokens  # noqa: E402
from samples import LANGS, THEMES  # noqa: E402

OUT_DIR = tokens.ROOT / "docs" / "showcase"
MANIFEST_OUT = OUT_DIR / "previews.json"
SHEET_SCALE = 1.5
BOARD_SCALE = 1.25
SCHEMA = 1


def input_files():
    files = list(tokens.INPUT_FILES)
    files += sorted(HERE.glob("*.py")) + [HERE / "manifest.json"]
    return files


def inputs_hash() -> str:
    h = hashlib.sha256()
    for f in sorted(set(input_files()), key=lambda p: p.relative_to(tokens.ROOT).as_posix()):
        h.update(f.relative_to(tokens.ROOT).as_posix().encode())
        h.update(b"\0")
        h.update(f.read_bytes().replace(b"\r\n", b"\n"))
        h.update(b"\0")
    return h.hexdigest()


def expected_files() -> dict:
    """{relative filename: description} for every preview the tool produces."""
    out = {}
    for t in THEMES:
        for l in LANGS:
            out[f"sheet-{t}-{l}.png"] = f"Complete showcase sheet, {t}, {l}"
    for comp in specimens.load_manifest()["components"]:
        n = sheets.component_numbers()[comp["name"]]
        out[f"components/{n:02d}-{comp['name']}.png"] = f"{comp['name']}, all states, 2 themes x 3 languages"
    for t in THEMES:
        out[f"compare-{t}.png"] = f"Side-by-side language comparison, {t}"
        out[f"edge-cases-{t}.png"] = f"Long text and edge cases, {t}, en/fr/ar"
        out[f"index-{t}.png"] = f"Index and legend, {t}"
    return out


# The simulation label must be visible in every preview: this much of each labelled box has to be ink (pixels clearly
# different from the box's background). Measured on the committed previews: at least 22 % for the pill and 12 % for the
# notice paragraph; a box that was erased measures 0 %. The thresholds sit well below the measurements so that small
# font-rendering differences between Pillow/FreeType versions cannot trip them.
MIN_INK = {"pill": 0.08, "notice": 0.05}


def ink_fraction(img: Image.Image, box, scale: float) -> float:
    """Fraction of pixels in `box` (dp) that differ clearly from the box's most common color, i.e. text, border, fill."""
    x, y, w, h = (round(v * scale) for v in box)
    crop = img.convert("RGB").crop((x, y, x + w, y + h))
    colors = crop.getcolors(maxcolors=max(w * h, 1))  # [(count, (r, g, b))]
    if not colors:
        return 0.0
    total = sum(n for n, _ in colors)
    background = max(colors)[1]
    far = sum(n for n, c in colors if max(abs(c[i] - background[i]) for i in range(3)) > 48)
    return far / total


def label_problems(img: Image.Image, entry: dict) -> list:
    """Why the simulation label is not visible in this image (empty list = it is)."""
    out = []
    boxes, scale = entry.get("notice_boxes") or {}, entry.get("scale", 1.0)
    for name, minimum in MIN_INK.items():
        if name == "notice" and entry["file"].startswith("components/"):
            continue  # component boards carry the label pill only; every other file also has the full notice paragraph
        box = boxes.get(name)
        if box is None:
            out.append(f"{entry['file']}: no recorded '{name}' label box")
        elif ink_fraction(img, box, scale) < minimum:
            out.append(f"{entry['file']}: the simulation label ('{name}') is not visible in the image")
    return out


def save(img: Image.Image, rel: str) -> dict:
    path = OUT_DIR / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, optimize=True)
    return {"file": rel, "width": img.width, "height": img.height, "bytes": path.stat().st_size}


def assert_full_coverage(ctxs, what: str, wanted=None):
    wanted = set(wanted if wanted is not None else sheets.all_pairs())
    got = set()
    for c in ctxs:
        got |= c.coverage
    if got != wanted:
        raise RuntimeError(f"{what}: painted specimens differ from the manifest: missing {sorted(wanted - got)}, extra {sorted(got - wanted)}")


def generate() -> None:
    textlib.require_raqm()
    specimens.check_registry_matches_manifest()
    digest = inputs_hash()
    start = time.time()
    entries = []
    descriptions = expected_files()

    def add(rel, img, scale):
        e = save(img, rel)
        e["description"] = descriptions[rel]
        e["scale"] = scale
        e["notice_boxes"] = {k: [round(v, 2) for v in box] for k, box in sheets.NOTICE_BOXES.items()}
        problems = label_problems(img, e)
        if problems:
            raise RuntimeError("; ".join(problems))
        sheets.NOTICE_BOXES.clear()
        entries.append(e)
        print(f"  {rel}  {img.width}x{img.height}")

    for t in THEMES:
        for l in LANGS:
            img, ctx = sheets.render_sheet(t, l, SHEET_SCALE, digest)
            assert_full_coverage([ctx], f"sheet {t}/{l}")
            add(f"sheet-{t}-{l}.png", img, SHEET_SCALE)
    seen = set()
    for comp in specimens.load_manifest()["components"]:
        img, ctxs = sheets.render_component_board(comp["name"], BOARD_SCALE, digest)
        assert_full_coverage(ctxs, f"board {comp['name']}", {(comp["name"], s) for s in comp["states"]})
        n = sheets.component_numbers()[comp["name"]]
        add(f"components/{n:02d}-{comp['name']}.png", img, BOARD_SCALE)
    for t in THEMES:
        cols = [(t, l, 1.0, sheets.language_label(l)) for l in LANGS]
        img, ctxs = sheets.render_columns("Language comparison", "STUDYFLOW · COMPONENT SHOWCASE · EN / FR / AR", t, cols, sheets.COMPARE_PAIRS,
                                          SHEET_SCALE, digest, "The same specimens in English, French and Arabic (right to left). " + sheets.SIM_NOTICE)
        assert_full_coverage(ctxs, f"compare {t}", set(sheets.COMPARE_PAIRS))
        add(f"compare-{t}.png", img, SHEET_SCALE)
        img, ctxs = sheets.render_columns("Long text and edge cases", "STUDYFLOW · COMPONENT SHOWCASE · EDGE CASES", t, cols, sheets.edge_pairs(),
                                          SHEET_SCALE, digest, "Long labels, long values, long copy, tappable rows and out-of-range progress values, in three languages. " + sheets.SIM_NOTICE)
        assert_full_coverage(ctxs, f"edge {t}", set(sheets.edge_pairs()))
        add(f"edge-cases-{t}.png", img, SHEET_SCALE)
        img, _ = sheets.render_index(t, SHEET_SCALE, digest)
        add(f"index-{t}.png", img, SHEET_SCALE)
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    MANIFEST_OUT.write_text(json.dumps({
        "schema": SCHEMA,
        "kind": "SIMULATION: Python renderings, not Android screenshots",
        "inputs_sha256": digest,
        "sheet_scale": SHEET_SCALE,
        "board_scale": BOARD_SCALE,
        "components": [c["name"] for c in specimens.load_manifest()["components"]],
        "state_count": len(sheets.all_pairs()),
        "files": sorted(entries, key=lambda e: e["file"]),
    }, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    total = sum(e["bytes"] for e in entries)
    print(f"{len(entries)} previews, {total / 1e6:.1f} MB, {time.time() - start:.0f}s, inputs {digest[:12]}")


def check() -> int:
    problems = []
    if not MANIFEST_OUT.exists():
        print(f"missing {MANIFEST_OUT.relative_to(tokens.ROOT)}; run render_showcase.py")
        return 1
    meta = json.loads(MANIFEST_OUT.read_text(encoding="utf-8"))
    if meta.get("inputs_sha256") != inputs_hash():
        problems.append("the previews are outdated: the design sources, fonts, tool or manifest changed since they were generated "
                        "(run python3 tools/showcase/render_showcase.py and commit docs/showcase)")
    listed = {e["file"]: e for e in meta.get("files", [])}
    for rel in expected_files():
        e = listed.get(rel)
        path = OUT_DIR / rel
        if e is None:
            problems.append(f"{rel} is not listed in previews.json")
        elif not path.exists():
            problems.append(f"{rel} is missing")
        else:
            try:
                with Image.open(path) as im:
                    im.verify()
                with Image.open(path) as im:
                    if im.size != (e["width"], e["height"]):
                        problems.append(f"{rel} is {im.size}, previews.json says {(e['width'], e['height'])}")
                    problems.extend(label_problems(im, e))
            except Exception as ex:  # noqa: BLE001
                problems.append(f"{rel} is not a valid PNG: {ex}")
    for rel in listed:
        if rel not in expected_files():
            problems.append(f"{rel} is listed in previews.json but no longer produced")
    on_disk = {p.relative_to(OUT_DIR).as_posix() for p in OUT_DIR.rglob("*.png")}
    for rel in sorted(on_disk - set(expected_files())):
        problems.append(f"{rel} is a stray PNG that the tool does not produce")
    if problems:
        print("Component showcase previews are not up to date:")
        for p in problems:
            print("  -", p)
        return 1
    print(f"Component showcase previews OK ({len(listed)} files, inputs {meta['inputs_sha256'][:12]})")
    return 0


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--check", action="store_true", help="verify the committed previews instead of generating")
    args = ap.parse_args()
    if args.check:
        return check()
    generate()
    return 0


if __name__ == "__main__":
    sys.exit(main())
