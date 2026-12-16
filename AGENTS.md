---
description: Falarmy Android UI, build/deploy, workflow, and alarm behavior guardrails
---

# Falarmy Workspace Rules

- **No Emojis in UI:** Never use emojis or Unicode symbol glyphs (`✕`, `⏸`, `▶`, etc.) in UI code. Always use Material `Icons.Outlined.*`, vector drawables, or plain text.
- **Scrollable Editors:** For long scrollable editors/forms, use a full-screen `Dialog(properties = DialogProperties(usePlatformDefaultWidth = false))` with a pinned `Cancel` / `Save` header instead of `ModalBottomSheet` so scrolling never jumps or accidentally dismisses unsaved edits.
- **CLI Build & Deploy:** Verify Android changes with `./gradlew testDebugUnitTest assembleDebug` and deploy to connected targets via `~/Library/Android/sdk/platform-tools/adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk`.
- **Alarm Audio Continuity:** Keep alarm audio continuous during missions (`muteGraceSeconds = 0` by default) unless the user explicitly enables mission audio ducking.
- **Atomic Commits & Auto-Push:** For every meaningful atomic task completed (a single feature, bug fix, or chore), stage the relevant changes, commit with a concise descriptive message, and automatically push to the remote (`git push`).
- **Emulator Verification Prompt:** After completing a functional change or bug fix, ask the user if the Android emulator needs to be staged (launched/installed with the latest debug build) for human verification. Do not ask for non-functional changes (docs, config, chores).
- **Release APK Naming:** When publishing GitHub releases, always name the signed release APK `falarmy-v<version>-release.apk` (e.g., `falarmy-v0.1.1-release.apk`).
