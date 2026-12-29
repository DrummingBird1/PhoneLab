# Contributing

Bug reports and feature ideas are welcome: [open an issue](https://github.com/DrummingBird1/Senstrument/issues/new/choose). Report security problems privately, as described in [SECURITY.md](SECURITY.md).

## Build the app

Requirements: **JDK 21**, Android SDK 36 and the bundled Gradle wrapper.

```bash
cd App
./gradlew assembleFossDebug    # APK in app/build/outputs/apk/foss/debug/
./gradlew test                 # unit tests
./gradlew lintPlayRelease lintFossRelease
```

There are two flavors: `foss` (GitHub, F-Droid and other stores) and `play` (Google Play, adds the Rate button). Neither has proprietary libraries, in-app purchases or the `INTERNET` permission, and it should stay that way.

A signed release needs `App/key.properties` (copy `key.properties.template`). Without it, release builds are unsigned.

## Web dashboard

```bash
cd Web
pnpm install
pnpm run test && pnpm run lint && pnpm run build
```

## Pull requests

Work on a branch and open a pull request against `main`. Keep the four app languages in sync, and the matching dictionaries in `Web/src/i18n/`.

## Layout

| Folder | What it holds |
|---|---|
| `App/` | the Android project (open this in Android Studio) |
| `Web/` | the browser dashboard (Vite + TypeScript) |
| `docs/` | the website, in 11 languages, and the privacy policy |
| `Assets/`, `fastlane/` | store listing texts and images |
| `Distribution/` | store guides and the F-Droid recipe |
| `archive/` | frozen older versions |

[AGENTS.md](../AGENTS.md) describes the architecture and the non-obvious parts.
