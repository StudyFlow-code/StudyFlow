# StudyFlow motion (Milestone 7)

Motion answers the person and shows what changed. It is short, quiet and optional: with it switched off,
everything still works and looks complete.

## Tokens

In `ui/theme/StudyFlowDimensions.kt`, read as `StudyFlowTheme.motion`.

| Token | Value | Used for |
| --- | --- | --- |
| `fastMillis` | 90 ms | Press and release |
| `normalMillis` | 160 ms | Selection, focus, error, loading |
| `emphasizedMillis` | 240 ms | Progress values |
| `ambientMillis` | 360 ms | Slow, subtle transitions (no component uses it yet) |
| `enterEasing` | cubic-bezier(0.2, 0, 0, 1) | Arriving or becoming active: quick start, soft landing |
| `exitEasing` | cubic-bezier(0.3, 0, 1, 1) | Leaving or becoming inactive: gentle start, quick finish |
| `pressedScale` | 0.98 | A pressed button or card |

The loading dots are a loop, not a transition; their own timing is `ComponentMotion` in `ComponentSpecs.kt`.

## Motion policy

`ui/theme/MotionPolicy.kt` decides whether something may move. `StudyFlowTheme` provides it, so components
never read phone settings.

| Kind | Normal | Battery Saver | Reduced motion |
| --- | --- | --- | --- |
| `Feedback` (press, selection, focus, error, loading fade) | moves | moves | still |
| `Transition` (progress values) | moves | still | still |
| `Loop` (loading dots) | moves | still | still |

"Still" means the new value is used at once. With both settings on, the reduced motion column applies.

- **Reduced motion** is the system animator duration scale at 0 (Android's "Remove animations", or the
  developer option "Animator duration scale: off"). Other scales, such as 0.5x or 2x, are applied by Compose
  itself to the animations it runs.
- **Battery Saver** is `PowerManager.isPowerSaveMode`.
- **Live updates:** `ui/theme/SystemMotionSettings.kt` watches the setting with a `ContentObserver` and listens
  for `ACTION_POWER_SAVE_MODE_CHANGED`, so an open screen follows a change. Watching stops in the background
  and both values are read again on return. Needs no permission and works from API 26.

## What animates

| Component | Motion |
| --- | --- |
| `StudyFlowButton` | Drawn at 0.98 while pressed (ripple and focus ring unchanged). While loading, the label and icons fade out and the dots fade in over the middle of the same space; the button keeps its exact size. |
| Tappable `StudyFlowCard`, `StudyFlowHeroCard`, `StudyFlowProgressCard` | Drawn at 0.98 while pressed. |
| `SubjectChip` | Colors and border fade on selection; the check mark fades in. |
| `StudyFlowTextField` | Fill, outline, halo and label fade on focus and error; the error message fades in. |
| `StudyFlowProgressBar`, `StudyFlowProgressRing` | The fill or arc travels to a new value. |
| `StudyFlowLoadingIndicator`, loading buttons and the foundation `HomeScreen`'s loading state | Three pulsing dots. |

Nothing else moves. `StudyFlowBackdrop` is static on purpose. There are no screen entrance animations, no
expand or collapse motion and no animation when a component first appears.

## Accessibility

- State is never delayed. Selected, error, loading and progress values reach screen readers at once; only
  the drawing follows.
- The keyboard focus ring on buttons, cards and chips is not animated.
- The press effect scales the drawing only. Layout, the 48 dp touch area and accessibility bounds do not change.
- Layout never animates: a check mark or an error message takes its room immediately and fades in.

## Adding motion

Use the helpers in `ui/components/Motion.kt` (`motionFloat`, `motionColor`, `motionDp`, `motionAppearAlpha`,
`pressScale`) with a token duration and the right `MotionKind`. A source test rejects direct
`animate*AsState`, `Animatable`, `AnimatedVisibility` and similar calls in the components.

## Trying it

Debug builds: **Component showcase**, then **Motion demo**. It shows the four durations and each animated
component, and can simulate reduced motion and Battery Saver on top of the phone's own settings. The
simulation can only remove motion. It is not one of the 67 checked specimens and is not in release builds.

## Limitations and unverified behavior

- **Not run on a device or emulator.** How the motion looks and feels, the ripple together with the press
  scale, TalkBack and the live reaction to real phone settings are unverified.
- **Tests are JVM tests.** They check the tokens, the policy, the animation specs, live updates through a fake
  settings source, and source rules for the components. No test renders a component, and the Android settings
  source itself is only compiled and linted.
- **Ripple** is Material's own and is not controlled by this policy.
- **`HomeScreen`:** its loading state used Material's spinner, which ignores Battery Saver. It now shows
  `StudyFlowLoadingIndicator` (same screen-reader announcement), so no looping motion in the app bypasses the
  policy. The screen is otherwise unchanged. A source test forbids Material spinners and direct animation APIs
  outside `Motion.kt`.
- **Vendor battery modes** that do not set Android's Battery Saver flag are not detected.
- **Loading button size** is preserved by structure (label and icons are always composed and measured; the dots
  are an overlay). A source test checks that structure; no test measures a real layout, so equal width in and
  out of loading is unverified on a device. The label is hidden while loading, so the dots never overlap it.
- **Recomposition:** chip and text-field color and outline transitions recompose that component for the
  160 ms they run (not continuously). Press scale, progress and loading dots read their values while drawing or
  laying out and do not recompose.
- **Battery Saver receiver:** registered as exported because `ACTION_POWER_SAVE_MODE_CHANGED` is a protected
  system broadcast. Each `StudyFlowTheme` instance (the debug showcase nests two) watches separately.
