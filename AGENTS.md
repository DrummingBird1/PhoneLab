# AGENTS.md

Single source of truth for any AI agent working in this repository (Claude, Codex, Copilot, Cursor, Gemini, ChatGPT, Grok, OpenCode). `CLAUDE.md` only imports this file. The owner works in Hebrew: reply in Hebrew unless asked otherwise.

<!-- BEGIN core-rules v2 (generated from the shared core-rules.md; do not edit by hand) -->

## Core rules (apply to every agent)

- Read this file first. If `HANDOFF.local.md` or `NOTES.local.md` exist next to it, read them too (local only, not in git).
- Never push, force-push or create remotes unless the owner explicitly asks. Work on a branch named `agent/<tool>-<topic>`; merge to `main` only through a pull request.
- Never commit or print secrets (`.env`, keys, tokens). Keep personal paths, emails and private repo names out of tracked files.
- Package managers: JavaScript uses the one the repo's lockfile shows (`npm` for `package-lock.json`, otherwise `pnpm`), Python uses `uv`. Do not switch without being asked.
- Dev servers listen on `127.0.0.1` only, unless the owner asks otherwise.
- Do not delete or overwrite user data. Move it to an archive folder or ask first, and do a dry run before bulk changes.
- Make the smallest change that solves the task. Run this project's own check and test commands (see Run and Test in this file) and say what you ran and what you could not verify.
- If you have no access to the repository (a chat-only agent), return a unified diff or complete files, and list what the owner should verify.

<!-- END core-rules -->

## Project

**Senstrument** (formerly PhoneLab; the GitHub repository is `DrummingBird1/Senstrument`; package ids, the signing key, file names and the dashboard URL keep the old name) — an Android app that surfaces every hardware sensor, system info, thermal zone, battery health, a CPU benchmark, sensor tools and a guided device check, all in real time. App id `com.sensolab.devicemonitor` (`foss` flavor) and `com.sensolab.phonelab` (`play` flavor, see "Two product flavors"); distributed on GitHub Releases (APK) and headed for Google Play, F-Droid / IzzyOnDroid and other stores. License: **GPL-3.0-only** (`LICENSE`). A companion browser dashboard ("SensoLab Web") lives in `Web/`.

Language: **Java** (not Kotlin). UI: classic Android Views + **Material 3** Material Components (no Jetpack Compose).

## Repository layout

This **is** a git repo (branch `main`). Top-level folders plus the meta files (`.git`, `.gitignore`, `CLAUDE.md`, `AGENTS.md`, `.claude/`, `.github/`):

```
PhoneLab/
├── App/                 # ★ Android app = the Gradle project root (open THIS in Android Studio)
│   ├── gradlew, build.gradle, settings.gradle, key.properties.template
│   └── app/…            # the single :app module
├── Web/                 # SensoLab Web — Vite + TypeScript PWA, deployed to Cloudflare Pages from main
├── docs/                # Landing page (primary https://senstrument.pages.dev, mirrored on GitHub Pages), English + one folder per language (10) — edit all 11; shared assets/site.css
├── Assets/              # store-listing materials (description, icon, feature graphic, screenshots/)
│   └── dev-docs/        # changelogs, Material3 redesign plan (developer docs, not store copy)
├── .github/             # workflows, SECURITY, CONTRIBUTING, issue templates, translated READMEs (readme/)
├── fastlane/metadata/android/  # store listing per locale (en-US, he, es, ar): text, changelogs/<versionCode>.txt, images (en-US)
├── Distribution/        # things tied to shipping
│   ├── Keys/PhoneLab-Key   # signing key (git-ignored) — see "Signing key"
│   ├── fdroid/          # F-Droid build recipe (copy into an fdroiddata MR)
│   ├── play/README.md   # Google Play: first upload, service account, CI secrets, what Play shows about you
│   ├── play/console-answers.md  # copy-paste answers for Play Console declarations (FGS, health apps)
│   ├── stores/README.md # IzzyOnDroid, F-Droid, APKPure, Uptodown, … + store status table
│   └── derive_screenshots.py  # fastlane screenshots → Play (9:16, no alpha) + docs/ WebP
└── archive/             # local only, not in git: old versions & superseded builds (immutable, not edited)
```

