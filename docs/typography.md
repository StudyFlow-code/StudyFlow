# StudyFlow typography

Status: Phase 1, Milestone 3. Code: `ui/theme/StudyFlowFonts.kt`, `StudyFlowTypography.kt`, `StudyFlowTheme.kt`.

## Font choice

Two families, one variable font file each, bundled in `res/font` (works offline, no downloadable-fonts dependency on Google Play services). Compared on license, file size, glyph coverage (checked with fontTools on the real files) and rendered samples in French and Arabic.

| Candidate | Role considered | Size | Coverage / notes | Decision |
|---|---|---|---|---|
| **Manrope** | Latin | 160 KB variable | All French accents, `œ`, `«»`, tabular numbers. Clean, warm, premium; reads well at body sizes. | **Chosen** |
| **Vazirmatn** | Arabic | 235 KB variable | Whole standard Arabic block, diacritics, Arabic punctuation, joining features, Darija letters ڭ ڤ پ گ, Latin digits with tabular option, Latin letters included. | **Chosen** |
| Plus Jakarta Sans | Latin | 172 KB | Good, more distinctive; uneven apostrophe spacing in French samples. | Runner-up |
| Inter | Latin | 856 KB | Excellent, but unmodified file is 5x larger. | Rejected (size) |
| Figtree | Latin | 61 KB | No Arabic; friendlier, less formal. | Rejected |
| IBM Plex Sans Arabic | Arabic | about 235 KB per weight, static only | Beautiful, complete diacritics; about 950 KB for four weights. | Rejected (size). Best aesthetic alternative if size stops mattering |
| Noto Sans Arabic | Arabic | 824 KB variable | Complete, neutral. | Rejected (size) |
| Readex Pro, Alexandria, Tajawal, Cairo, Noto Kufi Arabic | Arabic | 58 to 585 KB | Missing Darija letter ڭ (all but Noto Kufi), or too thin / stylized / large. | Rejected |

Licenses: both chosen fonts are SIL Open Font License 1.1, no Reserved Font Name, used unmodified. Texts ship in the APK (`assets/licenses/`); details and SHA-256 in `THIRD_PARTY_LICENSES.md`.

Total added: 406,028 bytes of font files (about 396 KB raw). A unit test fails if font files exceed 450,000 bytes or if any other font file appears.

## Type scale

Sizes are `sp` (they follow the user's font-size setting). Line height in `sp`. The smallest text is 12 sp (Latin) / 13 sp (Arabic).

| Role | Use | Latin (Manrope) size/line, weight | Arabic (Vazirmatn) size/line, weight | Material slots |
|---|---|---|---|---|
| `display` | Hero headings, onboarding | 34/40 Bold | 36/48 Bold | displayLarge/Medium/Small |
| `screenTitle` | Screen titles | 28/34 Bold | 30/42 Bold | headlineLarge/Medium |
| `title` | Card and sheet titles | 22/28 SemiBold | 24/34 SemiBold | headlineSmall, titleLarge |
| `sectionHeading` | Section headings | 18/24 SemiBold | 20/30 SemiBold | titleMedium |
| `body` | Main reading text | 16/24 Regular | 17/28 Regular | bodyLarge |
| `bodySecondary` | Supporting text | 14/20 Regular | 15/24 Regular | bodyMedium |
| `label` | Fields, chips, tabs | 14/20 SemiBold | 15/22 SemiBold | titleSmall, labelMedium |
| `button` | Button text | 15/20 SemiBold | 16/24 SemiBold | labelLarge |
| `caption` | Hints, timestamps | 13/18 Regular | 14/22 Regular | bodySmall |
| `micro` | Badges, counters | 12/16 SemiBold | 13/20 SemiBold | labelSmall |
| `numberHero` | Study timer | 56/60 SemiBold | 56/64 SemiBold | (StudyFlow only) |
| `numberLarge` | Key statistics | 32/38 Bold | 32/42 Bold | (StudyFlow only) |
| `numberMedium` | Card statistics | 20/26 SemiBold | 20/28 SemiBold | (StudyFlow only) |
| `numberSmall` | Inline numbers | 14/20 SemiBold | 15/22 SemiBold | (StudyFlow only) |

Number roles turn on tabular figures (`tnum`) so digits keep a fixed width while a timer or counter changes. Digits are Western (0 to 9) in every language.

Latin letter spacing is small and tightens large headings (display -0.3 sp, hero number -0.5 sp). Weights used: 400, 500 (declared for Material defaults), 600, 700.

## Rules

- Use roles from `StudyFlowTheme.typography` or the Material slots; never set font sizes, families or weights in a screen.
- **Arabic never gets letter spacing.** It breaks joined letters. A unit test enforces 0 for every Arabic role.
- No italics, no forced text direction (so text follows content and layout direction), no forced uppercase for Arabic.
- Line heights use `Trim.None` so French accents and Arabic marks above and below the line are not clipped.
- Do not hard-code colors in text styles: colors come from the theme tokens, so light and dark both work (contrast is tested in `StudyFlowColorsContrastTest`).
- The language is read from the active configuration locale (including the per-app language), and anything unsupported uses the Latin scale.

## Verification

Automated (CI): unit tests on the scale (sizes, minimum size, line-height ratios, Arabic spacing, tabular numbers, weights within the declared set, Material mapping); font resource tests (exact two files, size budget, TrueType header, SHA-256 recorded, license texts shipped); `verify_fonts.py` checks glyph coverage and joining features in the font files and that both files are inside the debug and release APKs unchanged.

Not verifiable without a device: how text looks on screen (Android's text rendering, shaping and hinting), clipping or baseline problems in real RTL layouts, and variable-font weight rendering. A device check on the owner's phone is needed.

## Limitations

- **Arabic text inside an English or French screen** (for example a subject name typed in Arabic) is drawn by Manrope, which has no Arabic glyphs, so Android falls back to its own Arabic system font. It is readable but looks different. Mixing per span is possible later.
- **Latin text inside Arabic screens** uses Vazirmatn's own Latin letters, slightly different from Manrope. This is the trade-off for one Arabic family covering everything.
- Variable-font weights need Android 8 (API 26), which is our minSdk. Fonts are static per-weight instances created from the variable file at runtime.
- The Arabic size and line-height offsets were chosen from the font metrics and rendered samples, not yet from device testing, and may be tuned after a device check.
- Tablet and large-screen type scaling is not done here; it belongs to the adaptive layout milestone.
- No bold-italic or italic styles exist. Persian, Urdu and other Arabic-script languages are not supported by the app, although Vazirmatn covers most of their letters.
