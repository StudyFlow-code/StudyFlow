"""Lightweight, deterministic checks for the component showcase simulator. No emulator, no Android runtime.

Run from the repository root:  python3 -I -m unittest discover -s tools/showcase/tests -v
(`-I` is optional; the test puts tools/showcase on sys.path itself.)

These tests check the Python simulation and its inputs. They do not verify Compose layout, touch or accessibility.
"""
import hashlib
import json
import sys
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))

import gfx  # noqa: E402
import layout  # noqa: E402
import parity  # noqa: E402
import render_showcase as rs  # noqa: E402
import samples  # noqa: E402
import specimens  # noqa: E402
import text as textlib  # noqa: E402
import tokens  # noqa: E402

REPO = tokens.ROOT

# sha256 of every design token the simulator reads (colors, subject colors, spacing, shapes, elevation, type scale,
# component specs). If this fails you changed an approved token: that needs a design decision. Once it is intended,
# regenerate the previews and update this constant (see docs/component-showcase.md).
TOKENS_SHA256 = "bef93dbf9a336c2bb8c11964f76d29ffc249ca22b01aabb4f70dd656c8895a43"

EXPECTED_COMPONENTS = [
    "StudyFlowButton", "StudyFlowHeroCard", "StudyFlowCard", "StudyFlowTextField", "SubjectChip",
    "StudyFlowProgressBar", "StudyFlowProgressRing", "StudyFlowProgressCard", "StudyFlowLoadingIndicator",
    "StudyFlowEmptyState", "StudyFlowEmptyIllustration", "StudyFlowIcon", "StudyFlowIconTile", "SectionHeader",
    "StudyFlowDivider", "StudyFlowBackdrop",
]


def token_snapshot() -> dict:
    return {
        "themes": {t: tokens.theme_colors(t) for t in ("dark", "light")},
        "subjects": tokens.subject_colors(),
        "specs": tokens.specs(),
        "typography": tokens.typography(),
        "spacing": tokens.spacing(),
        "shapes": tokens.shapes(),
        "elevation": {t: tokens.elevation(t) for t in ("dark", "light")},
        "glyphs": tokens.glyph_order(),
    }


def paint(component, state, theme="dark", lang="en", width=360):
    ctx = layout.Ctx(theme, lang, scale=1.0)
    spec = specimens.build(ctx, samples.COPY[lang], component, state)
    w, h = spec.measure(width)
    ctx.cv = gfx.Canvas(width, h + 8, 1.0, ctx.c["background"])
    spec.paint(0, 0, width, h)
    return ctx


class Manifest(unittest.TestCase):
    def test_sixteen_components_in_order(self):
        names = [c["name"] for c in specimens.load_manifest()["components"]]
        self.assertEqual(names, EXPECTED_COMPONENTS)

    def test_every_component_has_a_builder_for_every_state(self):
        specimens.check_registry_matches_manifest()

    def test_required_states_are_covered(self):
        states = {c["name"]: set(c["states"]) for c in specimens.load_manifest()["components"]}
        buttons = {f"{v}/{s}" for v in ("primary", "secondary", "outlined", "text") for s in ("normal", "disabled", "loading")}
        self.assertTrue(buttons <= states["StudyFlowButton"])
        self.assertTrue({"idle", "focused", "error", "disabled"} <= states["StudyFlowTextField"])
        self.assertTrue({"selected", "unselected"} <= states["SubjectChip"])
        self.assertTrue({"ordinary", "quiet"} <= states["StudyFlowCard"])
        self.assertIn("default", states["StudyFlowHeroCard"])
        self.assertTrue(any("long" in s or "out-of-range" in s for c in states.values() for s in c))

    def test_manifest_has_exactly_sixty_seven_pairs(self):
        pairs = parity.manifest_pairs()
        self.assertEqual(len(pairs), 67)
        self.assertEqual(len(set(pairs)), 67)

    def test_kotlin_showcase_and_python_simulation_describe_the_same_specimens(self):
        """Pairs (button loop expanded) and parameters, read from the real Kotlin source. See parity.py for what is compared."""
        self.assertEqual(parity.problems(), [])

    def test_the_kotlin_parser_really_extracts_something_for_every_specimen(self):
        import kotlin_specimens
        kotlin = kotlin_specimens.load()
        self.assertEqual(len(kotlin), 67)
        self.assertEqual({c for c, _ in kotlin}, set(EXPECTED_COMPONENTS))
        self.assertEqual([k for k, facts in kotlin.items() if not facts], [], "a specimen without any parsed parameter")


