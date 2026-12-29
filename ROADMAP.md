# Senstrument (formerly PhoneLab) roadmap

This is a plain overview of where Senstrument stands. It lists what has shipped, what is in progress, what is planned and what is only an idea. It makes no promises about dates, and items can change or be dropped.

## Shipped

- **v1.0.0 to v1.2.0**: the original sensor dashboard, system and thermal info, CPU benchmark, light and dark themes, unit conversion, spec export and CSV recording. See [`Assets/dev-docs`](Assets/dev-docs) for the changelogs.
- **v1.3.0** (published as a pre-release): the first GPL-3.0 release, with a `foss` build that has no `INTERNET` permission.
- **v1.3.2**: the in-app tip jar and Google Play Billing were removed, so neither build has the `INTERNET` permission or in-app purchases; the privacy policy and store listing (English, Hebrew, Spanish, Arabic) were updated to match. This is now the latest GitHub release.
- **Material 3 redesign**: Material 3 theme with optional dynamic color, a shared card component, a three-level type scale, real gauges (radial and bar) in visual mode, vector icons instead of emoji, and scrollable tabs that fit narrow screens.
- **New tabs and features**: Hardware (battery health, charging power, estimated capacity, cycles, 24 hour history), Tools (bubble level, compass calibration, metal detector, vibration analyzer), Device check (11 guided hardware tests with a shareable report), and custom sensor alerts.
- **Platform work**: target SDK 36, edge-to-edge layout, themed icon, per-app language, release builds with R8, Gradle Play Publisher setup, and CI with lint.
- **Languages**: English, Hebrew, Spanish and Arabic in the app and in the web dashboard.
- **Senstrument Web** (formerly SensoLab Web): a browser dashboard (PWA) with the same four languages and right-to-left layout.

## In progress

- **2.0, the Senstrument release** (built, not yet published): new name and look, bottom navigation and a side rail on wide screens, sensor graphs, recordings viewer and analysis, 18 device tests with report history, new tools, battery lab, stress test, device details, battery widget, compass, sensor widget, charge alert, GPS route view, and a matching web app. Tested on a real phone, with an emulator job in CI that opens every screen.
- A landing page in 11 languages and the privacy policy at [senstrument.pages.dev](https://senstrument.pages.dev).

## Planned

- Publish 2.0 on GitHub Releases and Google Play.
- Submit the F-Droid recipe.
- Fix whatever real-device testing turns up.

## Ideas

These are not commitments.

- More sensors and thermal zones as devices expose them.
- Upgrades that need a migration, such as newer Android Gradle Plugin and Gradle Play Publisher versions.

## Suggest something

Open an [issue](https://github.com/DrummingBird1/Senstrument/issues) to suggest a feature or report a bug.
