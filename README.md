<div align="center">
  <img src="docs/logo.png" width="120" alt="Falarmy App Icon" />
  <h1>Falarmy</h1>
  <p>
    Free and open-source Alarmy alternative with chained mission based alarms (Math, Step Counts, NFC)
  </p>

  <p>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPLv3-blue.svg" alt="License: GPL-3.0-or-later" /></a>
    <img src="https://img.shields.io/badge/Android-15%2B%20(API%2035%2B)-3DDC84?logo=android&logoColor=white" alt="Android 15+ (API 35+)" />
    <img src="https://img.shields.io/badge/Kotlin-2.1.20-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.1.20" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose Material 3" />
    <img src="https://img.shields.io/badge/Version-0.1.0-8AA381" alt="Version 0.1.0" />
    <img src="https://img.shields.io/badge/Offline-100%25%20%7C%20Zero%20Telemetry-244225" alt="100% Offline, Zero Telemetry" />
  </p>

  <p>
    <a href="#features">Features</a> •
    <a href="#requirements--build">Build</a> •
    <a href="#permissions--sideloading-setup">Permissions</a> •
    <a href="#package-structure">Architecture</a> •
    <a href="#audio-credits">Credits</a> •
    <a href="spec.md">Spec</a>
  </p>
</div>

## Features

### Mission-Based Alarms & Flexible Scheduling
Manage repeating or one-time alarms on a true-black OLED screen, test alarms anytime, and fine-tune every detail—12h/24h time, weekday/weekend presets, **Skip next occurrence**, custom labels, volume, and gradual volume ramp.

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/alarm-list.png" width="240" alt="Alarm List" /><br />
      <sub><b>Alarm List</b> — Chained mission summaries &amp; Test Alarm</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/edit-alarm.jpg" width="240" alt="Edit Alarm" /><br />
      <sub><b>Edit Alarm</b> — Scheduling, skip next, volume &amp; gradual ramp</sub>
    </td>
  </tr>
</table>

### Chained Missions & Wake-Up Check
Ensure you are actually awake before an alarm can be dismissed. Chain multiple missions together (**Math** with Easy/Medium/Hard difficulty, **Step Count**, and **NFC** tag scanning), preview any mission before saving, and enable a **Wake-Up Check** (`1m`–`15m`) that sends a follow-up notification—if you don't tap **I'm Awake** within 60 seconds, the alarm rings again.

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/alarm-missions.jpg" width="240" alt="Chained Alarm Missions" /><br />
      <sub><b>Chained Missions</b> — Combine Math, Steps &amp; NFC with live preview</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/wake-up-check-notification.png" width="240" alt="Wake-Up Check Notification" /><br />
      <sub><b>Wake-Up Check</b> — Confirm you're awake within 60s or re-ring</sub>
    </td>
  </tr>
</table>

### Custom & Randomized Alarm Sounds
Pick from bundled Creative Commons tracks, import your own custom audio file, or turn on **Multi-select & Random** so Falarmy surprises you with a different track from your selection each morning.

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/alarm-sound-picker.jpg" width="240" alt="Alarm Sound Picker" /><br />
      <sub><b>Alarm Sound Picker</b> — Multi-select &amp; random playback or custom audio</sub>
    </td>
  </tr>
</table>

### One UI-Inspired Timer
Set durations quickly with a scroll-wheel picker and one-tap preset circles (such as Coffee, Tea, or Journal). Active timers display a crisp circular progress ring, exact completion time, `+1:00` quick-add, tap-to-label, and support for multiple concurrent timers.

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/timer-setup.png" width="240" alt="Timer Setup" /><br />
      <sub><b>Timer Setup</b> — Scroll-wheel picker &amp; quick presets</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/timer-running.png" width="240" alt="Running Timer" /><br />
      <sub><b>Active Timer</b> — Progress ring, finish time &amp; +1:00 quick-add</sub>
    </td>
  </tr>
</table>

## Requirements & Build

- **Android SDK:** `compileSdk = 36`, `minSdk = 35`, `targetSdk = 36`
- **JDK:** 17+
- **Dependencies:** Zero Google Play Services, zero analytics/telemetry, zero ads

```bash
# Run unit tests and build the debug APK
./gradlew testDebugUnitTest assembleDebug

# Install to a connected device
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Permissions & Sideloading Setup

### Core Lock-Screen Alarm Permissions
On first launch, Falarmy prompts you to grant the standard Android permissions needed to wake your device reliably over the lock screen:
- **Full-Screen Intents** — show the ringing/mission screen over the lock screen
- **Notifications** — display active alarm and timer foreground notifications
- **Exact Alarms** — fire alarms at the exact scheduled minute
- **Battery Unrestricted** — prevent the system from deferring background alarm/timer execution

### Power-Off Guard (Optional — Restricted Settings)
Power-Off Guard uses an Accessibility Service to block the power menu while an alarm is ringing. Because Android 13+ restricts Accessibility Services for sideloaded APKs (`adb` or manual APK installs), **Falarmy Power-Off Guard** will initially appear greyed out with *"Controlled by restricted setting"*.

Tap **Set up Power-Off Guard** in the app and follow the 3-step guide:
1. **Trigger the Restricted Settings prompt:** Tap **Open Accessibility**, then tap **Falarmy Power-Off Guard**. Android will show *"App was denied access"* — tap **Close** and return to Falarmy. *(Android hides the unlock option until you trigger this prompt once.)*
2. **Allow Restricted Settings in App Info:** Tap **Open App Info**, tap the **three-dot menu** (`⋮`) in the top-right corner, and select **Allow restricted settings** (confirm with your PIN or fingerprint).
3. **Enable Power-Off Guard:** Return to **Accessibility** and toggle **Falarmy Power-Off Guard** on.

*(Samsung One UI users: if Accessibility remains blocked, check that **Auto Blocker** is turned off under **Settings → Security and privacy**.)*

**Via ADB (optional):**
```bash
adb shell appops set com.foss.clock ACCESS_RESTRICTED_SETTINGS allow
```

## Package Structure

- `com.foss.clock.app` — `ClockApplication`, manual `AppContainer`, Direct Boot storage helper
- `com.foss.clock.data` — Room database (Device Protected Storage), DataStore preferences, JSON backup serializer
- `com.foss.clock.domain` — Alarm scheduling, mission configs/runner, monotonic timer engine
- `com.foss.clock.service` — `AlarmForegroundService`, `TimerForegroundService`, `AlarmReceiver`, `BootReceiver`
- `com.foss.clock.ui` — True-Black OLED Material 3 theme, Pixel haptics, Alarm/Ringing/Timer Compose UI

## Audio Credits

Bundled alarm tracks (promoted by [Chosic](https://www.chosic.com/free-music/all/)):

- **Forever Young** by AudioCoffee (https://www.audiocoffee.net/) — CC BY-SA 3.0
- **Sparks** by Chaël (http://chael-music.com/) — CC BY 3.0
- **Sea Breeze** by Roa (https://roa-music.com) — CC BY 3.0
- **Glow** by Scott Buckley (https://www.scottbuckley.com.au) — CC BY 4.0
- **Cooking** by Alex-Productions (https://onsound.eu/) — CC BY 3.0
- **Morning Coffee** by Sakura Girl (https://soundcloud.com/sakuragirl_official) — CC BY 3.0

## License

Licensed under the GNU General Public License v3.0 (`GPL-3.0-or-later`). See [LICENSE](LICENSE).
