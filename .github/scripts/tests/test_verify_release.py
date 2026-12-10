"""Tests for verify_release_has_no_debug_tools.py, using small fake APKs (zip files). Run:
    python3 -m unittest discover -s .github/scripts/tests -v
No Android SDK needed; this checks the checker, not a real build."""
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
import verify_release_has_no_debug_tools as v  # noqa: E402

ROOT = HERE.parents[2]
DEBUG_SRC = ROOT / "app/src/debug/java/com/studyflow/app/ui/debug"


def apk(tmp: Path, name: str, entries: dict) -> str:
    path = tmp / name
    with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as z:
        for entry, data in entries.items():
            z.writestr(entry, data)
    return str(path)


def everything() -> bytes:
    return "\n".join(v.TEXT_MARKERS.values()).encode("utf-8")


class Markers(unittest.TestCase):
    def test_every_marker_literally_exists_in_the_debug_sources(self):
        """A marker that no longer exists in the sources would make the positive control fail or, worse, rot."""
        sources = "\n".join(p.read_text(encoding="utf-8") for p in DEBUG_SRC.rglob("*.kt"))
        for name, text in v.TEXT_MARKERS.items():
            if name.startswith("showcase package path"):
                self.assertTrue((DEBUG_SRC / "showcase").is_dir())
            elif name.startswith("showcase class"):
                self.assertTrue(any(p.name.startswith(text.removesuffix("Kt")) for p in (DEBUG_SRC / "showcase").glob("*.kt")), name)
            else:
                self.assertIn(text, sources, name)

    def test_there_are_markers_for_english_french_and_arabic_copy(self):
        for lang in ("(en)", "(fr)", "(ar)"):
            self.assertTrue(any(lang in n for n in v.TEXT_MARKERS), lang)

    def test_marker_set_is_not_tiny(self):
        self.assertGreaterEqual(len(v.TEXT_MARKERS), 8)


class Scanner(unittest.TestCase):
    def setUp(self):
        self._t = tempfile.TemporaryDirectory()
        self.tmp = Path(self._t.name)
        self.addCleanup(self._t.cleanup)
        self.debug = apk(self.tmp, "debug.apk", {"classes.dex": everything(), "AndroidManifest.xml": b"x"})
        self.clean = apk(self.tmp, "clean.apk", {"classes.dex": b"nothing here", "resources.arsc": b"nothing"})

    def leaks(self, entries: dict):
        rel = apk(self.tmp, "release.apk", entries)
        return [n for n, where in v.scan(rel).items() if where]

    def run_main(self, debug: str, release: str) -> int:
        argv, sys.argv = sys.argv, ["verify", debug, release]
        try:
            return v.main()
        finally:
            sys.argv = argv

    def test_clean_release_and_complete_debug_pass(self):
        self.assertEqual(self.run_main(self.debug, self.clean), 0)

    def test_each_marker_alone_in_dex_fails(self):
        for name, text in v.TEXT_MARKERS.items():
            with self.subTest(name):
                self.assertEqual(self.leaks({"classes.dex": text.encode()}), [name])

    def test_marker_in_second_dex_fails(self):
        self.assertTrue(self.leaks({"classes.dex": b"ok", "classes2.dex": b"DEBUG component showcase"}))

    def test_marker_in_an_asset_fails(self):
        self.assertIn("showcase screen title", self.leaks({"classes.dex": b"ok", "assets/notes.txt": b"DEBUG component showcase"}))

    def test_marker_in_a_resource_string_pool_utf16_fails(self):
        self.assertIn("showcase button label", self.leaks({"resources.arsc": "Component showcase".encode("utf-16-le")}))

    def test_arabic_and_french_copy_in_an_asset_fail(self):
        self.assertIn("showcase sample copy (ar)", self.leaks({"assets/ar.json": v.TEXT_MARKERS["showcase sample copy (ar)"].encode()}))
        self.assertIn("showcase sample copy (fr)", self.leaks({"assets/fr.json": v.TEXT_MARKERS["showcase sample copy (fr)"].encode()}))

    def test_showcase_class_identifier_alone_fails(self):
        self.assertTrue(self.leaks({"classes.dex": b"Lcom/studyflow/app/ui/debug/showcase/ShowcaseSpecimensKt;"}))

    def test_an_entry_name_containing_showcase_fails_even_if_empty(self):
        self.assertIn("entry name contains showcase", self.leaks({"classes.dex": b"ok", "res/raw/showcase_data.bin": b"\x00"}))

    def test_main_reports_failure_for_leaking_release(self):
        leaking = apk(self.tmp, "leak.apk", {"assets/x": b"DEBUG language"})
        self.assertEqual(self.run_main(self.debug, leaking), 1)

    def test_debug_apk_missing_a_marker_fails_the_positive_control(self):
        weak_debug = apk(self.tmp, "weak.apk", {"classes.dex": b"DEBUG language"})
        self.assertEqual(self.run_main(weak_debug, self.clean), 1)


if __name__ == "__main__":
    unittest.main()