`archive/` is git-ignored since 2026-12-29 (older commits still hold what was tracked). `archive/SensoLab V1.0.0/` is kept locally as an immutable snapshot under its original name.

## Build & run (Android)

From `App/`. **Use JDK 21** — set `JAVA_HOME` to the Microsoft OpenJDK 21 install (`C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot` at last check; the folder name changes with updates). The system JDK and Android Studio's JBR have drifted to JDK 25, which breaks the build tooling.

```powershell
.\gradlew assembleFossDebug          # APK at app/build/outputs/apk/foss/debug/
.\gradlew assembleFossRelease        # GitHub / F-Droid / stores APK (signed only if key.properties exists)
.\gradlew bundlePlayRelease          # AAB for Google Play
.\gradlew installFossDebug           # installs over ADB
.\gradlew test                       # JUnit unit tests (CI also runs connectedFossDebugAndroidTest on an emulator)
.\gradlew lintPlayRelease lintFossRelease  # lint; only findings not in app/lint-baseline.xml fail
.\gradlew publishPlayReleaseBundle   # Gradle Play Publisher → Play internal track (needs credentials)
```

**Two product flavors** (dimension `distribution`, `BuildConfig.PLAY_BUILD`): `play` (Google Play) differs only by the About tab's Rate button (shown), its "by Solvaris" link (hidden, because the linked page has a donation link) and the Gradle Play Publisher config; `foss` (GitHub, F-Droid and other stores) is the same app. The two flavors have **different application ids**: `foss` is `com.sensolab.devicemonitor`; `play` is `com.sensolab.phonelab`, because `com.sensolab.devicemonitor` was published in Play Console as a private (organization-restricted) app, has no public store page, and Google does not allow converting it to public. Never add organizations under Advanced settings > Google Play for organizations on the new Play app. Java package and `namespace` stay `com.sensolab.devicemonitor`; code must use `getPackageName()` / `${applicationId}`, never a hardcoded id. Everything lives in `src/main/`, and both builds have **no proprietary libraries and no `INTERNET` permission** — their merged manifests request identical permissions. There are no in-app purchases: the Play Billing tip jar was removed in v1.3.2 (v1.3.1, published on Play, still had it), so no payments profile is needed and Play doesn't show the developer's address. Anything Play-only goes in `src/play/` with a stub in `src/foss/`.

Toolchain: **Gradle 8.14.5** (wrapper), **AGP 8.13.2**, `compileSdk 36` / `targetSdk 36` / `minSdk 26`, JDK 21 (`sourceCompatibility VERSION_21`, core-library desugaring on). AGP 9 / GPP 4 are deliberately not used yet (both are breaking upgrades).

**Release signing** comes from `key.properties` in `App/` (git-ignored; see `key.properties.template`). Without it, release builds are produced **unsigned** instead of failing.

**R8 is on** for release (`minifyEnabled true`, `shrinkResources true`). `proguard-rules.pro` only keeps file/line info — AAPT and the AndroidX/Billing libraries supply the keep rules for manifest components, XML-referenced custom views, Workers and ViewModels. Add a rule only for something reached via reflection. Upload `app/build/outputs/mapping/playRelease/mapping.txt` with each Play release.

**Gradle Play Publisher** (`com.github.triplet.play` 3.13) uploads DRAFT releases of the `play` flavor to the internal track (`playConfigs` disables it for `foss`). Credentials: `App/play-service-account.json` (git-ignored) or the `ANDROID_PUBLISHER_CREDENTIALS` env var; without either the publish tasks don't exist. The Play listing lives in `app/src/play/play/` (Triple-T layout: `listings/<locale>/` for en-US, iw-IL, es-ES, es-419, ar; graphics in en-US only) — its full description deliberately differs from fastlane's (the Play build has `INTERNET`). Play's "What's new" is synced from `fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt` into the git-ignored `release-notes/` by `syncPlayReleaseNotes`, which runs before GPP's `generatePlayReleasePlayResources`; a missing changelog fails the publish. Setup steps: `Distribution/play/README.md`.

**CI** (`.github/workflows/`): `android-ci.yml` runs test + assembleDebug (both flavors) + `lintPlayRelease lintFossRelease` on push/PR; `android-release.yml` (manual) builds a signed `play` bundle from secrets and publishes it to the internal track; `web-ci.yml` covers `Web/`.

## Architecture

