# Component showcase (Milestone 6)

A way to look at every reusable StudyFlow component, in every state, without an Android phone or emulator.
There are two parts, and they are different kinds of evidence:

| Part | What it is | What it proves |
| --- | --- | --- |
| **Compose showcase** (debug builds only) | A screen of the **real** Kotlin components. | Nothing yet by itself: it compiles in CI, but nobody has run it. It is how the owner will look at the real thing once a device is available. |
| **Python preview simulation** | PNGs drawn with Pillow from the real tokens, fonts and icon paths. | That the design inputs render sensibly in dark/light and en/fr/ar-RTL. **It is a simulation, not an Android screenshot, and it is not pixel-identical to Compose.** |

How closely the two agree, in four separate levels (do not read one as another):

1. **Names and states match**: the same 16 components and 67 (component, state) pairs. Machine-checked (see section 3).
2. **Parameters match**: each Python specimen asks for the same sample-copy keys, progress values, glyphs, subject colors and flags as the Kotlin one. Machine-checked from the Kotlin source for the facets listed in section 3, **not** for sizes, paddings or modifiers.
3. **Python/Pillow approximates the visuals**: gradients, shadows, the sweep ring, text metrics, the blinking caret and the loading animation are re-drawn by hand and will differ from a device.
4. **Actual Android Compose rendering is unverified**: nobody has run the Kotlin showcase on a device or emulator.

No emulator was started, downloaded or configured for this milestone, and none is used in CI.

## 1. Looking at the previews (no Android needed)

All PNGs are in [`docs/showcase/`](showcase/) and listed, with sizes, in `docs/showcase/previews.json`. On an iPhone, open the
repository on github.com, go to `docs/showcase/` and tap a file; or open the pull request, "Files changed", and tap "View file".

| File | What it shows |
| --- | --- |
| `sheet-{dark,light}-{en,fr,ar}.png` | The complete showcase sheet, all 16 components and every state, in one language and theme (6 files). |
| `components/NN-ComponentName.png` | One board per component, all its states, dark and light, English, French and Arabic (16 files, `01-StudyFlowButton.png` to `16-StudyFlowBackdrop.png`). |
| `compare-{dark,light}.png` | The same specimens side by side in English, French and Arabic RTL. |
| `edge-cases-{dark,light}.png` | Long labels, long copy, out-of-range progress, in the three languages. |
| `index-{dark,light}.png` | Index and legend: what each section is, and how to read the sheets. |

Reading a plate: the small caption under each specimen is `state · note`. Captions and page chrome are always English and
left to right, because they are documentation; only the specimens switch language and direction. In Arabic the specimen is
genuinely right-to-left (shaped, reordered text; arrows and chevrons mirrored; fields, chips and rows flowing from the right;
progress bars growing from the right). The progress **ring is not mirrored**, which matches the Kotlin component.
Sample copy is for judging layout only; product translations belong to the localization milestone.

### Generating them

```
pip install "pillow>=11,<14"        # needs Raqm and FriBiDi (Ubuntu: apt install libfribidi0 libraqm0)
python3 tools/showcase/render_showcase.py            # writes docs/showcase/*.png and previews.json (about 30 s)
python3 tools/showcase/render_showcase.py --check    # fails if previews are missing or outdated
python3 -I -m unittest discover -s tools/showcase/tests -v      # simulator, parity and mutation tests
python3 -I -m unittest discover -s .github/scripts/tests -v     # tests of the release-APK checker
python3 tools/showcase/parity.py                                # prints any Kotlin/Python/manifest difference
```

CI runs the same commands in a virtual environment with exactly one dependency, `pillow==13.0.0` (the version the previews were generated and tested with), using `python -I`. The job summary lists the interpreter, Python and Pillow versions, and the Raqm/FriBiDi/HarfBuzz versions.

