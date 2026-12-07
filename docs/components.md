# StudyFlow core components (Milestone 5)

Code: `app/src/main/java/com/studyflow/app/ui/components/`. Tests: `ui/components/ComponentSpecsTest.kt`, `ComponentSourceRulesTest.kt`.

![Components in dark, Arabic RTL and light themes](components-preview.png)

_Simulation, second (premium) pass: the picture is made by `tools/components/render_component_preview.py` from the real color tokens and font files, with the layout re-drawn in HTML. It is **not** an Android runtime test and not a screenshot of the app._

## Principles

- **Tokens only.** Colors come from `StudyFlowTheme.colors`, type from `StudyFlowTheme.typography` roles, spacing and shapes from their tokens. Tints are existing tokens at a named opacity (`ComponentAlphas`), never new colors. Source tests fail on raw `Color(0x...)`, `fontSize`, `MaterialTheme.colorScheme` use, or any dp literal outside `ComponentSizes`.
- **No text of their own.** Every label, hint and screen-reader description is a parameter, so screens pass translated strings (Milestone 8 adds fr/ar).
- **Content-sized.** No fixed heights or widths on anything that holds text (a test enforces it), so large font sizes and long French or Arabic words wrap instead of clipping.
- **RTL by construction, and designed for Arabic.** Layouts use start/end, so everything mirrors (accent bar, icons, trailing arrows, progress fill). Arabic uses the Vazirmatn roles with taller lines, pills and fields are content-sized so the taller Arabic text never clips, and percentages are forced left-to-right inside right-to-left text so "72%" never turns into "%72".
- **Touch and focus.** Every tappable component is at least 48 dp tall; focus shows a 2 dp focus-ring outline (keyboard, switch access).
- **Not color alone.** Errors have a warning icon and a message, selected chips have a tint, a border and a check mark, subjects have a name next to their dot.
- **Independent of business logic.** Components import nothing from `data` or `domain` and know nothing about plans. Free and Plus get the same components.
- **Restrained depth.** The only gradients are the primary button, the progress fill and ring, the gradient outline and the accent bar (all from the brand tokens). Dark cards use a soft tonal gradient and a hairline that fades down; light cards use one soft shadow. No glow, blur, neon or glass, and no animation of their own.

### What changed in the premium refinement (PR #6, second pass)

Inspired by a reference image the owner supplied (not copied: its neon glow, landscape art, phone mockup and 3D logo were left out).

- **Buttons** became pills with a soft light top edge (primary), a gradient outline (outlined), optional leading and trailing icons (the arrow mirrors in Arabic) and a flat disabled look.
- **Cards** are designed surfaces (tonal gradient and fading hairline in dark, clean white and one soft shadow in light); new **icon tile** anchors cards and empty states.
- **Text fields** have a tinted fill, a focus tint, a warning icon on errors, and an optional clear button.
- **Chips** have a tinted selected state with a check icon.
- **Progress:** gradient bar, new **progress ring** with the value in the centre, an optional icon tile in the progress card; the loading indicator gets a quiet track and an optional label.
- **Section header** has a small gradient accent bar and an optional subtitle; **empty state** uses a large icon tile.
- A tiny **icon set** (arrow, chevron, plus, check, close, warning) drawn in code, because an icon library would be a new dependency.

## The components