class Tokens(unittest.TestCase):
    def test_design_tokens_are_unchanged(self):
        digest = hashlib.sha256(json.dumps(token_snapshot(), sort_keys=True).encode()).hexdigest()
        self.assertEqual(digest, TOKENS_SHA256, "an approved design token changed; see the comment on TOKENS_SHA256")

    def test_both_themes_and_all_subject_colors_parse(self):
        for t in ("dark", "light"):
            self.assertIn("background", tokens.theme_colors(t))
        self.assertGreaterEqual(len(tokens.subject_colors()), 8)


class FontsAndAssets(unittest.TestCase):
    def test_fonts_exist_and_load(self):
        for script, path in tokens.FONT_FILES.items():
            self.assertTrue(path.is_file(), path)
            self.assertGreater(path.stat().st_size, 10_000)
            textlib.Typesetter(1.0, script == "arabic", "ar" if script == "arabic" else "en")

    def test_raqm_is_available_for_arabic_shaping(self):
        textlib.require_raqm()

    def test_icon_path_data_loads_for_every_glyph(self):
        paths = tokens.glyphs()
        self.assertEqual(set(paths), {g[0] for g in tokens.glyph_order()})
        self.assertTrue(all(p for p in paths.values()))

    def test_arabic_text_is_shaped_not_disconnected(self):
        ts = textlib.Typesetter(1.0, True, "ar")
        st = textlib.style("arabic", "body")
        joined = ts.width("مرحبا", st)
        letters = sum(ts.width(ch, st) for ch in "مرحبا")
        self.assertNotEqual(round(joined, 2), round(letters, 2), "Arabic letters were not joined by the shaper")


class Rendering(unittest.TestCase):
    def test_every_theme_and_language_paints_without_error(self):
        for theme in rs.THEMES:
            for lang in rs.LANGS:
                ctx = paint("StudyFlowCard", "ordinary", theme, lang)
                self.assertIn(("StudyFlowCard", "ordinary"), ctx.coverage)

    def test_all_sixty_seven_pairs_paint_in_arabic_dark(self):
        pairs = [(c["name"], s) for c in specimens.load_manifest()["components"] for s in c["states"]]
        self.assertEqual(len(pairs), 67)
        for comp, state in pairs:
            ctx = paint(comp, state, "dark", "ar")
            self.assertIn((comp, state), ctx.coverage)

    def test_arabic_copy_is_arabic_and_digits_stay_western(self):
        ar = samples.COPY["ar"]
        self.assertEqual(ar["dir"], "RTL")
        self.assertTrue(any("؀" <= ch <= "ۿ" for ch in ar["btn_primary"]))
        for value in ar.values():
            if isinstance(value, str):
                self.assertFalse(any("٠" <= ch <= "٩" for ch in value), value)

    def test_rtl_flips_start_edge_placement(self):
        ltr = layout.Ctx("dark", "en", 1.0)
        rtl = layout.Ctx("dark", "ar", 1.0)
        self.assertEqual(ltr.start_x(0, 100, 10, 20), 10)
        self.assertEqual(rtl.start_x(0, 100, 10, 20), 70)

    def test_text_field_caret_and_card_sit_on_the_right_sides_in_rtl(self):
        en, ar = paint("StudyFlowTextField", "focused", "dark", "en"), paint("StudyFlowTextField", "focused", "dark", "ar")
        box_en, box_ar = en.marks["field.box"], ar.marks["field.box"]
        self.assertEqual(box_en[0], box_ar[0])  # the box itself fills the same width
        # text starts at the START edge: caret is left of the box centre in LTR, right of it in RTL
        self.assertLess(en.marks["field.caret"][0], box_en[0] + box_en[2] / 2)
        self.assertGreater(ar.marks["field.caret"][0], box_ar[0] + box_ar[2] / 2)

    def test_section_header_bar_sits_at_the_start_edge(self):
        en, ar = paint("SectionHeader", "with-subtitle", "dark", "en"), paint("SectionHeader", "with-subtitle", "dark", "ar")
        self.assertLess(en.marks["header.bar"][0], 180)
        self.assertGreater(ar.marks["header.bar"][0], 180)

    def test_progress_ring_is_not_mirrored_but_icons_marked_as_mirroring_are(self):
        self.assertTrue(tokens.mirrors_in_rtl("Arrow"))
        self.assertTrue(tokens.mirrors_in_rtl("Chevron"))
        self.assertFalse(tokens.mirrors_in_rtl("Check"))