Every number comes from the Kotlin sources (`StudyFlowColors.kt`, `StudyFlowTypography.kt`, `StudyFlowDimensions.kt`,
`ComponentSpecs.kt`, `GlyphPaths.kt`, `Icons.kt`) and the two variable font files; nothing is retyped in Python
(`tools/showcase/tokens.py` parses them and fails if a parse finds nothing). `--check` compares a hash of those inputs, the
tool itself and `manifest.json` with the one stored in `previews.json`, so changing a token, a font or the tool without
regenerating fails CI. PNG bytes are not hashed (they can differ slightly between Pillow/FreeType versions); presence, validity,
image size and the visible simulation label are checked instead. The label check looks at the PNG's pixels: `previews.json` records
where the "SIMULATION · not an Android screenshot" pill and the notice paragraph were painted, and `--check` (and a test, for all
28 files including the six sheets) requires clearly visible ink there. Removing the label from the renderer fails generation, and
erasing it from a PNG fails `--check`. A hand-edited PNG that keeps the label and the image size would still pass.

## 2. The Compose showcase (debug builds only)

Open a **debug** build and tap **Component showcase** in the debug panel at the bottom of the home screen. The screen has
switches for Dark/Light and EN/FR/AR (Arabic also flips the layout direction to RTL), a section filter, and one specimen
per (component, state), captioned `Component · state`. Back or **Close** returns to the app.

Code: `app/src/debug/java/com/studyflow/app/ui/debug/showcase/` (`ComponentShowcase.kt` screen, `ShowcaseSpecimens.kt` the
specimens, `ShowcaseCopy.kt` the en/fr/ar sample copy). It uses the real components and `StudyFlowTheme`.

**Release exclusion.** The code is in the `debug` source set only; `src/release` keeps its empty `DebugOverlay` stub and
`MainActivity` is unchanged. This is enforced three ways: `ComponentShowcaseSourceSetTest` (no showcase code or assets in
`src/main` or `src/release`), CI's `verify_release_has_no_debug_tools.py` and the release APK build itself. The script scans every
entry of both APKs (dex, resources, assets, anything), as UTF-8 and UTF-16, for 11 markers: the debug panel, screen and motion demo titles, the
"Component showcase" button, sample copy in English, French and Arabic, the package path `ui/debug/showcase/` and three class names;
it also fails on any entry whose name contains "showcase". Every marker must be found in the debug APK (so the check is not vacuous)
and none in release. Its own tests (`.github/scripts/tests`) build fake APKs with leaks in a second dex, an asset, a UTF-16 resource
string pool and an entry name, and a unit test checks that each marker literally exists in the debug sources. Limits: R8 renames and
removes classes in release, so the strings are the strong signal; a leak sharing none of these strings would not be caught here.

**Motion demo.** The **Motion demo** chip shows the motion tokens and the animated components under a chosen
motion policy (see [`motion.md`](motion.md)). It is separate from the specimens and is not simulated in Python.

## 3. What is covered

16 components, 67 (component, state) specimens (`tools/showcase/manifest.json` is the single list of names and states).

**What is machine-checked, and where**

| Check | Where | Detects |
| --- | --- | --- |
| manifest lists exactly 16 components and 67 distinct pairs | Python tests, `ComponentShowcaseParityTest` | a component or state removed from or added to the manifest |
| Kotlin `Specimens` has exactly the manifest's 67 pairs | `ComponentShowcaseParityTest` (runs in CI, needs the Android toolchain) | a state removed or renamed in Kotlin |
| the Kotlin source has exactly the manifest's pairs, with the button variants loop expanded | `parity.py` via the Python tests (runs anywhere) | the same, without Gradle |
| Python builders have exactly the manifest's pairs | `parity.py` | a missing or extra Python builder |
| each pair's parameters (facts below) are equal in Kotlin and Python | `parity.py` | a changed value, subject color, glyph, copy key or flag on either side |
| mutation tests: the checks above are run against deliberately broken copies (state deleted, renamed, loop variant removed, value/subject/glyph/copy key/flag changed, manifest edited) | `tests/test_parity_mutations.py` | a check that has silently stopped working |