`MainActivity` shows one fragment at a time, chosen from a bottom bar (a side rail from 600dp wide, `layout-w600dp/`). `EXTRA_SCREEN` with the `SCREEN_*` constants is used by shortcuts, notifications and widgets; the legacy `start_tab` number is still mapped.

| Screen | Class | Role |
|---|---|---|
| Measure | `MeasureFragment` | Grid of every probe with live value and graph; search, reorder, hide; opens `ProbeActivity` (full graph) and Tools |
| Check | `DiagnosticsFragment` | 18 hardware tests (`DiagTest`) in three tracks (`DiagTrack`), run in `DiagnosticTestActivity`; history; text/PNG/PDF report; used-phone check that adds `DeviceSummary` (specs, `Benchmark`) to the report |
| Record | `RecordingsFragment` | Choose probes and rate (`RecordingSetup`), record, list; `RecordingViewActivity` views, compares and analyses CSV files |
| Monitor | `HardwareFragment` | Battery, CPU, display; opens `BatteryLabActivity` and `StressActivity` |
| Device | `SystemFragment` | Temperatures, specs, benchmark, export; opens `DeviceDetailsActivity` |

Tools, Settings and About open in `PanelActivity`. New activities must be declared in the manifest: lint does not catch a missing one.

**One data path for readings:** `Probe` (enum of everything measurable) → `ProbeHub` (registers sensors, microphone and location for the probes a screen asks for, and keeps a `Series` history per probe) → cards and `GraphView`. `SensorReadouts` turns raw values into text; `SoundMeter`, `GpsTracker` and `RecordingController` sit behind the hub and the screens. Graphs store the number as displayed, so they follow the unit setting.

**Edge-to-edge:** `EdgeToEdge.enable()` in `MainActivity` (and `DiagnosticTestActivity`); the root pads for status bar/cutout and the pager for the navigation bar. Full-panel diagnostic tests hide the system bars instead.

**Material 3:** theme parent is `Theme.Material3.DayNight.NoActionBar` with full color roles in `values/colors.xml` + `values-night/colors.xml`. The custom `?attr/colorBackground` used by layouts points at `android:colorBackground` so **dynamic color** (opt-in, `PhoneLabApp` + `AppPrefs.isDynamicColor`) recolors everything. Gauge band colors (`gauge_ok/warn/hot`) are intentionally fixed.

**Reusable views** (all follow one contract: preallocated paints, internal smoothing, main thread only):
- `SensorCardView` — M3 card with label / large value + unit / detail line.
- `GraphView` (two series, pinch and drag), `SparklineView`, `RadialGaugeView` (math in `GaugeMath`), `BubbleLevelView`, `RulerView`, `SeismographView`, `FigureEightView`, `TouchGridView`, `MultiTouchView`.

The gauge view (Settings, `AppPrefs.isGaugeView`) draws `RadialGaugeView` dials on the Measure cards (`GaugeRange` per probe; probes without one stay textual) and on the Device temperatures, RAM and storage (`SensorCardView.showGauge`). The Monitor screen is textual only.

Cards sit in platform `GridLayout`s whose column count is `@integer/grid_columns` (2 → 3 at w600dp → 4 at w840dp). Layout styles live in `values/styles_layout.xml` (`Widget.PhoneLab.GridCard`, `WideCard`, `Section`, `ScreenScroll`); type scale in `themes.xml` (`TextAppearance.PhoneLab.*`). Icons are vector drawables in `res/drawable/ic_*.xml` (tinted, no emoji in tab/card titles).

**Background work:** a single periodic `ThermalCheckWorker` (WorkManager, 15 min — class name kept because WorkManager persists it) runs thermal alerts, `AlertEngine` (user-defined `AlertRule`s with hysteresis in `AlertEvaluator`, stored by `AlertRules`, notified by `AlertNotifier`), `BatteryHistory.record()` (seven days), and the CPU-temp and battery widget refresh. `ThermalCheckWorker.reschedule()` is idempotent and enqueues only if something needs it. The charge alert is a separate chain of one-off jobs (`ChargeWatch` / `ChargeWatchWorker`, no foreground service). The sensor widget (`ProbeWidgetProvider`) shows the last reading `ProbeHub` recorded and reads once on tap (`ProbeWidgetRefreshActivity`). CSV recording is a `dataSync` foreground service (`CsvRecordingService`, handles the Android 15 `onTimeout`). It also starts with the `location` type when fine location is granted, because Android 10+ only delivers while-in-use location to a backgrounded app through a `location` FGS; it falls back to plain `dataSync` if Android refuses that. The service is `START_NOT_STICKY`: if the process dies the recording just ends (rows already flushed stay in the CSV) instead of a background restart opening a new file; `RecordingController` clears the "recording" UI when the service stops without its Stop button (notification, `onTimeout`).

