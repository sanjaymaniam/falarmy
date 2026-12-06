# Consolidated Product & Technical Specification: FOSS Alarm & One UI-Style Timer (Pixel 10 Pro)

## 1. Executive Overview & Scope

A privacy-first, 100% offline, open-source Android clock application engineered exclusively for the **Google Pixel 10 Pro**. It combines an Alarmy-style, mission-based alarm engine (focused strictly on **Math**, **NFC**, and **Step Count**) with a **Samsung One UI-inspired Timer** in a single, lightweight native Kotlin app.

| Attribute | Specification |
| --- | --- |
| **Target Device** | Google Pixel 10 Pro (Tensor sensor hub, LTPO OLED, X-axis linear haptic motor) |
| **SDK Targets** | `minSdk = 35` (Android 15), `targetSdk = 36` (Android 16) |
| **License** | GNU GPLv3 |
| **Distribution** | Local sideload (ADB / APK), GitHub Releases, Obtainium, optional F-Droid |
| **Dependencies** | Zero Google Play Services, zero analytics/telemetry, zero ads, zero camera/ML Kit libraries |
| **Core Scope** | 2-tab app: **Alarm** (mission-based) and **Timer** (One UI-style). No World Clock or Stopwatch in v1. |

---

## 2. Information Architecture & Design System

### Navigation Structure

