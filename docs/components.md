# StudyFlow core components (Milestone 5)

Code: `app/src/main/java/com/studyflow/app/ui/components/`. Tests: `ui/components/ComponentSpecsTest.kt`, `ComponentSourceRulesTest.kt`.

![Components in dark, Arabic RTL and light themes](components-preview.png)

_Simulation, design pass 2: made by `tools/components/render_component_preview.py` from the real color tokens, the constants in `ComponentSpecs.kt`, the real icon paths and the real font files; the layout, gradients, shadows and ring are re-drawn in HTML/CSS/SVG to imitate the Compose code. It is **not** an Android screenshot and not a runtime test. The three "screens" are only compositions of components to judge the look; the app has none of these screens yet._

## Principles

- **Tokens only.** Colors come from `StudyFlowTheme.colors`, type from `StudyFlowTheme.typography` roles, spacing and shapes from their tokens. Tints are existing tokens at a named opacity (`ComponentAlphas`), never new colors. Source tests fail on raw `Color(0x...)`, `fontSize`, `MaterialTheme.colorScheme` use, or any dp literal outside `ComponentSizes`.
- **No text of their own.** Every label, hint and screen-reader description is a parameter, so screens pass translated strings (Milestone 8 adds fr/ar).
- **Content-sized.** No fixed heights or widths on anything that holds text (a test enforces it), so large font sizes and long French or Arabic words wrap instead of clipping.
- **RTL by construction, and designed for Arabic.** Layouts use start/end, so everything mirrors (accent bar, icons, trailing arrows, progress fill). Arabic uses the Vazirmatn roles with taller lines, pills and fields are content-sized so the taller Arabic text never clips, and percentages are forced left-to-right inside right-to-left text so "72%" never turns into "%72".
- **Touch and focus.** Every tappable component is at least 48 dp tall; focus shows a 2 dp focus-ring outline (keyboard, switch access).
- **Not color alone.** Errors have a warning icon and a message, selected chips have a tint, a border and a check mark, subjects have a name next to their dot.
- **Independent of business logic.** Components import nothing from `data` or `domain` and know nothing about plans. Free and Plus get the same components.
- **Restrained depth.** The only gradients are the primary button, the progress fill and ring, the gradient outline and the accent bar (all from the brand tokens). Dark cards use a soft tonal gradient and a hairline that fades down; light cards use one soft shadow. No glow, blur, neon or glass, and no animation of their own.

### Design direction (design pass 2)

The aim is a calm, atmospheric night-study look: deep navy, light that comes from one corner, fine outlines and a few moments of brand color, instead of a standard Material app with coloured buttons. The reference image the owner supplied was used for direction only (atmosphere, translucent surfaces with fine outlines, a thick gradient ring, outline icons, an illustrated empty state); nothing was copied, and its neon, landscape art, phone mockup and 3D logo were left out.

- **Atmosphere.** `StudyFlowBackdrop` puts two soft brand glows (strong at the top end, faint low at the start) and three faint wave lines behind a screen. Static, a few gradients, no blur. In Arabic everything sits on the left so the picture balances right-aligned text.
- **Hierarchy of surfaces.** Plain rows with dividers for lists; `StudyFlowCard` for grouped content (tonal gradient, a faint light in the top corner, fading hairline); `StudyFlowHeroCard` once per screen for the thing to see first (brand-tinted surface, waves, more padding). Not everything is a card.
- **Shape variety, on purpose.** Pills only for chips and progress bars; buttons and fields are rounded rectangles (16 and 14 dp); icon tiles are squircles (14 and 22 dp); cards are 20 dp. A test keeps a button from becoming a pill.
- **Lighting, not shadows.** Primary button: gradient, a faint top edge and a faint light beneath it. Fields get a soft halo ring when focused or invalid. Tiles fade from tint to a fainter tint. Progress fills end in a small bright dot; the ring has a faint halo.
- **Iconography.** 16 Lucide line icons (ISC/MIT) stored as path data and drawn with Compose's `PathParser`; no icon library. See `docs/visual-resources.md` for what else was considered and why it was not used.
- **Empty states and loading.** `StudyFlowEmptyIllustration` is an original vector drawing from color tokens (no image, no animation). The loading indicator is three pulsing dots that stay still when the phone's "remove animations" setting is on.
- **Arabic.** Not just a mirrored copy: Vazirmatn's larger sizes and taller lines are used (so buttons and chips are naturally roomier), decorative light and waves move to the end side, arrows mirror, the ring still runs clockwise, percentages stay Western digits left to right, and the illustration is not mirrored because it has no direction.

