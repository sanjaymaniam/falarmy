# Falarmy

A privacy-first, 100% offline, open-source Android clock application engineered for the Google Pixel 10 Pro. Combines an Alarmy-style mission-based alarm clock (Math, NFC, Step Count) with a One UI-inspired Timer in a true-black OLED Material 3 interface.

See [spec.md](spec.md) for the full product and technical specification.

## What Falarmy Offers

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

## Requirements

- **Android SDK:** `compileSdk = 36`, `minSdk = 35`, `targetSdk = 36`
- **JDK:** 17+
- **Dependencies:** Zero Google Play Services, zero analytics/telemetry, zero ads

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
