---
description: Falarmy Android UI, build/deploy, workflow, and alarm behavior guardrails
---

# Falarmy Workspace Rules

## Core Guardrails
- **No Emojis in UI:** Never use emojis or Unicode symbol glyphs (`✕`, `⏸`, `▶`, etc.) in UI code. Always use Material `Icons.Outlined.*`, vector drawables, or plain text.
- **Scrollable Editors:** For long scrollable editors/forms, use a full-screen `Dialog(properties = DialogProperties(usePlatformDefaultWidth = false))` with a pinned `Cancel` / `Save` header instead of `ModalBottomSheet` so scrolling never jumps or accidentally dismisses unsaved edits.
- **CLI Build & Deploy:** Verify Android changes with `./gradlew testDebugUnitTest assembleDebug` and deploy to connected targets via `~/Library/Android/sdk/platform-tools/adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk`. For physical devices that already have a release-signed build installed (signature mismatch on debug install), build with `./gradlew assembleRelease` when `keystore.properties` is present and install `app/build/outputs/apk/release/app-release.apk` in-place to preserve user data.
- **Alarm Audio Continuity:** Keep alarm audio continuous during missions (`muteGraceSeconds = 0` by default) unless the user explicitly enables mission audio ducking.
- **Atomic Commits & Auto-Push:** For every meaningful atomic task completed (a single feature, bug fix, or chore), stage the relevant changes, commit with a concise descriptive message, and automatically push to the remote (`git push`).
- **Emulator Verification Prompt:** After completing a functional change or bug fix, ask the user if the Android emulator needs to be staged (launched/installed with the latest debug build) for human verification. Do not ask for non-functional changes (docs, config, chores).
- **Release APK Naming:** When publishing GitHub releases, always name the signed release APK `falarmy-v<version>-release.apk` (e.g., `falarmy-v0.1.1-release.apk`).

## UI & Visual Design Guidelines

### Atmospheric Background & Palette (`Theme.kt`, `Color.kt`)
- Use `AtmosphericBackground(orbShiftProgress = ...)` as the root canvas for full-screen views (main tabs, `AlarmEditorSheet`, `AlarmActivity`) instead of flat opaque backgrounds.
- Shift `orbShiftProgress` smoothly with active tab/mode state (e.g., `0f`/`1f` for main tabs, `selectedTab.ordinal / 2f` for editor tabs) so luminous radial orbs drift subtly behind frosted surfaces.
- Default accent preset is **Ochre** (`"OCHRE"`), matching the warm earth-tone floating bottom bar aesthetic, while keeping `DYNAMIC`, `LILAC`, `SKY`, `MINT`, `CORAL`, and `AMBER` selectable in Settings.
- Keep `TopAppBar` backgrounds `Color.Transparent` so the atmospheric gradient flows uninterrupted beneath the status bar and header.

### Frosted Glass Surfaces (`Glass.kt`)
- Use `Modifier.frostedGlass(shape, fillAlpha, shadowElevation, borderWidth, accentTint)` for cards, floating pills, tab bars, time digit tiles, keypad buttons, and dialogs rather than flat `surfaceContainer` fills.
- **Dark mode contrast:** Keep `fillAlpha` translucent enough (`~0.46f–0.56f` on cards, `~0.86f–0.88f` on dialogs/active pills) so the diagonal specular sheen, luminous top-left rim border, and ambient background orbs stay clearly visible.
- **Bottom sheets (`ModalBottomSheet`):** Use a slightly higher opacity (`~0.96f`) on `containerColor` with `RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)` so dense settings text remains crisp and readable.
- **Scroll performance (critical for 120Hz):** Always set `shadowElevation = 0.dp` on frosted cards inside `LazyColumn`, `LazyRow`, or `verticalScroll` containers to avoid expensive per-frame offscreen shadow layers during scrolling. Reserve non-zero `shadowElevation` for pinned/floating static elements (bottom navigation pill, top-right `+` button, dialogs).
- Keep background ticker updates inside scrollable editors coarse (e.g., `15_000L` ms or isolated in a tiny leaf composable) so scrolling is never disrupted by 1-second full-screen recompositions.

### Typography (`Typography.kt`)
- Use `FalarmyTypography` everywhere via `MaterialTheme(typography = ...)`.
- Pair oversized thin/light geometric numerals (`FontWeight.ExtraLight` / `FontWeight.Light`, tight negative letter spacing, `fontFeatureSettings = "tnum"`) for alarm times, timer wheel digits, active countdown, and math expressions with calm `Medium`/`Regular` labels.

### Navigation & Iconography
- Main shell (`MainActivity.kt`) uses a floating accent capsule bottom bar with a smoothly sliding crisp white active pill indicator and a detached frosted rounded-square Settings button using `Icons.Outlined.Settings` (not a hamburger menu icon).
- Use rounded pill tab bars with sliding spring indicator pills (`animateDpAsState` + `FalarmyMotion.SnappyDpSpring`) for segmented selectors (`MainActivity`, `AlarmEditorSheet`, `SettingsSheet`, and the `Theme` mode switcher).

### Motion & Animations (`Motion.kt`)
- Always use shared `FalarmyMotion` tokens instead of ad-hoc `tween(...)` durations or soft `FastOutSlowInEasing`:
  - **Steep ease-out curves** (`SnappyEaseOut = CubicBezierEasing(0.16f, 1.0f, 0.3f, 1.0f)`) so most movement completes immediately.
  - **Asymmetric enter/exit transitions:** outgoing content clears fast (`QuickFadeOutTween` = `70ms`, `TabSlideOutTween` = `95ms`) while incoming content settles crisply (`QuickFadeInTween` = `105ms`, `TabSlideInTween` = `140ms`) to prevent smearing.
  - **High-stiffness springs** (`SnappyFloatSpring` `1600f`, `SnappyDpSpring` `1500f`, `SnappyOffsetSpring` `1400f`, `PopScaleSpring` `1200f`, `OrbDriftSpring` `420f`) for instant physical lock-in without mushy bounce.
- Wrap interactive cards, pills, tab items, keypad keys, and floating buttons with `Modifier.snappyPressScale(interactionSource)` for immediate tactile dip/rebound on press.
- Use `AnimatedContent` for all tab switches and view mode switches (never abrupt `key(selectedTab)` snaps).

### Semantic Buttons & Confirmation Dialogs (`Buttons.kt`, `ConfirmDialog.kt`)
- Always use `FalarmyButtons` color tokens for button hierarchy:
  - `primaryColors()` — main forward / resume / confirm actions.
  - `secondaryColors()` — neutral safe / reversible actions (`Cancel`, `Keep editing`, `Pause`).
  - `destructiveTonalColors()` — muted error container for delete/cancel entry points and warnings.
  - `destructiveSolidColors()` — reserved **exclusively** for final irreversible confirmation buttons.
- Never use raw stock Material `AlertDialog` with plain text links. Use `FalarmyConfirmDialog(...)` (frosted `RoundedCornerShape(30.dp)` card, circular tonal icon badge, equal-width full-pill `48.dp` action buttons with `snappyPressScale`).
- For custom dialogs (e.g., `DirectTimeEntryDialog`, `PresetEditorDialog`, `Rename Timer`, `Audio Credits`), use `Dialog` with `Modifier.frostedGlass(shape = RoundedCornerShape(28.dp..30.dp), fillAlpha = 0.88f, shadowElevation = 14.dp)` and full-pill `FalarmyButtons` actions.
