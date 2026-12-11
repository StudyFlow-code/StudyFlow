"""Mutation tests for the Kotlin/Python/manifest parity check.

Each test breaks ONE thing (a copy of the Kotlin file in a temp dir, the manifest dict in memory, or the Python side
via an argument) and asserts that parity.problems() reports it. The un-mutated inputs must report nothing. The real
files in the repository are never modified.
"""
import copy
import re
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

import kotlin_specimens  # noqa: E402
import parity  # noqa: E402
import specimens  # noqa: E402

KOTLIN = kotlin_specimens.SPECIMENS_KT.read_text(encoding="utf-8")


class Base(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self._tmp.cleanup)

    def kotlin(self, source: str) -> Path:
        path = Path(self._tmp.name) / "ShowcaseSpecimens.kt"
        path.write_text(source, encoding="utf-8")
        return path

    def mutate(self, old: str, new: str, count: int = 1) -> Path:
        self.assertEqual(KOTLIN.count(old), count, f"mutation anchor {old!r} must occur {count}x in the real file")
        return self.kotlin(KOTLIN.replace(old, new))

    def assertReports(self, found, *fragments):
        text = "\n".join(found)
        for fragment in fragments:
            self.assertIn(fragment, text)


class Unmutated(Base):
    def test_real_inputs_report_nothing(self):
        self.assertEqual(parity.problems(), [])
        self.assertEqual(parity.problems(self.kotlin(KOTLIN)), [])


class KotlinPairs(Base):
    def test_deleting_a_state_is_detected(self):
        a = KOTLIN.index('    entry("structure", "StudyFlowDivider", "start-inset")')
        b = KOTLIN.index('    entry("structure", "StudyFlowBackdrop"')
        self.assertReports(parity.problems(self.kotlin(KOTLIN[:a] + KOTLIN[b:])), "Kotlin has no specimen for StudyFlowDivider / start-inset")

    def test_renaming_a_state_is_detected_both_ways(self):
        found = parity.problems(self.mutate('"StudyFlowDivider", "start-inset"', '"StudyFlowDivider", "inset-x"'))
        self.assertReports(found, "Kotlin has no specimen for StudyFlowDivider / start-inset", "Kotlin has StudyFlowDivider / inset-x")

    def test_renaming_a_component_is_detected(self):
        found = parity.problems(self.mutate('"StudyFlowBackdrop", "sample"', '"StudyFlowBackdrop2", "sample"'))
        self.assertReports(found, "no specimen for StudyFlowBackdrop / sample", "StudyFlowBackdrop2 / sample")

    def test_removing_a_whole_component_is_detected(self):
        a = KOTLIN.index('    entry("structure", "StudyFlowBackdrop"')
        b = KOTLIN.index("\n}\n", a)
        self.assertReports(parity.problems(self.kotlin(KOTLIN[:a] + KOTLIN[b:])), "no specimen for StudyFlowBackdrop / sample")

    def test_removing_a_button_loop_variant_loses_three_states(self):
        found = parity.problems(self.mutate('        "text" to ButtonVariant.Text,\n', ""))
        self.assertReports(found, "text/normal", "text/disabled", "text/loading")

    def test_an_extra_kotlin_specimen_is_detected(self):
        extra = '    entry("cards", "StudyFlowCard", "brand-new") { StudyFlowProgressBar(0f) }\n'
        anchor = '    entry("cards", "StudyFlowCard", "quiet")'
        found = parity.problems(self.mutate(anchor, extra + anchor))
        self.assertReports(found, "StudyFlowCard / brand-new, which is not in manifest.json")

    def test_a_duplicate_kotlin_specimen_raises(self):
        anchor = '    entry("cards", "StudyFlowCard", "quiet")'
        with self.assertRaises(ValueError):
            parity.problems(self.mutate(anchor, anchor + ' { }\n' + anchor))


