# StudyFlow design system

Status: Phase 1 in progress. This file grows with each Phase 1 milestone.

## Principles

- **Same quality for everyone.** The design system has no concept of plans or tiers. An architecture test fails the build if `ui/theme` or `ui/components` mention one.
- **Tokens, not raw values.** Screens read colors, spacing, shapes, elevation and motion from `StudyFlowTheme` (`StudyFlowTheme.colors.textPrimary`, ...). Raw hex values only live in `ui/theme/StudyFlowColors.kt`.
- **Dark navy is the default.** Light and System (follow the phone) are also supported.

## Theme mode (Milestone 1)

`ThemeMode` is `Dark` (default), `Light` or `System`. The choice is stored behind `ThemePreferenceRepository` with platform `SharedPreferences` (no DataStore or Room). `MainActivity` reads it and also updates the status and navigation bar icon style, because the chosen theme can differ from the phone's. A reusable theme picker component comes in a later milestone. The real Settings screen waits for the navigation decision.

## Colors

Semantic roles live in `StudyFlowColors` (dark and light instances). Every text/background pair is tested for WCAG 2.x AA in `StudyFlowColorsContrastTest`: 4.5:1 for text, 3:1 for outlines and focus rings. Gradients are decoration only; the one exception is the filled-button gradient, whose white label is tested.

Subject colors are a fixed list of eight, never cycled. Some fall under 3:1 on white, so a subject is always shown with its name or an icon, never by color alone.

## Typography (Milestone 3)

Manrope for English and French, Vazirmatn for Arabic, each one bundled variable font file. The type scale lives in `StudyFlowTypography` (one complete table per script), is chosen from the active app language by `StudyFlowTheme`, and is mapped onto Material's typography slots, so stock components and existing screens use it without per-screen styles. Full details, tokens, rules and limitations: [docs/typography.md](typography.md).

## Logo and launcher icon (Milestone 4)

The "Flow Step" symbol (a continuous S ending in a separate node), the primary logo with wordmark, and the adaptive launcher icon with a monochrome layer for themed icons. All colors are existing tokens. Concept comparison, construction, safe zone, usage rules and limitations: [docs/brand-identity.md](brand-identity.md).

## Core components (Milestone 5)

Atmospheric backdrop, buttons (four variants, loading and disabled), cards and a featured card, icon tiles, dividers, section headers, text fields, subject chips, progress bar, ring and card, loading dots, empty state with an illustration and 16 line icons, all built only from the tokens above, content-sized, RTL-safe and 48 dp touch targets. Resources considered: [docs/visual-resources.md](visual-resources.md). Purpose, parameters, theme and RTL behavior, contrast results and limitations: [docs/components.md](components.md).

## Motion (Milestone 7)

Four durations (Fast 90, Normal 160, Emphasized 240, Ambient 360 ms), an enter and an exit easing, and one motion policy that follows the phone's animation setting and Battery Saver while the app is open. The backdrop stays static. Tokens, behavior per component, accessibility and limitations: [docs/motion.md](motion.md).

## Chart direction rule

Defined now, implemented when the first chart is built (no chart helper exists yet).

- **Time always progresses left to right, in every language, including Arabic.** The plot area is not mirrored.
- Titles, axis labels, legends, tooltips and surrounding text follow the language direction.
- Numbers use Western digits (0-9).
- Do not flip a chart automatically just because the layout direction is RTL.

## Not done yet

French and Arabic strings, adaptive layout (including any tablet-specific type scaling).
