# Component showcase (Milestone 6)

A way to look at every reusable StudyFlow component, in every state, without an Android phone or emulator.
There are two parts, and they are different kinds of evidence:

| Part | What it is | What it proves |
| --- | --- | --- |
| **Compose showcase** (debug builds only) | A screen of the **real** Kotlin components. | Nothing yet by itself: it compiles in CI, but nobody has run it. It is how the owner will look at the real thing once a device is available. |
| **Python preview simulation** | PNGs drawn with Pillow from the real tokens, fonts and icon paths. | That the design inputs render sensibly in dark/light and en/fr/ar-RTL. **It is a simulation, not an Android screenshot.** |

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
python3 -I -m unittest discover -s tools/showcase/tests -v
```

Every number comes from the Kotlin sources (`StudyFlowColors.kt`, `StudyFlowTypography.kt`, `StudyFlowDimensions.kt`,
`ComponentSpecs.kt`, `GlyphPaths.kt`, `Icons.kt`) and the two variable font files; nothing is retyped in Python
(`tools/showcase/tokens.py` parses them and fails if a parse finds nothing). `--check` compares a hash of those inputs, the
tool itself and `manifest.json` with the one stored in `previews.json`, so changing a token, a font or the tool without
regenerating fails CI. PNG bytes are not hashed (they can differ slightly between Pillow/FreeType versions); presence, validity
and image size are checked instead.

## 2. The Compose showcase (debug builds only)

Open a **debug** build and tap **Component showcase** in the debug panel at the bottom of the home screen. The screen has
switches for Dark/Light and EN/FR/AR (Arabic also flips the layout direction to RTL), a section filter, and one specimen
per (component, state), captioned `Component · state`. Back or **Close** returns to the app.

Code: `app/src/debug/java/com/studyflow/app/ui/debug/showcase/` (`ComponentShowcase.kt` screen, `ShowcaseSpecimens.kt` the
specimens, `ShowcaseCopy.kt` the en/fr/ar sample copy). It uses the real components and `StudyFlowTheme`.

**Release exclusion.** The code is in the `debug` source set only; `src/release` keeps its empty `DebugOverlay` stub and
`MainActivity` is unchanged. This is enforced three ways: `ComponentShowcaseSourceSetTest` (no showcase code or assets in
`src/main` or `src/release`), CI's `verify_release_has_no_debug_tools.py` (checks the built APKs' dex files for four showcase
strings: found in debug, absent in release), and the release APK build itself.

## 3. What is covered

16 components, 67 (component, state) specimens, identical in Kotlin and Python (`tools/showcase/manifest.json` is the single
list; `ComponentShowcaseParityTest` and the Python tests fail if either side differs).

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

- It is **not** a Compose render. Gradients, shadows, the sweep ring, text metrics and anti-aliasing are re-drawn by hand and may differ from a device.
- It does not check touch targets, ripples, focus handling, keyboard behavior, TalkBack, font-scale or animation (the loading dots are drawn still).
- Python layout is its own implementation of the layout rules; a Compose layout bug would not show up in it.
- The Kotlin showcase is compiled and linted by CI but has not been run on any device. The unit tests check source structure and manifest parity, not pixels.

## 5. Adding a component (or a state)

1. Add the component in `ui/components/`, with its constants in `ComponentSpecs.kt` and its documentation in `docs/components.md`.
2. Add it to `tools/showcase/manifest.json` (`components`, `placement`, and `edgeStates` if it has edge cases).
3. Python: add a widget in `widgets.py` if needed and a builder in `specimens.py` with `@reg("Component", "state")`.
4. Kotlin: add `entry("section", "Component", "state") { copy -> ... }` in `ShowcaseSpecimens.kt`; add any new sample copy to both `tools/showcase/samples.py` and `ShowcaseCopy.kt` for all three languages.
5. Regenerate (`render_showcase.py`), commit `docs/showcase/`, and run the Python tests. If the component count changes, update the expected list in `tools/showcase/tests/test_showcase.py`.
6. If you intentionally change an approved design token, regenerate the previews and update `TOKENS_SHA256` in the same test; that constant exists so tokens cannot change by accident.
