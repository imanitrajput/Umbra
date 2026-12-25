# Changelog

All notable changes to **Umbra** are documented in this file.

## [1.1.0] — 2026-12-21

First stable release (**out of beta**, `versionCode = 3`).

### Added
- **Default Start Page Picker:** Choose whether Umbra opens directly on **Dashboard**, **Room Clock**, **World Clock**, or **Photo Frame**.
- **Night-Mode Seconds Auto-Suppress:** Automatically pauses seconds when ambient light drops below `5 lux` (or Night Mode is active), dropping overnight redraws from `1 FPS` to `1/60 FPS`.
- **Soft Moonlight Night Accent:** Added a low-luminance neutral monochrome palette (`#888888` / `#666666`) alongside **Crimson** and **Amber**.
- **Configurable Photo Frame Interval & Instant Sleep:** Choose `10s`, `18s`, `30s`, or `60s` Photo Frame slide intervals, use the new **SLEEP** action in the top HUD, or enable **Double-Tap to Sleep** on the stand.
- **Hideable Corner Torch Button:** Option in **OLED & POWER** to hide the always-on bottom-right Red Torch button (moving Torch access into the auto-hiding top HUD).

### Changed
- **Portrait Always-Day Settings Redesign:** Redesigned Settings as a dedicated full-screen portrait Activity (`DreamSettingsActivity`) locked in high-contrast Day view, featuring a grouped Android Settings hub, drill-down sub-pages, and a 2-column categorized Clock Style gallery with zero extra dependencies.
- **Stable Release Status:** Graduated from `-beta` to stable `1.1.0` across app packaging and the Settings **About** card.

## [1.0.1-beta] — 2026-12-20

### Added
- **8 New Native Clock Styles (17 Total):** Added **Flip Clock**, **Nixie Tube**, **Cyber Slant**, **Neon Horizon**, **Camcorder**, **Scallop Dial**, **Squircle Dial**, and **Numeral Dial** (sharing a unified `BitmapClockCanvas` with Dot Matrix).
- **Screen Saver Settings Entry (`DreamSettingsActivity`):** Tapping the Settings gear next to Umbra inside **Android Settings → Display → Screen saver** now opens Umbra's settings sheet directly (in portrait/auto-rotate) instead of launching the clock screen.
- **About Section & Versioning:** Added an **About** section in Settings displaying the app version, MIT license info, and a clickable **GitHub** link (`github.com/imanitrajput/Umbra`).
- **Hide Photo Frame in Night Mode:** Added a toggle in Settings to automatically hide the Photo Frame page when ambient light drops below `5 lux` (`Night Mode`), restoring it when room lighting returns.
- **Easy Screensaver & Stand Exit:** Added a bottom-edge swipe-up gesture across all pages and enabled the `EXIT` HUD button inside Android's `DreamService` screensaver mode.
- **Git-Safe Release Signing:** Moved release keystore configuration to a git-ignored `keystore.properties` file.
- **Scoped LAN Cleartext Policy:** Added `network_security_config.xml` (trusting system + user CAs) and restricted cleartext `http://` Immich connections strictly to loopback, RFC1918 LAN IPv4/local IPv6, and `.local` / `.lan` / `.home.arpa` hosts.

### Changed
- **Tabbed Settings Redesign:** Reorganized Settings into 4 non-linear tabs (`CLOCK`, `WORLD & PHOTOS`, `OLED & POWER`, `SYSTEM`) with adaptive 2-column landscape cards and a top **Day / Night / Auto** toggle pill.
- **Screen Saver Settings Access:** Enabled the HUD Settings button, Room Clock long-press, and widget Configure buttons inside `UmbraDreamService` (launching `DreamSettingsActivity`), and added the required `MAIN` + `DEFAULT` filter so the gear icon appears in Android's Screen Saver picker.
- **Portrait Dream Split:** Automatically stacks the 2-Split Dashboard vertically when `DreamService` runs in portrait so date and alarm text never clip.
- **Auto-Hiding Dashboard Slot Indicators:** Vertical slot dots on the 2-Split Dashboard now fade out after `2s` (matching the horizontal page indicators) to prevent static edge pixels on OLED screens.

## [1.0.0-beta] — 2026-12-15

### Added
- Pure `#000000` AMOLED canvas with Crimson (`#FF1744`) and Warm Amber (`#FF8F00`) night-vision themes and automatic `< 5 lux` dimming.
- 4 horizontal modes: **2-Split Dashboard** (`60/40` with live Now Playing), **Centered Room Clock** (9 native Compose styles), **World Clock** (up to 3 cities + full IANA search), and **Ambient Photo Frame** (Photo Picker, SAF Folder Shuffle, local Immich server with 32 MB LRU cache, and Google TV–inspired MD3 Expressive masks).
- OLED burn-in protections (60s elliptical pixel shift, after-midnight outline numerals, optional opacity breathing, and auto-sleep with tap/motion/proximity wake).
- Native Android `DreamService` screensaver, charging + landscape dock auto-launch, Do Not Disturb sync, Quick Red Torch, Pomodoro/Wind-Down timer, and MIT license.
