# StudyFlow core components (Milestone 5)

Code: `app/src/main/java/com/studyflow/app/ui/components/`. Tests: `ui/components/ComponentSpecsTest.kt`, `ComponentSourceRulesTest.kt`.

![Components in dark, Arabic RTL and light themes](components-preview.png)

_Simulation: the picture is made by `tools/components/render_component_preview.py` from the real color tokens and font files, with the layout re-drawn in HTML. It is **not** an Android runtime test and not a screenshot of the app._

## Principles

- **Tokens only.** Colors come from `StudyFlowTheme.colors`, type from `StudyFlowTheme.typography` roles, spacing and shapes from their tokens. Source tests fail on raw `Color(0x...)`, `fontSize` or `MaterialTheme.colorScheme` use.
- **No text of their own.** Every label, hint and screen-reader description is a parameter, so screens pass translated strings (Milestone 8 adds fr/ar).
- **Content-sized.** No fixed heights or widths on anything that holds text (a test enforces it), so large font sizes and long French or Arabic words wrap instead of clipping.
- **RTL by construction.** Layouts use start/end and `Row`/`Arrangement`, never left/right (a test enforces it), so everything mirrors in Arabic.
- **Touch and focus.** Every tappable component is at least 48 dp tall; focus shows a 2 dp focus-ring outline (keyboard, switch access).
- **Not color alone.** Errors have a message, selected chips have a check mark and a border, subjects have a name next to their dot.
- **Independent of business logic.** Components import nothing from `data` or `domain` and know nothing about plans. Free and Plus get the same components.
- **Calm.** One gradient (the primary button), one soft shadow (light theme cards only), no animation of their own.

## The components

| Component | Purpose | Key parameters |
|---|---|---|
| `StudyFlowButton` | Every button | `variant` (Primary, Secondary, Outlined, Text), `enabled`, `loading` + `loadingDescription`, `leadingContent` |
| `StudyFlowCard` | Grouped content, optionally tappable | `onClick`, `contentPadding` |
| `StudyFlowDivider` | Hairline between rows | `startInset` |
| `SectionHeader` | Heading that starts a section | `title`, `action` slot |
| `StudyFlowTextField` | Text input with label above | `label`, `placeholder`, `supportingText`, `errorText`, `enabled`, `readOnly`, `singleLine`/`maxLines`, keyboard options, `leadingContent`, `trailingContent` |
| `SubjectChip` | Subject or category pill | `label`, `subjectColor`, `selected`, `enabled`, `onClick` (omit for a static label) |
| `StudyFlowProgressBar` | Thin progress bar | `progress` (0..1), `color`, `trackColor`, `description` |
| `StudyFlowProgressCard` | Card with title, percentage, bar, detail line | `title`, `progress`, `supportingText`, `accentColor`, `onClick` |
| `StudyFlowLoadingIndicator` | Spinner | `description`, `color`, `size` |
| `StudyFlowEmptyState` | "Nothing here yet" | `title`, `message`, `icon` and `action` slots |

Every one takes `modifier` as its first optional parameter. The decisions behind each variant and state (colors per variant, field states, progress rules) are plain functions in `ComponentSpecs.kt`, so they are unit-tested in both themes.

### Usage

```kotlin
StudyFlowCard {
    SectionHeader(title = stringResource(R.string.subjects), action = {
        StudyFlowButton(stringResource(R.string.see_all), onClick = ::openAll, variant = ButtonVariant.Text)
    })
    SubjectChip(label = "Math", subjectColor = SubjectColors[0], selected = true, onClick = ::toggle)
}
```

Buttons: one Primary per screen; Secondary or Outlined beside it; Text for low-emphasis actions. A loading button keeps its width and ignores taps.

## Theme and RTL behavior

- **Themes:** all colors are read from the active theme, so dark, light and system-follow work with no component code. Disabled controls use `textTertiary` on `surfaceHigh` (disabled controls are exempt from WCAG contrast rules, but stay legible).
- **Cards:** dark = tonal surface + hairline, no shadow; light = the same plus one soft shadow (from `StudyFlowElevation`).
- **Typography:** the language-aware roles (Manrope for English and French, Vazirmatn for Arabic) are used through `StudyFlowTheme.typography`, so Arabic automatically gets its larger sizes and no letter spacing.
- **RTL:** the leading icon, the trailing field icon, the section action, the progress fill and text alignment all follow the layout direction. The progress bar fills from the right in Arabic (it is not a time axis; the left-to-right rule is for charts). Check marks and digits are not mirrored. Percentages use Western digits 0-9 through plain `Int` conversion, never `String.format` (a test forbids locale formatting in the components).

## Contrast (checked in both themes by `ComponentSpecsTest`)

- Button labels, chip labels, field text, placeholders, labels and supporting text: at least 4.5:1 on every surface they can sit on.
- Outlined-button borders, chip borders, field outlines, focus ring and error outline: at least 3:1.
- Progress fill against its track: at least 3:1 (the unfilled track itself is deliberately quiet, so the card always shows the number too).

## Known limitations

- **Not run on a device.** Nothing here has been seen in a real Compose render, on a real phone, in TalkBack or with the font scale at maximum. The checks are: the compiler, lint, JVM unit tests on the style decisions and source rules, and a browser simulation.
- **No Compose UI tests.** They need Robolectric or an emulator (a new dependency or device). The tests cover decisions and source rules instead, so layout bugs (for example overlap) would not be caught automatically.
- **Text field accessibility** relies on the label living inside the field's own node; unverified with TalkBack. `StudyFlowTextField` does not yet do password reveal, character counters or inline validation timing.
- **Spinner** keeps animating when the phone's "remove animations" setting is on (Material's indicator). Reduced motion is handled together with the first real animation in Milestone 7.
- **Chips** are single-chip components; there is no chip-row or selection group. Use a wrapping `FlowRow` in the screen.
- **No icon set** is bundled (no new dependency); icon slots take any composable. The logo vectors from Milestone 4 are not placed in any component yet (loading gradient vectors through `painterResource` was left unverified on purpose).
- The existing `HomeScreen` and the debug panel still use stock Material controls; they will move to these components when their screens are redesigned.
