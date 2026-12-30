<div align="center">
  <img src="docs/logo.png" width="110" alt="Falarmy App Icon" />
  <h1>Falarmy</h1>
  <p>
    <strong>Open-source mission-based alarm clock for Android.</strong><br />
    An ad-free, subscription-free Alarmy alternative—force yourself awake with chained Math, Step Count, and NFC missions.
  </p>

  <p>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPLv3-blue.svg" alt="License: GPL-3.0-or-later" /></a>
    <img src="https://img.shields.io/badge/Android-15%2B%20(API%2035%2B)-3DDC84?logo=android&logoColor=white" alt="Android 15+ (API 35+)" />
    <img src="https://img.shields.io/badge/Offline-100%25%20%7C%20Zero%20Telemetry-244225" alt="100% Offline, Zero Telemetry" />
    <a href="https://github.com/sanjaymaniam/falarmy/releases"><img src="https://img.shields.io/badge/Version-0.1.6-8AA381" alt="Version 0.1.6" /></a>
  </p>

  <p>
    <a href="#why-falarmy">Why Falarmy</a> •
    <a href="#features">Features</a> •
    <a href="#install--build">Install &amp; Build</a> •
    <a href="#permissions--sideloading-setup">Permissions</a> •
    <a href="#package-structure">Architecture</a> •
    <a href="spec.md">Spec</a>
  </p>
</div>

## Why Falarmy?

Most mission-based alarm apps lock essential wake-up tools behind subscriptions, ads, or trackers. Falarmy gives you the core anti-oversleep toolkit in a fast, private, offline Android app:

- **Chained Missions to Dismiss:** Combine **Math** (Easy / Medium / Hard), **Step Count**, and **NFC** tag scanning in sequence—the alarm keeps ringing until every mission is completed.
- **Anti-Oversleep Safeguards:** **Wake-Up Check** (`1m`–`15m` later) re-rings if you don't tap **I'm Awake** within 60 seconds, and **Power-Off Guard** blocks the system power menu while an alarm is ringing.
- **Zero Subscriptions, Ads, or Tracking:** 100% offline with zero telemetry, zero Google Play Services, and no paywalled missions.
- **Built for Reliability:** Exact alarm scheduling, Direct Boot support, atmospheric frosted-glass UI, and a full-screen **Preview Alarm** / **Test Alarm** before bed.

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/alarm-list.png" width="190" alt="Alarm List" /><br />
      <sub><b>Alarm List</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/alarm-missions.jpg" width="190" alt="Chained Alarm Missions" /><br />
      <sub><b>Chained Missions</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/wake-up-check-notification.png" width="190" alt="Wake-Up Check Notification" /><br />
      <sub><b>Wake-Up Check</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/alarm-sound-picker.jpg" width="190" alt="Alarm Sound Picker" /><br />
      <sub><b>Randomized Sounds</b></sub>
    </td>
  </tr>
</table>

## Features

- **Missions & Anti-Oversleep**
  - **Chained Missions:** Stack multiple **Math**, **Step Count**, and **NFC** missions on a single alarm
  - **Full-Screen Preview Alarm:** Preview the ringing screen—including cover photo, custom message, tune, and missions—directly from the editor before saving
  - **Wake-Up Check:** Optional follow-up notification (`1m`, `3m`, `5m`, `10m`, or `15m` after dismiss) with sound that re-rings if **I'm Awake** isn't tapped within 60 seconds
  - **Power-Off Guard:** Optional Accessibility Service that dismisses the power menu while an alarm is actively ringing
- **Alarms & Audio**
  - **Flexible Scheduling:** Repeating or one-time alarms, 12h/24h support, weekday/weekend presets, custom labels, **Skip next occurrence**, and a snooze overlay that prevents disabling snoozed alarms
  - **Audio Controls:** Custom volume, gradual volume ramp, optional **lower volume on touch** (`0%`–`100%` slider with 15s mission countdown), **Read Current Time Aloud** (TTS), and **Test Alarm** anytime
  - **Custom & Randomized Sounds:** Bundled Creative Commons tracks, custom audio file import, and **Multi-select & Random** playback so you don't habituate to one tone
  - **Personalization:** Optional custom cover photo and wake-up message on the ringing screen
- **One UI-Inspired Timer** *(built because the Pixel timer lacks a repeat/restart button)*
  - **Quick Setup:** Scroll-wheel duration picker and one-tap circular presets (seeded with `10m`, `15m`, and `30m`, customizable with labels)
  - **Active Timer Controls:** Circular progress ring, exact completion time, `+1:00` quick-add, tap-to-label, multiple concurrent timers, an optional floating **Mini Timer** overlay, and a one-tap **Restart** button on completion
- **Design & Privacy**
  - **Material 3 Atmospheric UI:** Frosted-glass surfaces over shifting sky gradients (System, Light, and Dark modes), 7 accent presets (default **Mint**, plus Dynamic, Ochre, Lilac, Sky, Coral, and Amber), snappy spring motion, Pixel haptics, and Jetpack Compose UI
  - **Offline & Resilient:** Device Protected Storage (Direct Boot), JSON backup/restore, zero network permissions/telemetry

<details>
<summary>More screenshots (Alarm Editor &amp; Timer)</summary>
<br />
<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/edit-alarm.jpg" width="210" alt="Edit Alarm" /><br />
      <sub><b>Edit Alarm</b> — Scheduling, skip next &amp; gradual ramp</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/timer-setup.png" width="210" alt="Timer Setup" /><br />
      <sub><b>Timer Setup</b> — Scroll-wheel &amp; quick presets</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/timer-running.png" width="210" alt="Running Timer" /><br />
      <sub><b>Active Timer</b> — Progress ring &amp; +1:00 quick-add</sub>
    </td>
  </tr>
