<div align="center">

<img src="Assets/PhoneLab_icon_512x512.png" width="96" alt="Senstrument icon">

# Senstrument

*PhoneLab → Senstrument (2.0)*

**Every hardware sensor, system stat, and thermal zone on your phone — live, in one app.**

[![Android CI](https://github.com/DrummingBird1/PhoneLab/actions/workflows/android-ci.yml/badge.svg)](https://github.com/DrummingBird1/PhoneLab/actions/workflows/android-ci.yml)
[![Latest release](https://img.shields.io/github/v/release/DrummingBird1/PhoneLab)](https://github.com/DrummingBird1/PhoneLab/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/DrummingBird1/PhoneLab/total)](https://github.com/DrummingBird1/PhoneLab/releases)

**Read this in:** English · [עברית](README.he.md) · [Español](README.es.md) · [العربية](README.ar.md)

**Roadmap:** see [ROADMAP.md](ROADMAP.md)

[**⬇ Download the latest APK**](https://github.com/DrummingBird1/PhoneLab/releases/latest) · [Website](https://senstrument.pages.dev/) · [Privacy Policy](https://senstrument.pages.dev/privacy)

</div>

---

## What is Senstrument?

Senstrument is an Android app for anyone who wants to know exactly what their device's hardware is doing right now — developers testing sensor behavior, tech enthusiasts, gamers watching thermals, or anyone just curious what's inside their phone.

No ads. No account. No background services when you're not using it. The app only ever reads sensors and system files already exposed to any Android app and it has **no internet permission at all**, on Google Play and on GitHub / F-Droid alike. See the [Privacy Policy](https://senstrument.pages.dev/privacy) for the full picture.

Senstrument was built with the help of AI and reviewed by the developer.

## Screenshots

<div align="center">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_measure.png" width="180" alt="Measure screen">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_monitor.png" width="180" alt="Monitor screen">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_device_check.png" width="180" alt="Device check">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4_tools.png" width="180" alt="Tools">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5_device.png" width="180" alt="Device screen">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6_record.png" width="180" alt="Recordings">
</div>

## Features

**Measure**

- Live readings and a history graph for up to 24 hardware sensors, GPS speed and altitude, and sound level, as text or gauge dials
- Full-screen graph per sensor with pinch zoom
- Search, reorder and hide cards

**Tools**

- Bubble level, inclinometer and screen ruler
- Compass with true north and calibration, and a metal detector
- Light meter, vibration and sound spectrum

**Device check**

- 18 guided tests in a quick, full or used-phone-buying track
- Keeps past results and shares a report as text, picture or PDF

**Record**

- Choose sensors and rate, add markers, or start when the phone moves
- Draws the GPS route of a recording
- View, compare and analyse recordings in the app, or share them as CSV

**Monitor and device**

- Battery lab: charge and discharge power, time estimates, a charge alert and a week of history
- Stress test that shows thermal slowdown and stops at a temperature limit
- Temperatures, CPU frequencies, benchmark including storage speed
- Cameras, codecs, display modes, DRM level and every sensor, as shareable text
- Alerts, widgets for battery, CPU temperature or any sensor, Quick Settings tile

Available sensors differ between devices; the app marks what yours lacks. English, Hebrew, Spanish and Arabic. Free and open source (GPL-3.0). Built with the help of AI and reviewed by the developer.

## Senstrument Web

A companion browser-based sensor dashboard lives in this repo under [`Web/`](Web/) and runs live at **[phonelab-4de.pages.dev](https://phonelab-4de.pages.dev)** — no install needed. It mirrors what the Web Platform exposes on your current browser/device: motion & orientation sensors, GPS, ambient light, an internet speed test, and CSV/PNG export of everything it reads. Everything runs client-side; nothing is sent anywhere.

## Download

- **APK:** grab `PhoneLab-v<version>.apk` from the **[Releases page](https://github.com/DrummingBird1/PhoneLab/releases)** — every release lists what changed in plain language.
- **Obtainium:** add `https://github.com/DrummingBird1/PhoneLab` to get updates straight from GitHub releases.
- **F-Droid:** planned (the build recipe is ready). **IzzyOnDroid:** on hold.
- **Google Play:** coming soon.

Every build (GitHub / F-Droid and Google Play alike) contains no proprietary libraries and has no internet permission. The Google Play build is signed by Google, so switching between Play and an APK install requires uninstalling first.

## Building from source

Requirements: **JDK 21**, Android SDK 36, and the Gradle wrapper (bundled — no separate Gradle install needed).

The app has two flavors: `foss` (GitHub, F-Droid and other stores — no proprietary libraries) and `play` (Google Play, adds the Rate button). Neither has proprietary libraries or in-app purchases.

```bash
cd App
./gradlew assembleFossDebug    # debug APK → app/build/outputs/apk/foss/debug/
./gradlew assembleFossRelease  # release APK → app/build/outputs/apk/foss/release/
./gradlew test                 # JUnit unit tests
```

A signed release build needs a signing key: copy `App/key.properties.template` to `App/key.properties` and fill in your own keystore details. Without `key.properties`, release builds still compile — just unsigned.

See [AGENTS.md](AGENTS.md) for the full architecture walkthrough (fragments, helper classes, permission model, non-obvious quirks) — it's the same orientation doc used for AI-assisted development on this repo, and doubles as living technical documentation.

## Tech stack

Java, classic Android Views + Material Components (no Compose), a bottom bar (a side rail on wide screens) switching fragments, `WorkManager` for background thermal checks, a foreground `Service` for CSV recording, `TileService` for the Quick Settings tile, `AppWidgetProvider` for the home screen widgets. The Web dashboard is Vite + TypeScript, no framework.

## Project layout

```
PhoneLab/
├── App/            the Gradle project — open this in Android Studio
├── Web/            the browser dashboard (Vite + TypeScript)
├── Assets/         store listing copy, icons, screenshots, changelogs
├── fastlane/       store listing text, icon and screenshots (F-Droid / IzzyOnDroid)
├── Distribution/   F-Droid recipe and store guide (builds and keys are git-ignored)
└── archive/        frozen snapshots of older versions
```

## License

Senstrument is free software, licensed under the **[GNU General Public License v3.0](LICENSE)** (GPL-3.0-only). You may use, study, share and modify it; distributed modified versions must stay under the same license with their source available.

<!-- solvaris-links:start -->

---

<p align="center">
  <b>Made by Solvaris</b><br>
  <a href="https://solvaris-website.pages.dev/projects/phonelab/">Project page</a> · <a href="https://solvaris-website.pages.dev/">More apps, games and extensions</a>
</p>

<p align="center">
  <a href="https://www.youtube.com/@solvaris-studio"><img src="https://img.shields.io/badge/YouTube-FF0000?logo=youtube&amp;logoColor=white" alt="YouTube"></a>
  <a href="https://www.instagram.com/sol.varis/"><img src="https://img.shields.io/badge/Instagram-E4405F?logo=instagram&amp;logoColor=white" alt="Instagram"></a>
  <a href="https://www.tiktok.com/@solvaris1"><img src="https://img.shields.io/badge/TikTok-000000?logo=tiktok&amp;logoColor=white" alt="TikTok"></a>
</p>

<p align="center">
  This project is free. If it helps you, you can support its development:
</p>

<p align="center">
  <a href="https://ko-fi.com/solvaris1"><img src="https://img.shields.io/badge/Ko--fi-FF5E5B?logo=kofi&amp;logoColor=white" alt="Ko-fi"></a>
  <a href="https://buymeacoffee.com/solvaris"><img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-FFDD00?logo=buymeacoffee&amp;logoColor=black" alt="Buy Me a Coffee"></a>
  <a href="https://www.patreon.com/c/Solvaris"><img src="https://img.shields.io/badge/Patreon-FF424D?logo=patreon&amp;logoColor=white" alt="Patreon"></a>
</p>

<!-- solvaris-links:end -->