Cross-cutting:
- **`AppPrefs`** — static facade over `SharedPreferences`: keys, mode constants and *every unit conversion* (`temp`, `speed`, `altitude`, `pressure`, …). Never format °C/km/h/hPa inline.
- **Battery current** is µA on some phones and mA on others; only read it through `BatteryInfo` (`normalizeCurrentMa`).
- **`CrashLog`** — keeps the last uncaught exception in private storage; only the About screen's share button moves it.
- **`ThermalZones`** — `/sys/class/thermal` reader with `cpu()`, `gpu()`, `skin()` keyword lists shared by the UI, worker, tile, widget and alerts.
- **`BatteryInfo`** — one snapshot of battery data (sticky broadcast + `BatteryManager`), shared by the Hardware tab, worker, alerts and diagnostics.

Theme switching: `MainActivity.recreateWithTheme()` writes the pref, sets the night mode and `recreate()`s. Unit changes don't recreate.

## Non-obvious things to know

- **`namespace` lives in `app/build.gradle`** (`com.sensolab.devicemonitor`); the manifest has no `package=`.
- **`TYPE_TILT_DETECTOR = 22`** is a hardcoded framework value with no public constant — don't "fix" it.
- **Thermal zones** are matched by keyword against `/sys/class/thermal/thermal_zone*/type`. When a zone shows N/A on a device, add a keyword to the right `ThermalZones` call; don't change the logic.
- **Permissions are contextual**: nothing is requested at launch (a one-time welcome dialog explains this). Cards that need a permission show "tap to grant" (`registerForActivityResult` launchers in `MeasureFragment`, `ProbeActivity`, `RecordingsFragment`, `SettingsFragment`, `DiagnosticTestActivity`). Heart rate and steps are only *registered* once granted — `registerListener()` throws `SecurityException` otherwise. Heart rate asks for `BODY_SENSORS` up to API 35 and `android.permission.health.READ_HEART_RATE` on API 36+ (`HEART_RATE_PERMISSION`; the manifest caps `BODY_SENSORS` at `maxSdkVersion 35`). Android revokes health permissions from apps without a rationale screen, so the exported `ViewPermissionUsageActivity` alias (`VIEW_PERMISSION_USAGE` + `HEALTH_PERMISSIONS`) points at `PermissionsRationaleActivity`, which opens the privacy policy. Keep inline `checkSelfPermission` calls next to `GpsTracker.start()` / `SoundMeter.start()` so lint's MissingPermission check sees them.
- **`OFFSCREEN_PAGE_LIMIT_DEFAULT`** is deliberate (battery): distant tabs unload so their sensors/mic/GPS stop.
- **`FileProvider` authority** is `${applicationId}.fileprovider`; exports go to `getExternalFilesDir(DOCUMENTS)`.
- **Network / privacy:** neither build has the `INTERNET` permission, and no library in the app can reach the network. Keep it that way: Play Billing, an ads / analytics / crash SDK or any web request would bring back `INTERNET`, a payments profile (whose address Play shows publicly), likely EU trader status and a non-empty Data safety form. The privacy policy (`docs/privacy.html`, live at https://senstrument.pages.dev/privacy) and `Assets/PhoneLab_Play_DataSafety.md` (answer: no data collected or shared) describe this. When a dependency, permission or backup rule changes, re-check both and edit them; the policy goes live on merge to `main`. The old `DrummingBird1/phonelab-privacy` repo is archived; versions up to 1.3.2 still link to its page.
- **Localization**: `res/values/strings.xml` (English) + full translations in `values-iw/` (Hebrew), `values-es/`, `values-ar/` — keep all four in sync (same key set). `generateLocaleConfig` (+ `res/resources.properties`) exposes them in Android 13+ per-app language settings. Hardcoded English left in code is limited to scientific/technical tokens (`X/Y/Z`, `m/s²`, `Pitch`, `Roll`, `drift`, `bias`, export file contents).
- **Themed icon:** the adaptive icon has a `<monochrome>` layer (reuses the foreground).

## Web dashboard (`Web/`)

Vite + TypeScript, no runtime dependencies, PWA. `pnpm run build | test | lint`. The primary site is https://senstrument-web.pages.dev: `.github/workflows/cloudflare-pages.yml` deploys `Web/dist` to Cloudflare Pages (project `senstrument-web`, and the same build to the old project `phonelab` so links in shipped apps keep working; headers in `Web/cloudflare/_headers` mirror `Web/vercel.json`; needs the `CLOUDFLARE_API_TOKEN` and `CLOUDFLARE_ACCOUNT_ID` secrets). The Vercel project `sensolab-web` is still Git-linked, but is no longer the primary address; `Web/vercel.json` holds its CSP and security headers.

**i18n:** `src/i18n.ts` exposes `t(english)` / `tf(english, vars)` — gettext-style, keyed by the exact English text — plus dictionaries in `src/i18n/{he,es,ar}.ts`. Card definitions stay English in source and are translated centrally in `render.ts` and the `ui.ts` setters (`setStatus`, `setField`, `addAction`, `setStateViz`, `setToggleState`). When you add or change UI text, add the same English key to all three dictionaries — `src/i18n.test.ts` scans the source for every string reaching `t()`/`tf()` or those setters (plus the card definitions) and fails on a missing, stale or diverging key; numbers/units and the tokens in its `KEEP_ENGLISH` list stay English. Dictionaries are lazy-loaded chunks (`loadDictionary()` runs before `main.ts` renders; the PWA precaches them for offline), so never call `t()` at module top level — it would run before the dictionary arrives and stay English. Hebrew/Arabic set `dir="rtl"`; use logical CSS properties (`inset-inline-*`, `margin-inline-*`, `text-align: end`). Physical instruments (axis bars, dials, level, signal bars) are pinned `direction: ltr`; mixed number/unit/word readouts use `unicode-bidi: plaintext`.

## Versioning

`app/build.gradle` is the source of truth: `versionCode 7`, `versionName "2.0.0"` (on GitHub Releases since 2026-12-29; not yet on Google Play). GitHub Releases with an APK: v1.0.0 → v1.1.0 (code 2) → v1.2.0 (code 3) → v1.3.0 (code 4; first GPL / `foss`-flavor release, published as a pre-release until QA'd) → v1.3.2 (code 6) → v2.0.0 (code 7). Google Play: 1.0 (code 1) in internal and closed testing since 2026-02; v1.3.1 (code 5) in production 2026-10-30, still with the Play Billing tip jar and `INTERNET`; **v1.3.2 (code 6) in production since 2026-10-31**, the first without them. Managed publishing is on: approved changes wait in Play Console's Publishing overview until someone publishes them. Play never accepts a `versionCode` twice. Developer changelogs live in `Assets/dev-docs/`; each release also needs `fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt` (≤ 500 chars, all four locales) because F-Droid / IzzyOnDroid read them.

**Cutting a release:** bump `versionCode` + `versionName`, add the changelogs, then `.\gradlew assembleFossRelease bundlePlayRelease`; tag `v<x.y.z>` and create a GitHub release with the foss APK attached as `Senstrument-v<x.y.z>.apk` (that name is what IzzyOnDroid / Obtainium pick up). Google Play: `.\gradlew publishPlayReleaseBundle` (or the manual *Android Release* workflow). If the screenshots change, run `uv run Distribution/derive_screenshots.py`. See `Distribution/stores/README.md` (status table — keep it current) and `Distribution/play/README.md`.

Release builds are not kept in git; local copies go in `Distribution/` (`*.apk` / `*.aab` are git-ignored).

## Signing key

The upload keystore is **`Distribution/Keys/PhoneLab-Key`** — a secret; back it up, losing it blocks updates under this app id. `Distribution/Keys/` is inside the repo working tree but fully git-ignored (`Keys/`, `*.keystore`, `*.jks`, `*.pepk`, `key.properties`, `play-service-account.json`, `*.aab`, `*.apk`). Before signing, verify it matches the Play Console upload key (`keytool -list -v -keystore Distribution\Keys\PhoneLab-Key`, compare SHA-256 with Play Console → App integrity).