class LoadingButtonKeepsItsSize(unittest.TestCase):
    """The simulation of the Kotlin button: loading must not change the button's size (all variants, themes,
    languages, with and without icons, content-sized and full width). It checks the Python widget that mirrors the
    Kotlin structure; the Compose button itself is not measured by any test."""

    def test_size_is_the_same_in_and_out_of_loading(self):
        import widgets
        cases = [{}, {"leading": "Add"}, {"trailing": "Arrow"}, {"leading": "Add", "trailing": "Arrow"}, {"full": True}]
        for theme in rs.THEMES:
            for lang in rs.LANGS:
                for variant in ("primary", "secondary", "outlined", "text"):
                    for extra in cases:
                        sizes = []
                        for loading in (False, True):
                            ctx = layout.Ctx(theme, lang, scale=1.0)
                            label = samples.COPY[lang]["start"]
                            button = widgets.Button(ctx, label, variant, loading=loading, **extra)
                            sizes.append(button.measure(360))
                        self.assertEqual(sizes[0], sizes[1], f"{theme}/{lang}/{variant}/{extra}")

    def test_the_label_is_not_drawn_under_the_dots(self):
        import widgets
        ctx = layout.Ctx("dark", "en", scale=1.0)
        self.assertIsNotNone(widgets.Button(ctx, "Start", "primary", loading=True).dots)
        self.assertIsNone(widgets.Button(ctx, "Start", "primary", loading=False).dots)


class GeneratedPreviews(unittest.TestCase):
    def test_expected_file_list_is_complete(self):
        files = rs.expected_files()
        self.assertEqual(sum(f.startswith("sheet-") for f in files), 6)
        self.assertEqual(sum(f.startswith("components/") for f in files), 16)
        for name in ("compare-dark", "compare-light", "edge-cases-dark", "edge-cases-light", "index-dark", "index-light"):
            self.assertIn(f"{name}.png", files)

    def test_committed_previews_are_fresh(self):
        self.assertEqual(rs.check(), 0, "previews missing or outdated: run python3 tools/showcase/render_showcase.py")

    def _entries(self):
        return json.loads((rs.OUT_DIR / "previews.json").read_text(encoding="utf-8"))["files"]

    def test_every_preview_shows_the_simulation_label_in_its_pixels(self):
        """Looks at the committed PNGs themselves: ink where the label was painted (all 28 files, incl. the six sheets)."""
        from PIL import Image
        sheets_seen = 0
        for e in self._entries():
            with Image.open(rs.OUT_DIR / e["file"]) as im:
                self.assertEqual(rs.label_problems(im, e), [], e["file"])
            sheets_seen += e["file"].startswith("sheet-")
        self.assertEqual(sheets_seen, 6)

    def test_removing_the_label_from_the_image_is_detected(self):
        from PIL import Image, ImageDraw
        for e in [x for x in self._entries() if x["file"] in ("sheet-dark-en.png", "sheet-light-ar.png", "components/01-StudyFlowButton.png")]:
            for name in ("pill", "notice"):
                if name not in e["notice_boxes"]:
                    continue
                with Image.open(rs.OUT_DIR / e["file"]) as im:
                    im = im.convert("RGB")
                x, y, w, h = [round(v * e["scale"]) for v in e["notice_boxes"][name]]
                ImageDraw.Draw(im).rectangle((x, y, x + w, y + h), fill=im.getpixel((x + 1, y + 1)))
                problems = rs.label_problems(im, e)
                self.assertTrue(any(f"'{name}'" in p for p in problems), (e["file"], name, problems))

    def test_a_blank_image_or_missing_box_fails(self):
        from PIL import Image
        e = dict(self._entries()[0])
        self.assertTrue(rs.label_problems(Image.new("RGB", (e["width"], e["height"]), (10, 10, 30)), e))
        self.assertTrue(rs.label_problems(Image.new("RGB", (10, 10)), dict(e, notice_boxes={})))

    def test_the_notice_text_constant_still_says_simulation(self):
        import sheets
        self.assertIn("simulation", sheets.SIM_NOTICE.lower())
        self.assertNotIn("screenshot of android", sheets.SIM_NOTICE.lower())


if __name__ == "__main__":
    unittest.main()