The facts compared per specimen are: sample-copy keys, subject-label indices, float literals (progress values), explicit
`StudyFlowGlyph`s, subject-color indices, and the flags disabled, loading, selected, quiet, large, tappable, static, multi-line,
clearable, error, focused, start inset, illustration, full width and button variant. The Python side records them while it
builds each specimen (it does not declare them separately); the Kotlin side is read from `ShowcaseSpecimens.kt` by a small
text parser (`kotlin_specimens.py`) that raises on anything it does not understand. Some Kotlin arguments are accessibility
text (`loadingDescription`, `clearDescription`): the Python side reads the same sample-copy key but cannot draw it.

**What is not checked**: dp sizes, paddings, modifiers, element order, typography roles, text colors and anything that is
only a matter of how Compose draws. Those were aligned by hand when the Python builders were rewritten to mirror the Kotlin
entries, and they can drift without a test noticing. Python-only documentation (the caption under each specimen, the glyph
names under the icon grid, the LTR/RTL pair of rows in the mirroring table) has no Kotlin counterpart on purpose.

| Component | States |
| --- | --- |
| StudyFlowButton | primary / secondary / outlined / text, each normal, disabled, loading; with icons; full width; long label |
| StudyFlowHeroCard | default, long content |
| StudyFlowCard | ordinary, quiet, tappable, long content |
| StudyFlowTextField | idle, filled + clearable, focused, error, disabled, multi-line, leading icon, long value |
| SubjectChip | unselected, selected, disabled, static label, all subject colors, long label |
| StudyFlowProgressBar | empty, partial, complete, subject color, out of range (below 0, above 1, NaN) |
| StudyFlowProgressRing | empty, partial, complete, custom center |
| StudyFlowProgressCard | with icon, no icon, tappable, long title |
| StudyFlowLoadingIndicator | default, with label |
| StudyFlowEmptyState | illustration + action, icon tile, long copy |
| StudyFlowEmptyIllustration | default |
| StudyFlowIcon | all 16 glyphs, RTL mirroring, sizes and tints |
| StudyFlowIconTile | default, large, subject tints |
| SectionHeader | title only, with subtitle, with action, long title |
| StudyFlowDivider | default, start inset |
| StudyFlowBackdrop | sample |

## 4. What the simulation cannot verify

- It is **not** a Compose render and is **not** pixel-identical to one. Gradients, shadows, the sweep ring, text metrics and anti-aliasing are re-drawn by hand and may differ from a device.
- It does not check touch targets, ripples, focus handling, keyboard behavior, TalkBack, font-scale or animation (the loading dots are drawn still).
- Python layout is its own implementation of the layout rules; a Compose layout bug would not show up in it.
- Equal specimen parameters (section 3) mean "the same specimen was asked for", not "it looks the same". Sizes and paddings are not compared.
- The Kotlin showcase is compiled and linted by CI but has not been run on any device. The unit tests check source structure and manifest parity, not pixels.
- The release-APK check (below) looks for strings and identifiers; it cannot prove the absence of a leak that shares none of them.

## 5. Adding a component (or a state)

1. Add the component in `ui/components/`, with its constants in `ComponentSpecs.kt` and its documentation in `docs/components.md`.
2. Add it to `tools/showcase/manifest.json` (`components`, `placement`, and `edgeStates` if it has edge cases).
3. Kotlin first (it is the source of truth): add `entry("section", "Component", "state") { copy -> ... }` in `ShowcaseSpecimens.kt`; add any new sample copy to both `tools/showcase/samples.py` and `ShowcaseCopy.kt` for all three languages. Keep parameters visible in the entry (a loop or helper hides them from the parser unless it is one the parser expands, see `kotlin_specimens.py`).
4. Python: add a widget in `widgets.py` if needed and a builder in `specimens.py` with `@reg("Component", "state")` that mirrors the Kotlin entry (pass glyphs through `_g`, subject colors through `_subject`; widgets record the rest).
5. Run `python3 tools/showcase/parity.py`; it names every pair or parameter that differs. Then regenerate (`render_showcase.py`), commit `docs/showcase/`, and run the Python tests. If the component or state count changes, update the pinned numbers (16 and 67) in `tools/showcase/tests/test_showcase.py` and `ComponentShowcaseParityTest.kt`.
6. If you intentionally change an approved design token, regenerate the previews and update `TOKENS_SHA256` in the same test; that constant exists so tokens cannot change by accident.