* **Bottom Navigation Bar:** Two minimal tabs anchored at the bottom: **Alarm** | **Timer** (active tab highlighted with an underline/accent indicator, mirroring One UI's clean text-forward bar).
* **Top App Bar:** Contextual actions per tab (`+` Add Alarm and `⋮` Overflow menu on Alarm; `⋮` Overflow menu on Timer).
* **Full-Screen Overlays:** `AlarmActivity` (renders over lock screen for active alarms and finished timers) and `MiniTimerOverlay` (floating system window when enabled).

### Visual Design (True-Black OLED)

* **Background:** Pure `#000000` across all main screens, pickers, and ringing views to eliminate night-time glare and maximize OLED power efficiency.
* **Surfaces:** Elevated dark neutral grays (`#161618` for cards/presets, `#242428` for secondary buttons/tracks).
* **Accent Palette:** Material 3 Dynamic Color (Monet) by default, with an optional fixed One UI-inspired lilac/violet accent (`#C49BFF` / `#6E56CF`) and semantic destructive red (`#D93025`) for Pause/Stop actions.
* **Typography:** Tabular figures (`fontFeatureSettings = "tnum"`) enforced on all clocks, countdowns, and step counters to prevent horizontal digit jitter.

### Pixel 10 Pro Haptic Language

All haptic feedback uses `VibratorManager` + `VibrationEffect.Composition` tailored for the Pixel's X-axis linear motor:

* **Wheel Picker Scroll:** `PRIMITIVE_TICK` at low amplitude (`0.35f`) on every snapped digit.
* **Numpad Press / Button Tap:** `PRIMITIVE_CLICK` (`0.6f`).
* **Step Registered:** `PRIMITIVE_THUD` (`0.7f`) so you feel progress without staring at the screen.
* **Mission Complete / NFC Verified:** `PRIMITIVE_QUICK_RISE` followed by `PRIMITIVE_CLICK`.
* **Wrong Math Answer / Wrong NFC Tag:** Double `PRIMITIVE_LOW_TICK` (`0.9f`) with horizontal shake animation.

---

## 3. Module 1: Mission-Based Alarm Clock

### 3.1 Core Alarm Capabilities

* **Scheduling:** One-time alarms, recurring weekday bitmask (Mon–Sun), and "Skip Next Occurrence" toggle without disabling the recurring schedule.
* **Audio Engine:**
* Supports system alarm ringtones or local device audio files (MP3/OGG/FLAC/WAV via Storage Access Framework with persistable URI permissions).
* **Gradual Volume Ramp:** Configurable from `0s` (instant) to `300s`, scaling volume smoothly via a coroutine curve.
* **Volume Override:** Captures the current `AudioManager.STREAM_ALARM` level on trigger, forces it to the alarm's configured `volumePercent`, locks out hardware volume-down silencing during active missions, and restores the original system alarm volume on dismissal.
* **Audio Routing:** Uses `AudioAttributes.USAGE_ALARM` to bypass Do Not Disturb and Pixel Bedtime Mode. Optional setting to force playback through the phone speaker even if Bluetooth headphones are connected.


* **Snooze Controls:** Configurable duration (`1–30 min`) and strict max snooze count (`0` = No Snooze up to `5`). Snoozing bypasses missions; final dismissal requires completing the mission chain.
* **Wake-Up Check:** Optional post-dismissal check (`1–15 min` after dismissal). Triggers a gentle vibrating notification with a 60-second confirmation window ("I'm Awake"). If ignored, the alarm re-triggers at full volume with its missions reset.

### 3.2 Modular Mission Chaining

Each alarm holds an ordered `List<MissionConfig>`. When the user taps **Start Mission** on the ringing screen, a `MissionRunner` state machine steps through each mission sequentially (e.g., *25 Steps* $\rightarrow$ *Scan Bathroom NFC Tag* $\rightarrow$ *3 Medium Math Problems*).

* **Audio Mute Window:** While actively interacting with a mission (keypresses, steps detected), alarm audio ducks to 0% for a configurable `muteGraceSeconds` (default `15s`). If the user goes idle past the grace window, audio ramps back to full volume.
* **Progress Indicator:** Top bar displays `Mission 1 of 3` plus current mission progress.

### 3.3 Mission Specifications

#### A. Math Mission

* **Configuration:**
* Difficulty:
* **Easy:** 2-digit addition/subtraction (e.g., `27 + 18`, `64 - 29`; no negative results).
* **Medium:** 3-digit addition/subtraction or 2-digit $\times$ 1-digit (e.g., `47 × 6`, `314 + 189`).
* **Hard:** Compound arithmetic (e.g., `(14 × 7) + 38`, `(19 × 6) - 27`).


* Problem Count: `1–10` (default `3`).


* **UI:** Built-in, high-contrast **Jetpack Compose numeric keypad** (`0–9`, Backspace, Submit) rendered directly inside `AlarmActivity`. Never invokes Gboard/system IME to avoid lock-screen focus bugs and input lag.
* **Validation:** Wrong answer clears the input field, flashes red, plays error haptics, and keeps the same problem (or regenerates on 3 consecutive failures).

#### B. NFC Mission

* **Configuration:**
* Register one or more physical NFC tags (NTAG213/215/216 stickers, transit cards, keyfobs) via a "Scan & Save Tag" bottom sheet in the alarm editor.
* Stores only the hardware UID (`tag.id.toHexString()`) + a user-assigned label (e.g., *"Bathroom Mirror"*, *"Coffee Machine"*). No NDEF writing required.
* Matching rule: Any tag in `allowedTagUids` dismisses the mission (enables a backup tag).


* **Implementation:**
* Calls `NfcAdapter.enableReaderMode()` in `AlarmActivity.onResume()` with `FLAG_READER_NFC_A | FLAG_READER_NFC_B | FLAG_READER_NFC_F | FLAG_READER_NFC_V | FLAG_READER_NO_PLATFORM_SOUNDS`.
* Silently intercepts the tag without triggering Android's system NFC dispatch sound or external app chooser.


* **Pixel Lock-Screen NFC Handling (Critical):**
* Pixel Android defaults **"Require device unlock for NFC"** to ON, which powers down the NFC radio while locked.
* **Behavior:** When the NFC mission becomes active, if `KeyguardManager.isKeyguardLocked` is true, display a prominent prompt and invoke `KeyguardManager.requestDismissKeyguard()` (Pixel 10 Pro's ultrasonic fingerprint / Class 3 Face Unlock resolves this in <1s).
* In App Settings, include a diagnostic link to *Connected devices → Connection preferences → NFC* explaining that disabling "Require device unlock for NFC" allows zero-unlock scanning.



#### C. Step Count Mission

* **Configuration:** Target steps (`10–100`, default `30`).
* **Implementation:**
* Uses **`Sensor.TYPE_STEP_DETECTOR`** (not `TYPE_STEP_COUNTER`, which batches events in the sensor hub and introduces 3–10s UI lag).
* Registered at `SensorManager.SENSOR_DELAY_FASTEST` only while the mission is active; unregistered immediately on completion or pause.


* **Anti-Cheat & Accuracy:**
* Leverages the Tensor sensor hub's hardware step classifier to reject casual wrist-shaking.
* Applies a software debounce floor of `250ms` per step (max 4 steps/sec) to block frantic shaking.


* **UI:** Large centered counter (`14 / 30`) inside a circular progress arc that fills with each step + `PRIMITIVE_THUD` haptic pulse.

### 3.4 Safeguards & Anti-Cheat

* **Reboot Persistence:** Active ringing state (`activeAlarmId`, `currentMissionIndex`) is persisted in Device Protected Storage. If the phone is rebooted to silence a ringing alarm, `BootReceiver` immediately relaunches `AlarmForegroundService` and `AlarmActivity`.
* **Emergency Escape Hatch:** Accessible via a low-contrast link (`Can't complete mission?`) for travel/lost-NFC-tag scenarios. Requires high-friction completion: either **15 Hard Math problems** OR **holding a button continuously for 60 seconds** (resets if finger lifts).

---

## 4. Module 2: One UI-Style Timer

### 4.1 Setup Screen (Idle State)

* **3-Column Wheel Picker:**
* Columns labeled **Hours** (`00–99`), **Minutes** (`00–59`), and **Seconds** (`00–59`), separated by static colons (`:`).
* Center selected row in large bold white (`~48sp`); immediately adjacent rows above/below scaled down (`~34sp`) and dimmed (`#3A3A40`) for depth.
* Implemented with three infinite-wrapping `LazyColumn` wheels using `rememberSnapFlingBehavior()` + `PRIMITIVE_TICK` haptics on index change.
* *Direct Entry Fallback:* Tapping the active center row opens a compact inline numeric keypad to punch in digits directly.


* **Circular Preset Buttons:**
* Horizontally scrollable row of dark gray circular chips (`84dp` diameter) below the picker (defaults: `00:10:00`, `00:15:00`, `00:30:00`).
* Displays preset label (if set) above the formatted duration.
* Single tap loads the preset into the picker (configurable in Timer Settings to auto-start on tap). Long-press opens quick Edit/Delete.


* **Overflow Menu (`⋮`):**
* **Add preset timer:** Modal to set label + H:M:S.
* **Edit preset timers:** Reorder or delete presets.
* **Settings:** Opens Timer Settings (Sound picker, Vibration toggle, **Show mini timer** toggle, Auto-start presets toggle).


* **Start Button:** Centered pill button below the presets; disabled when picker is `00:00:00`.

### 4.2 Active Countdown Screen

* **Layout (True-Black `#000000`):**
* **Circular Progress Ring:** Large centered `Canvas` `drawArc()` (`~300dp` diameter, `10dp` stroke, rounded caps) depleting smoothly clockwise at the display's native refresh rate (60/120Hz). Purple/lilac active arc over a muted dark gray track.
* **Center Stack:**
1. **Label:** Editable text (e.g., *"Two Minutes"*); tapping allows inline renaming.
2. **Remaining Time:** Large bold tabular-figure readout (`1:54` or `01:02:15`).
3. **Completion Timestamp:** Bell icon + exact wall-clock finish time (`🔔 21:42`), dynamically recalculated whenever paused/resumed.


* **Bottom Action Row:**
* Left: Dark gray pill button (`✕ Delete`) — cancels and returns to Setup Screen.
* Right: Red pill button (`⏸ Pause`) — pauses countdown and transitions into an accent-colored (`▶ Resume`) pill button.


* **Quick Time Add (Optional UX Polish):** Subtle `+1:00` pill beneath the ring while running to extend an active timer on the fly.


* **Multi-Timer Support:** Supports running multiple concurrent timers; if >1 timer is active, a compact vertical list or horizontal pager lets you switch between them, with a `+` FAB to add another.

### 4.3 Floating Mini-Timer & Android 16 Live Updates

* **Floating Mini-Timer ("Show mini timer" setting):**
* Requires `SYSTEM_ALERT_WINDOW` (*Display over other apps*), requested only when the user enables the toggle.
* When the user backgrounds the app while a timer is running, `TimerForegroundService` attaches a compact, draggable floating pill via `WindowManager` (`TYPE_APPLICATION_OVERLAY`).
* Displays mini progress ring, tabular countdown, and Pause/Resume + Close buttons. Snaps to left/right screen edges when released; tapping the body returns to the full Countdown Screen.


* **Android 16 Live Update Notification:**
* Uses Android 16's `Notification.ProgressStyle` (`setRequestPromotedOngoing(true)`) on the active timer's foreground notification.
* Renders a glanceable, real-time progress bar and Pause/Delete action buttons directly on the Pixel 10 Pro lock screen, Always-On Display, and status bar chip—even if the floating mini-timer is turned off.



### 4.4 Timer Completion & Overrun

* When `remainingMillis == 0`, fires `AlarmActivity` in **Timer Mode** (no missions):
* Plays configured Timer sound + vibration via `USAGE_ALARM`.
* Displays negative overrun counter (`-00:14`) so you know how long ago the timer expired.
* Two large pill buttons: **Dismiss** and **Restart**.



---

## 5. System Architecture & Android Internals

### 5.1 Tech Stack & Module Layout

* **Language & UI:** Kotlin 2.x, Jetpack Compose, Material 3, Compose Navigation.
* **Persistence:** Room (SQLite) in Device Protected Storage + Jetpack DataStore (Preferences) + Kotlinx Serialization.
* **Concurrency:** Kotlin Coroutines + `StateFlow` / `SharedFlow`.
* **DI:** Lightweight manual `AppContainer` in `Application` (zero reflection/KSP DI bloat).
* **Audio:** Android `MediaPlayer` (or Media3 `ExoPlayer`) bound to `AudioAttributes.USAGE_ALARM`.

```text
com.foss.clock/
├── app/                 # Application, AppContainer, Direct Boot context helper
├── data/
│   ├── db/              # Room DB, DAOs, Entities (Device Encrypted Storage)
│   ├── prefs/           # DataStore user settings
│   └── backup/          # JSON import/export serializer
├── domain/
│   ├── alarm/           # Next-trigger calculator, AlarmScheduler
│   ├── mission/         # MissionConfig, MissionRunner, MathGenerator, StepTracker, NfcMatcher
│   └── timer/           # TimerEngine (elapsedRealtime ticker), PresetManager
├── service/
│   ├── AlarmForegroundService.kt   # Audio, volume ramp, vibration, wake lock
│   ├── TimerForegroundService.kt   # Countdown ticker, Live Update notif, Mini-Timer overlay
│   └── BootReceiver.kt             # LOCKED_BOOT_COMPLETED & TIME_SET rescheduling
└── ui/
    ├── theme/           # True-black OLED Material 3 theme & Pixel haptics helper
    ├── alarm/           # AlarmListScreen, AlarmEditorSheet, NfcRegisterSheet
    ├── ringing/         # AlarmActivity, RingingScreen, Math/NFC/Step Mission screens, EscapeHatch
    └── timer/           # TimerSetupScreen (WheelPicker), TimerActiveScreen, MiniTimerOverlay

```

### 5.2 Exact Scheduling & Reliability Architecture

1. **Scheduling Alarms:** Always use `AlarmManager.setAlarmClock(AlarmClockInfo(triggerMillis, showIntent), pendingIntent)`. This is exempt from Doze/App Standby, wakes the CPU reliably, and integrates with Pixel's lock screen & At a Glance next-alarm display.
2. **Scheduling Timers:** Track active countdowns using `SystemClock.elapsedRealtime()` (monotonic clock immune to NTP/timezone shifts). On start/resume, schedule an exact `AlarmManager.setExactAndAllowWhileIdle(ELAPSED_REALTIME_WAKEUP, endElapsedRealtime, pendingIntent)` so the timer rings reliably even if the screen is off for hours.
3. **Direct Boot (Overnight Pixel Updates):**
* Instantiate the Room database and DataStore using `context.createDeviceProtectedStorageContext()`.
* Mark `BootReceiver`, `AlarmReceiver`, `AlarmForegroundService`, and `AlarmActivity` with `android:directBootAware="true"`.
* Listen for both `ACTION_LOCKED_BOOT_COMPLETED` and `ACTION_BOOT_COMPLETED`, plus `ACTION_TIME_CHANGED` and `ACTION_TIMEZONE_CHANGED` to immediately recalculate and reschedule all enabled alarms.


4. **Wake-to-Screen Pipeline:**
* `AlarmReceiver.onReceive()` acquires a partial `WakeLock` (15s safety timeout) and calls `startForegroundService(AlarmForegroundService)`.
* `AlarmForegroundService` posts an ongoing notification on a `IMPORTANCE_HIGH` channel with `setFullScreenIntent(activityPendingIntent, true)` and `setCategory(Notification.CATEGORY_ALARM)`.
* `AlarmActivity` sets `setShowWhenLocked(true)`, `setTurnScreenOn(true)`, and `WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON`.



### 5.3 Permissions & Pixel Sideloading Onboarding

Because the app is sideloaded on Android 15/16+, `USE_FULL_SCREEN_INTENT` is not auto-granted. On first launch (and via a persistent warning banner if revoked), the app runs a **Preflight Health Check**:

| Permission | Purpose | Acquisition Flow |
| --- | --- | --- |
| `USE_EXACT_ALARM` | Exact alarm & timer firing | Auto-granted in manifest (no prompt) |
| `USE_FULL_SCREEN_INTENT` | Show ringing UI over lock screen | Check `NotificationManager.canUseFullScreenIntent()`; deep-link to `Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` |
| `POST_NOTIFICATIONS` | Foreground service & Live Update timer notifications | Standard runtime prompt on onboarding |
| `ACTIVITY_RECOGNITION` | Hardware `TYPE_STEP_DETECTOR` | Just-in-time prompt when adding a Step Count mission |
| `NFC` | Tag UID reader mode | Normal manifest permission (hardware check via `NfcAdapter.getDefaultAdapter`) |
| `SYSTEM_ALERT_WINDOW` | Floating One UI Mini-Timer | Just-in-time deep-link to `ACTION_MANAGE_OVERLAY_PERMISSION` when user toggles "Show mini timer" |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep audio & countdown alive | Manifest declaration |
| `WAKE_LOCK`, `VIBRATE`, `RECEIVE_BOOT_COMPLETED` | Screen wake, haptics, reboot persistence | Normal manifest permissions |

---

## 6. Data Model & Persistence Schema

```kotlin
// --- Missions (Kotlinx Serialization) ---
@Serializable
sealed interface MissionConfig {
    @Serializable
    data class Math(
        val difficulty: Difficulty = Difficulty.MEDIUM, // EASY, MEDIUM, HARD
        val problemCount: Int = 3
    ) : MissionConfig

    @Serializable
    data class Nfc(
        val allowedTagUids: List<String>,              // Uppercase hex UIDs
        val tagLabels: Map<String, String> = emptyMap()
    ) : MissionConfig

    @Serializable
    data class StepCount(
        val targetSteps: Int = 30
    ) : MissionConfig
}

// --- Room Entities (Stored in Device Protected Storage) ---
@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,                                     // 0..23
    val minute: Int,                                   // 0..59
    val repeatDaysBitmask: Int = 0,                    // 0 = one-time; bits 0..6 = Mon..Sun
    val isEnabled: Boolean = true,
    val skipNextOccurrence: Boolean = false,
    val label: String = "",
    val ringtoneUri: String? = null,                   // null = default system alarm
    val volumePercent: Int = 85,                       // 10..100
    val gradualRampSeconds: Int = 30,
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 5,
    val maxSnoozeCount: Int = 0,                       // 0 = disabled
    val wakeUpCheckMinutes: Int? = null,               // null = disabled
    val missionsJson: String = "[]"                    // Serialized List<MissionConfig>
)

@Entity(tableName = "timer_presets")
data class TimerPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String = "",
    val durationMillis: Long,
    val sortOrder: Int = 0
)

@Entity(tableName = "active_timers")
data class ActiveTimerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String = "",
    val totalDurationMillis: Long,
    val remainingMillis: Long,
    val endElapsedRealtime: Long?,                     // Non-null when running; null when paused
    val isRunning: Boolean
)

```

* **JSON Backup / Restore:** One-tap export/import of `alarms`, `timer_presets`, and preferences (including registered NFC tag UIDs) via Android Storage Access Framework (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`), making Pixel factory resets or device migrations painless.

---

## 7. Edge Cases & Failure-Mode Matrix

| Scenario | Expected Behavior |
| --- | --- |
| **Overnight Pixel OS Update + Reboot** | `LOCKED_BOOT_COMPLETED` triggers `BootReceiver`, reads Device Protected Room DB, and reschedules all alarms before the user unlocks the phone. |
| **User Reboots Phone While Alarm Rings** | Active alarm state in Device Protected Storage persists; on boot completion, alarm immediately resumes ringing at the current mission step. |
| **Alarm Fires While Timer Is Running** | Alarm takes audio focus and launches full-screen over the timer; timer continues counting down in the background without losing accuracy. |
| **Bluetooth Headphones Connected Overnight** | Optional "Force Speaker for Alarms" setting routes alarm audio to the built-in speaker (or dual-routes) so you don't sleep through an alarm playing into earbuds on your nightstand. |
| **NFC Scan Attempted While Screen Is Locked** | If Pixel's "Require device unlock for NFC" is enabled, UI prompts biometric unlock (`requestDismissKeyguard()`) and immediately activates `enableReaderMode()` once unlocked. |
| **System Time / Timezone Changes (Travel)** | `ACTION_TIME_CHANGED` / `ACTION_TIMEZONE_CHANGED` triggers alarm recalculation; active timers remain unaffected because they run on monotonic `elapsedRealtime()`. |
| **Hardware Volume Down Pressed During Mission** | `AlarmActivity` intercepts `KEYCODE_VOLUME_DOWN` / `KEYCODE_VOLUME_UP` to prevent muting the alarm while a mission is incomplete. |
| **Screen Killed / Process Death Mid-Mission** | `AlarmForegroundService` holds `START_STICKY` and maintains the active mission index; tapping the persistent notification (or next audio tick) restores `AlarmActivity` to the exact mission step. |

---

## 8. Verification Plan & Phased Roadmap

### Hardware Verification Checklist (Pixel 10 Pro)

1. **Doze & Lock-Screen Test:** Set an alarm 45 minutes out, lock phone face-down, verify full-screen `AlarmActivity` wakes the screen and plays audio through DND + Bedtime Mode.
2. **Direct Boot Test:** Set an alarm 5 minutes out, reboot the Pixel, do *not* enter PIN, and confirm the alarm fires on time at the locked screen.
3. **NFC Test:** Register a blank NTAG215 sticker; verify silent dismissal via Reader Mode both with "Require device unlock for NFC" ON and OFF.
4. **Step Sensor Test:** Walk 30 steps indoors and confirm low-latency 1:1 count updates; shake the phone vigorously for 5 seconds and confirm anti-cheat debounce prevents easy gaming.
5. **Timer Drift & Overlay Test:** Run a 30-minute timer alongside the system clock, background the app to verify the floating Mini-Timer pill + Android 16 Live Update lock-screen progress bar, and verify exact completion.

### Phased Build Roadmap

* **Phase 1 — Foundation & Alarm Reliability:** Project setup (`minSdk = 35`, `targetSdk = 36`), Device Protected Room DB, `AlarmScheduler` (`setAlarmClock`), `AlarmForegroundService` (volume ramp + haptics), `AlarmActivity`, `BootReceiver`, and Preflight Permission Check (`canUseFullScreenIntent`).
* **Phase 2 — Alarm UI & Missions (Math + Step Count):** Alarm list/editor UI, `MissionRunner` state machine, custom Compose Math keypad, `TYPE_STEP_DETECTOR` mission screen, and Emergency Escape Hatch.
* **Phase 3 — NFC Mission & Wake-Up Check:** Tag registration bottom sheet (`enableReaderMode`), lock-screen unlock flow, multi-tag support, and post-dismissal Wake-Up Check.
* **Phase 4 — One UI-Style Timer Module:** 3-column infinite wheel picker with `PRIMITIVE_TICK` haptics, circular presets + CRUD, full-screen circular progress countdown screen, and `TimerForegroundService`.
* **Phase 5 — Mini-Timer, Live Updates & Polish:** Floating `SYSTEM_ALERT_WINDOW` mini-timer pill, Android 16 `Notification.ProgressStyle` Live Update integration, JSON backup/restore, and end-to-end Pixel 10 Pro soak testing.

Would you like to move into implementation now and scaffold the **Gradle setup, AndroidManifest, and Phase 1 core reliability layer**?