---
description: Falarmy Android UI, build/deploy, and alarm behavior guardrails
---

# Falarmy Workspace Rules

- **No Emojis in UI:** Never use emojis or Unicode symbol glyphs (`✕`, `⏸`, `▶`, etc.) in UI code. Always use Material `Icons.Outlined.*`, vector drawables, or plain text.
- **Scrollable Editors:** For long scrollable editors/forms, use a full-screen `Dialog(properties = DialogProperties(usePlatformDefaultWidth = false))` with a pinned `Cancel` / `Save` header instead of `ModalBottomSheet` so scrolling never jumps or accidentally dismisses unsaved edits.
- **CLI Build & Deploy:** Verify Android changes with `./gradlew testDebugUnitTest assembleDebug` and deploy to connected targets via `~/Library/Android/sdk/platform-tools/adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk`.
- **Alarm Audio Continuity:** Keep alarm audio continuous during missions (`muteGraceSeconds = 0` by default) unless the user explicitly enables mission audio ducking.