</table>
</details>

## Install & Build

Download the latest APK from [GitHub Releases](https://github.com/sanjaymaniam/falarmy/releases), or build from source:

- **Android SDK:** `compileSdk = 36`, `minSdk = 35`, `targetSdk = 36`
- **JDK:** 17+
- **Tech Stack:** Kotlin `2.1.20`, Jetpack Compose (Material 3), Room, DataStore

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

Additional permissions are only requested when you use optional features: **Activity Recognition** (Step Count mission), **NFC** (NFC tag mission), and **Display over other apps** (floating Mini Timer overlay).

### Power-Off Guard (Optional)
Power-Off Guard uses an Accessibility Service (`PowerMenuGuardService`) to dismiss the system power menu while an alarm is actively ringing.

> **Important for Banking / Regulated App Users:**
> Banking and regulated apps may block access or transactions whenever a **sideloaded** app has an Accessibility Service enabled during normal phone use.
> To use Power-Off Guard **without** triggering blocks in banking or regulated apps, use **Option 1** or **Option 2** below to grant `WRITE_SECURE_SETTINGS`. Falarmy will then keep the Accessibility Service **disabled during normal use**, automatically enabling it only while an alarm is ringing and turning it back off as soon as the alarm stops.

<details>
<summary>Option 1: Auto-Toggle via ADB (PC, Safe for Banking / Regulated Apps)</summary>

With USB Debugging enabled and your phone connected to a computer:
```bash
# Allow restricted settings (Android 13+ sideloaded APKs)
adb shell appops set com.foss.clock ACCESS_RESTRICTED_SETTINGS allow

# Grant WRITE_SECURE_SETTINGS so Falarmy auto-toggles Power-Off Guard only while ringing
adb shell pm grant com.foss.clock android.permission.WRITE_SECURE_SETTINGS
```
Once granted, Falarmy's Settings will show **`Power-Off Guard: Auto-Toggle (Banking Safe)`**. Make sure **Falarmy Power-Off Guard** is turned **off** in **Settings → Accessibility → Downloaded apps** during normal use (if you previously turned it on manually, turn it off and restart your phone to clear any app block).

</details>

<details>
<summary>Option 2: Auto-Toggle On-Device via Shizuku or LADB (No PC Required, Safe for Banking / Regulated Apps)</summary>

On Android 11+, you can grant the same permissions directly on your phone using **Wireless Debugging**:
1. Install **[Shizuku](https://shizuku.rikka.app/)** (or **LADB**) and pair it with **Developer options → Wireless debugging** on your phone.
2. Open a local shell (e.g., **Termux** or **aShell** authorized through Shizuku, or directly inside **LADB**) and run:
   ```bash
   pm grant com.foss.clock android.permission.WRITE_SECURE_SETTINGS
   ```
   *(If Android 13+ restricted settings also need unlocking via shell, run `appops set com.foss.clock ACCESS_RESTRICTED_SETTINGS allow` as well.)*
3. Confirm in Falarmy Settings that it shows **`Power-Off Guard: Auto-Toggle (Banking Safe)`**. You do not need to keep Shizuku running afterward—`WRITE_SECURE_SETTINGS` persists across reboots.

</details>

<details>
<summary>Option 3: Manual Accessibility Toggle (If You Don't Use Blocking Banking / Regulated Apps)</summary>

Because Android 13+ restricts Accessibility Services for sideloaded APKs, **Falarmy Power-Off Guard** will initially appear greyed out with *"Controlled by restricted setting"*.

Tap **Set up Power-Off Guard** in the app and follow the 3-step guide:
1. **Trigger the Restricted Settings prompt:** Tap **Open Accessibility**, then tap **Falarmy Power-Off Guard**. Android will show *"App was denied access"* — tap **Close** and return to Falarmy. *(Android hides the unlock option until you trigger this prompt once.)*
2. **Allow Restricted Settings in App Info:** Tap **Open App Info**, tap the **three-dot menu** (`⋮`) in the top-right corner, and select **Allow restricted settings** (confirm with your PIN or fingerprint).
3. **Enable Power-Off Guard:** Return to **Accessibility** and toggle **Falarmy Power-Off Guard** on.

*(Samsung One UI users: if Accessibility remains blocked, check that **Auto Blocker** is turned off under **Settings → Security and privacy**.)*

> If a banking or regulated app blocks access after enabling Option 3, go to **Settings → Accessibility → Downloaded apps**, turn **off** **Falarmy Power-Off Guard**, and **restart your phone**.

</details>

## Package Structure

- `com.foss.clock.app` — `ClockApplication`, manual `AppContainer`, Direct Boot storage helper
- `com.foss.clock.data` — Room database (Device Protected Storage), DataStore preferences, JSON backup serializer
- `com.foss.clock.domain` — Alarm scheduling, mission configs/runner, monotonic timer engine
- `com.foss.clock.service` — `AlarmForegroundService`, `TimerForegroundService`, `AlarmReceiver`, `TimerReceiver`, `BootReceiver`, `PowerMenuGuardService`, `PowerMenuGuardController`
- `com.foss.clock.ui` — Atmospheric Material 3 theme with frosted glass, snappy motion tokens, Pixel haptics, and Alarm/Ringing/Timer Compose UI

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
