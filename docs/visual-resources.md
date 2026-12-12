# Visual resources considered (Phase 1, Milestone 5 design pass)

Goal: a premium, atmospheric look without paid assets, heavy libraries or WebViews. This page records what was
looked at, the license, the size, and why it was used or not. Facts about licenses and sizes were read from the
package registries and project pages on 2026-12-08 and should be re-checked when something is added.

## Decision in one paragraph

Icons come from **Lucide** (ISC), copied as 16 path strings (about 3 KB) with no icon library. Everything else
that makes the look (backdrop glows, wave lines, featured card, tiles, progress ring, empty-state illustration,
loading dots) is drawn natively in Jetpack Compose from the existing color tokens. No animation, 3D or
illustration library was added: the components do not need one, and each would cost size, a dependency or both.

## Icons

| Resource | License | Size | Decision |
|---|---|---|---|
| **Lucide** 1.89.0 (npm `lucide-static`, 2,506 SVG icons) | ISC; icons derived from Feather also MIT | 60 MB unpacked on npm (not shipped); 16 icons = 3,217 bytes of Kotlin | **Used.** Consistent 24-unit line style with rounded caps, matching the reference's outline icons. Permissive license; only the notice must be kept (done, also inside the app). Each glyph is plain path data, so no dependency. |
| Phosphor (`@phosphor-icons/core` 2.1.1) | MIT | 6.5 MB unpacked on npm | Not used. Good quality with several weights, but a second icon style next to Lucide would only add choice, not quality. A fine fallback if an icon is missing from Lucide. |
| Tabler Icons (`@tabler/icons` 3.56.0) | MIT | 12.6 MB unpacked on npm | Not used. Same reason as Phosphor; the stroke style is slightly heavier. |
| Material Symbols (`material-symbols` 0.50.0) | Apache-2.0 | 13.1 MB unpacked on npm | Not used. It is the stock Android look, which is exactly what the design pass moves away from. |

How the icons get into the app: `third_party/lucide/icons/*.svg` (unchanged originals) ->
`tools/icons/generate_lucide_icons.py` -> `ui/components/GlyphPaths.kt` -> drawn by `StudyFlowIcon` with
Compose's own `PathParser` as rounded strokes. CI re-runs the script with `--check`. To add an icon: copy its SVG
into `third_party/lucide/icons/`, add it to `GLYPHS` in the script and to `StudyFlowGlyph`, regenerate.

## Animation

| Resource | License | Size | Decision |
|---|---|---|---|
| **Lottie** (`com.airbnb.android:lottie` 6.6.0, plus `lottie-compose`) | Apache-2.0 | core aar 426,435 bytes (compose artifact comes on top) | Not used in components. Lottie is good for illustrated moments, but nothing here needs it, and every animation file would also need its own license check. Reconsider for onboarding or a celebration moment (Milestone 7 motion). |
| **Rive** (`app.rive:rive-android`) | MIT | aar 8.1 MB (version 10.5.1; it ships native code) | Not used. About 8 MB for effects that plain Compose draws is out of proportion on a free, small app, and it adds native libraries. |
| Compose's own animation (`androidx.compose.animation.core`) | Apache-2.0, already a dependency | 0 extra | **Used** for the loading dots and the short component transitions of Milestone 7 (see `motion.md`). All of them follow the motion policy. |

## Atmosphere, depth and effects

| Resource | Decision |
|---|---|
| Blur / glass libraries (for example Haze) | Not used, as decided in Phase 1: real blur costs frame time on ordinary phones and the surfaces read as glass without it. |
| Radial gradients, wave paths, a faint top-corner light (`Brush.radialGradient`, `Path`) | **Used.** A few gradients drawn once per frame, no blur, no bitmaps, no new dependency. |
| WebView for visual effects | Not used (and a source test forbids it in the components). |

## 3D and illustration

No third-party illustration or 3D pack was adopted. The empty-state picture is an original vector drawing
(`StudyFlowEmptyIllustration`) made of color tokens, so it works in light and dark themes and needs no license.
I did not evaluate individual 3D models or illustration packs in depth: for ordinary controls they would only add
weight and a license to track. 3D remains welcome for onboarding and special moments; when that milestone comes,
each asset must be verified for license and size first.

## Compose component libraries and design systems

No open-source Compose component library was adopted: the quality gain over the project's own components was
not worth a dependency, and the components must keep the StudyFlow tokens, Arabic RTL behaviour and the
accessibility rules that the unit tests check. The reference image was used for creative direction only
(atmospheric navy, translucent surfaces with fine outlines, thick gradient ring, outline icons, an illustrated
empty state), not copied.