| Component | Purpose | Key parameters |
|---|---|---|
| `StudyFlowButton` | Every button (pill) | `variant` (Primary, Secondary, Outlined, Text), `enabled`, `loading` + `loadingDescription`, `leadingContent`, `trailingContent` |
| `StudyFlowCard` | Designed surface for grouped content, optionally tappable | `onClick`, `contentPadding` |
| `StudyFlowIconTile` | Tinted rounded square behind an icon | `tint`, `large` |
| `StudyFlowDivider` | Hairline between rows | `startInset` |
| `SectionHeader` | Heading with accent bar | `title`, `subtitle`, `action` slot |
| `StudyFlowTextField` | Text input with label above | `label`, `placeholder`, `supportingText`, `errorText`, `enabled`, `readOnly`, `singleLine`/`maxLines`, keyboard options, `onClear` + `clearDescription`, `leadingContent`, `trailingContent` |
| `SubjectChip` | Subject or category pill | `label`, `subjectColor`, `selected`, `enabled`, `onClick` (omit for a static label) |
| `StudyFlowProgressBar` | Thin progress bar | `progress` (0..1), `color` (null = brand gradient), `trackColor`, `description` |
| `StudyFlowProgressRing` | Circular progress with the value in the middle | `progress`, `size`, `description`, `centerContent` |
| `StudyFlowProgressCard` | Card with optional icon, title, percentage, bar, detail line | `title`, `progress`, `supportingText`, `accentColor`, `icon`, `onClick` |
| `StudyFlowLoadingIndicator` | Spinner with optional label | `description`, `label`, `color`, `size` |
| `StudyFlowEmptyState` | "Nothing here yet" | `title`, `message`, `icon` and `action` slots |
| `StudyFlowIcon` | One of six line icons | `glyph` (Arrow, Chevron, Plus, Check, Close, Warning), `tint`, `size`, `description` |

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
- **Cards:** dark = soft tonal gradient + a hairline that fades from top to bottom, no shadow; light = clean white plus one soft shadow (from `StudyFlowElevation`).
- **Typography:** the language-aware roles (Manrope for English and French, Vazirmatn for Arabic) are used through `StudyFlowTheme.typography`, so Arabic automatically gets its larger sizes and no letter spacing.
- **RTL:** the leading icon, the trailing field icon, the section action, the progress fill and text alignment all follow the layout direction. The progress bar fills from the right in Arabic (it is not a time axis; the left-to-right rule is for charts). The progress ring fills clockwise from the top in every language, like a clock. Arrows and chevrons mirror; plus, check, close and warning do not, and digits are not mirrored. Percentages use Western digits 0-9 through plain `Int` conversion, never `String.format` (a test forbids locale formatting in the components).

## Contrast (checked in both themes by `ComponentSpecsTest`)

- Button labels, chip labels, card text, field text, placeholders, labels and supporting text: at least 4.5:1 on every surface they can sit on. Translucent fills (selected chip, focused or error field, icon tiles) are blended over each of the three surfaces before measuring.
- Outlined-button gradient outline, chip borders, field outlines, focus ring, error outline, field icons and tile icons: at least 3:1.
- Progress fill (both gradient colors) against its track: at least 3:1 (the unfilled track itself is deliberately quiet, so the card always shows the number too).

## Known limitations

- **Not run on a device.** Nothing here has been seen in a real Compose render, on a real phone, in TalkBack or with the font scale at maximum. The checks are: the compiler, lint, JVM unit tests on the style decisions and source rules, and a browser simulation.
- **No Compose UI tests.** They need Robolectric or an emulator (a new dependency or device). The tests cover decisions and source rules instead, so layout bugs (for example overlap) would not be caught automatically.
- **Text field accessibility** relies on the label living inside the field's own node; unverified with TalkBack. `StudyFlowTextField` does not yet do password reveal, character counters or inline validation timing.
- **Spinner** keeps animating when the phone's "remove animations" setting is on (Material's indicator). Reduced motion is handled together with the first real animation in Milestone 7.
- **Chips** are single-chip components; there is no chip-row or selection group. Use a wrapping `FlowRow` in the screen.
- **Icons** are six simple line glyphs drawn in code (no library); anything else (calendar, book) is supplied by the screen. The logo vectors from Milestone 4 are not placed in any component yet (loading gradient vectors through `painterResource` was left unverified on purpose).
- **Gradients and the ring** (sweep gradient, gradient borders, light edge) are standard Compose drawing but have not been seen rendered; the preview imitates them in CSS, so exact look and anti-aliasing on a device may differ. The light edge on the primary button is deliberately faint (white at 28% fading out) and may be hard to see on some screens.
- **No glow or ambient background.** The reference's night-sky backdrops belong to screens, not components, and are not part of this milestone.
- **Clear button** in the text field is a 48 dp target inside a 56 dp field; the touch behavior and announcement are unverified.
- The existing `HomeScreen` and the debug panel still use stock Material controls; they will move to these components when their screens are redesigned.