class KotlinParameters(Base):
    def test_changed_progress_value(self):
        self.assertReports(parity.problems(self.mutate("StudyFlowProgressBar(0.62f)", "StudyFlowProgressBar(0.72f)")),
                           "StudyFlowProgressBar / partial: parameters differ", "num:0.72", "num:0.62")

    def test_changed_subject_color(self):
        self.assertReports(parity.problems(self.mutate('c["p_long_sub"], accentColor = subject(3)', 'c["p_long_sub"], accentColor = subject(2)')),
                           "StudyFlowProgressCard / long-title: parameters differ", "subject:3")

    def test_changed_glyph(self):
        self.assertReports(parity.problems(self.mutate("StudyFlowGlyph.Plan, tint = StudyFlowTheme.colors.primary) } },", "StudyFlowGlyph.Book, tint = StudyFlowTheme.colors.primary) } },")),
                           "StudyFlowEmptyState / icon-tile: parameters differ", "glyph:Plan")

    def test_changed_copy_key(self):
        self.assertReports(parity.problems(self.mutate('c["p_long"]', 'c["p_title"]')), "StudyFlowProgressCard / long-title: parameters differ", "copy:p_long")

    def test_dropped_disabled_flag(self):
        found = parity.problems(self.mutate("SubjectChip(c.subjects[1], subject(1), enabled = false, onClick = noop)", "SubjectChip(c.subjects[1], subject(1), onClick = noop)"))
        self.assertReports(found, "SubjectChip / disabled: parameters differ", "flag:disabled")

    def test_dropped_loading_flag_in_the_button_loop(self):
        found = parity.problems(self.mutate("loading = true, loadingDescription", "loading = false, loadingDescription", count=1))
        self.assertReports(found, "loading")
        self.assertEqual(len([line for line in found if "parameters differ" in line]), 4)  # all four variants share the loop

    def test_tappable_card_losing_its_onclick(self):
        found = parity.problems(self.mutate("StudyFlowCard(modifier = Modifier.fillMaxWidth(), onClick = noop)", "StudyFlowCard(modifier = Modifier.fillMaxWidth())"))
        self.assertReports(found, "StudyFlowCard / tappable: parameters differ", "flag:tappable")

    def test_helper_expansion_catches_a_change_inside_a_helper(self):
        found = parity.problems(self.mutate('ListRow(c["row1"], StudyFlowGlyph.Book, 0)', 'ListRow(c["row2"], StudyFlowGlyph.Book, 0)'))
        self.assertReports(found, "StudyFlowDivider / default: parameters differ")


class ManifestSide(Base):
    def manifest(self):
        return copy.deepcopy(specimens.load_manifest())

    def component(self, manifest, name):
        return next(c for c in manifest["components"] if c["name"] == name)

    def test_removing_a_state_from_the_manifest_is_detected(self):
        m = self.manifest()
        self.component(m, "StudyFlowButton")["states"].remove("with-icons")
        found = parity.problems(manifest=m)
        self.assertReports(found, "Kotlin has StudyFlowButton / with-icons, which is not in manifest.json",
                           "Python builders has StudyFlowButton / with-icons, which is not in manifest.json")

    def test_renaming_a_state_in_the_manifest_is_detected(self):
        m = self.manifest()
        states = self.component(m, "SectionHeader")["states"]
        states[states.index("long-title")] = "very-long-title"
        self.assertReports(parity.problems(manifest=m), "no specimen for SectionHeader / very-long-title", "SectionHeader / long-title, which is not in manifest.json")

    def test_removing_a_component_from_the_manifest_is_detected(self):
        m = self.manifest()
        m["components"] = [c for c in m["components"] if c["name"] != "StudyFlowIcon"]
        self.assertReports(parity.problems(manifest=m), "StudyFlowIcon / all-glyphs, which is not in manifest.json")

    def test_a_state_listed_twice_in_the_manifest_is_detected(self):
        m = self.manifest()
        self.component(m, "SubjectChip")["states"].append("selected")
        self.assertReports(parity.problems(manifest=m), "lists a (component, state) twice")

    def test_adding_a_state_only_to_the_manifest_is_detected(self):
        m = self.manifest()
        self.component(m, "StudyFlowDivider")["states"].append("vertical")
        self.assertReports(parity.problems(manifest=m), "Kotlin has no specimen for StudyFlowDivider / vertical", "Python builders has no specimen for StudyFlowDivider / vertical")


class PythonSide(Base):
    def test_a_missing_python_builder_is_detected(self):
        builders = set(specimens.BUILDERS) - {("SubjectChip", "long-label")}
        self.assertReports(parity.problems(builders=builders), "Python builders has no specimen for SubjectChip / long-label")

    def test_a_python_builder_with_a_different_parameter_is_detected(self):
        def drifted(component, state):
            facts = specimens.facts_of(component, state)
            return facts | {"num:0.5"} if (component, state) == ("StudyFlowProgressRing", "partial") else facts
        found = parity.problems(facts_of=drifted)
        self.assertReports(found, "StudyFlowProgressRing / partial: parameters differ", "Python only: ['num:0.5']")
        self.assertEqual(len(found), 1)

    def test_python_builders_record_facts_from_real_execution(self):
        facts = specimens.facts_of("StudyFlowProgressCard", "tappable")
        self.assertEqual(facts, {"copy:p2_title", "copy:p2_sub", "num:0.4", "subject:2", "glyph:Focus", "flag:tappable"})


if __name__ == "__main__":
    unittest.main()
