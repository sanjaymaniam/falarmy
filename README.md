# Falarmy

A privacy-first, 100% offline, open-source Android clock application engineered for the Google Pixel 10 Pro. Combines an Alarmy-style mission-based alarm clock (Math, NFC, Step Count) with a One UI-inspired Timer.

See [spec.md](spec.md) for the full product and technical specification.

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