### Final polish pass

- **Three surface levels.** Hero card (brand-colored top edge, shadow capped at 4 dp in light), ordinary card (hairline, shadow capped at 1 dp in light), and `StudyFlowCard(quiet = true)` for secondary content: flat, no sheen, no shadow, one hairline. Tests check text contrast on all three in both themes.
- **Quieter light.** Button glow 0.30 to 0.20 (bleed 12 to 10 dp), focus/error halo 0.22 to 0.14, backdrop waves 0.07 to 0.05. Tests cap these so they cannot drift back up.
- **Accessibility.** The ring and the progress card announce once (children cleared, one description with range info). The ring's center text stops growing at 1.3x font scale so it stays inside the ring; chip and button labels wrap instead of pushing icons out. Loading dots stay still (no looping animation at all) when animations are off.
- **Performance.** Backdrop and card gradients and wave paths are built once per size or color change (`drawWithCache`); component specs are `remember`ed. A source test forbids `drawBehind` in those files.
- **Alignment.** Text-field clear icon lines up with the error icon; empty-state spacing tightened.

## The components

| Component | Purpose | Key parameters |
|---|---|---|
| `StudyFlowButton` | Every button (rounded rectangle) | `variant` (Primary, Secondary, Outlined, Text), `enabled`, `loading` + `loadingDescription`, `leadingContent`, `trailingContent` |
| `StudyFlowCard` | Designed surface for grouped content, optionally tappable | `onClick`, `contentPadding` |
| `StudyFlowHeroCard` | The one featured card of a screen (brand-tinted, waves) | `onClick`, `contentPadding` |
| `StudyFlowBackdrop` | Atmosphere behind a screen: glows and wave lines | `content` |
| `StudyFlowIconTile` | Tinted rounded square behind an icon | `tint`, `large` |
| `StudyFlowDivider` | Hairline between rows | `startInset` |
| `SectionHeader` | Heading with accent bar | `title`, `subtitle`, `action` slot |
| `StudyFlowTextField` | Text input with label above | `label`, `placeholder`, `supportingText`, `errorText`, `enabled`, `readOnly`, `singleLine`/`maxLines`, keyboard options, `onClear` + `clearDescription`, `leadingContent`, `trailingContent` |
| `SubjectChip` | Subject or category pill | `label`, `subjectColor`, `selected`, `enabled`, `onClick` (omit for a static label) |
| `StudyFlowProgressBar` | Thin progress bar | `progress` (0..1), `color` (null = brand gradient), `trackColor`, `description` |
| `StudyFlowProgressRing` | Circular progress with the value in the middle | `progress`, `size`, `description`, `centerContent` |
| `StudyFlowProgressCard` | Card with optional icon, title, percentage, bar, detail line | `title`, `progress`, `supportingText`, `accentColor`, `icon`, `onClick` |
| `StudyFlowLoadingIndicator` | Three pulsing dots with optional label (still when animations are off) | `description`, `label`, `color` |
| `StudyFlowEmptyState` | "Nothing here yet" | `title`, `message`, `illustration`, `icon` and `action` slots |
| `StudyFlowEmptyIllustration` | Drawn picture for empty states | `size` |
| `StudyFlowIcon` | One of 16 line icons | `glyph` (Arrow, Chevron, Add, Check, Close, Warning, Progress, Focus, Plan, Achieve, Book, Bell, Timer, Trending, Document, Trophy), `tint`, `size`, `description` |

Every one takes `modifier` as its first optional parameter. The decisions behind each variant and state (colors per variant, field states, card surface, progress rules) are plain functions in `ComponentSpecs.kt`, so they are unit-tested in both themes.

### Usage

```kotlin
StudyFlowCard {
    SectionHeader(title = stringResource(R.string.subjects), action = {
        StudyFlowButton(
            stringResource(R.string.see_all), onClick = ::openAll, variant = ButtonVariant.Text,
            trailingContent = { StudyFlowIcon(StudyFlowGlyph.Arrow, tint = StudyFlowTheme.colors.primary) },
        )
    })
    SubjectChip(label = "Math", subjectColor = SubjectColors[0], selected = true, onClick = ::toggle)
}
```

Buttons: one Primary per screen (add `trailingContent = { StudyFlowIcon(StudyFlowGlyph.Arrow, tint = ...) }` for a forward action); Secondary or Outlined beside it; Text for low-emphasis actions. A loading button keeps its width and ignores taps.

## Theme and RTL behavior

- **Themes:** all colors are read from the active theme, so dark, light and system-follow work with no component code. Disabled controls use `textTertiary` on `surfaceHigh` (disabled controls are exempt from WCAG contrast rules, but stay legible).
- **Cards:** dark = soft tonal gradient + a faint corner light + a hairline that fades from top to bottom, no shadow; light = clean white plus one soft shadow (from `StudyFlowElevation`).
- **Typography:** the language-aware roles (Manrope for English and French, Vazirmatn for Arabic) are used through `StudyFlowTheme.typography`, so Arabic automatically gets its larger sizes and no letter spacing.
- **RTL:** the leading icon, the trailing field icon, the section action, the progress fill and text alignment all follow the layout direction. The progress bar fills from the right in Arabic (it is not a time axis; the left-to-right rule is for charts). The progress ring fills clockwise from the top in every language, like a clock. Arrows and chevrons mirror; add, check, close and warning do not, and digits are not mirrored. Percentages use Western digits 0-9 through plain `Int` conversion, never `String.format` (a test forbids locale formatting in the components).

## Contrast (checked in both themes by `ComponentSpecsTest`)

- Button labels, chip labels, card text, field text, placeholders, labels and supporting text: at least 4.5:1 on every surface they can sit on. Translucent fills (selected chip, focused or error field, icon tiles) are blended over each of the three surfaces before measuring.
- Outlined-button gradient outline, chip borders, field outlines, focus ring, error outline, field icons and tile icons: at least 3:1.
- Progress fill (both gradient colors) against its track: at least 3:1 (the unfilled track itself is deliberately quiet, so the card always shows the number too).
- Featured card: primary and secondary text at least 4.5:1 on both fill colors and under the wave lines. Card corner light: all three text colors still at least 4.5:1. Backdrop: all three text colors at least 4.5:1 under the strongest glow, and primary and secondary text also under a wave line crossing it. (Hint text in the tertiary color therefore belongs inside fields and cards, not directly over a wave.)
- Icon tiles: the icon at least 3:1 on both tile gradient stops over every surface.

## Known limitations

- **Not run on a device.** Nothing here has been seen in a real Compose render, on a real phone, in TalkBack or with the font scale at maximum. The checks are: the compiler, lint, JVM unit tests on the style decisions and source rules, and a browser simulation.
- **No Compose UI tests.** They need Robolectric or an emulator (a new dependency or device). The tests cover decisions and source rules instead, so layout bugs (for example overlap) would not be caught automatically.
- **Text field accessibility** relies on the label living inside the field's own node; unverified with TalkBack. `StudyFlowTextField` does not yet do password reveal, character counters or inline validation timing.
- **Motion.** The loading dots are the only looping animation; they check the phone's animation setting when they enter the screen (a change takes effect the next time the screen opens). Entrance and transition motion belongs to Milestone 7.
- **Chips** are single-chip components; there is no chip-row or selection group. Use a wrapping `FlowRow` in the screen.
- **Icons** are 16 Lucide glyphs; anything else is added through the script in `tools/icons/` (see `docs/visual-resources.md`). The logo vectors from Milestone 4 are not placed in any component yet.
- **Gradients and the ring** (sweep gradient, gradient borders, light edge) are standard Compose drawing but have not been seen rendered; the preview imitates them in CSS, so exact look and anti-aliasing on a device may differ. The light edge on the primary button is deliberately faint (white at 28% fading out) and may be hard to see on some screens.
- **Atmosphere is judged by eye in a simulation only.** The glows, wave lines, corner light and button light are plain Compose drawing (radial gradients and paths), but how subtle or strong they look on a real screen, an OLED panel or in sunlight is unverified; every strength is one named constant in `ComponentAlphas` if it needs tuning. The glow under the primary button is built from four stacked rounded rectangles, not a blur, so it may show faint steps on some screens.
- **No 3D and no animated illustration.** They were left out on purpose (see `docs/visual-resources.md`).
- **Clear button** in the text field is a 48 dp target inside a 56 dp field; the touch behavior and announcement are unverified.
- The existing `HomeScreen` and the debug panel still use stock Material controls; they will move to these components when their screens are redesigned.

- **Polish pass is untested on a device too.** Ring text cap at 1.3x, wrapping of long French/Arabic labels, single announcement of the ring and the reduced-motion dots are checked by source rules and the browser simulation only; none were seen in Compose or TalkBack.
