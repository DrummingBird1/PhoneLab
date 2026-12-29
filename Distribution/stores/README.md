# Publishing PhoneLab outside Google Play

Google Play (the `play` flavor) has its own guide: [`../play/README.md`](../play/README.md).

Everything outside Google Play ships the **`foss` flavor**: no proprietary libraries and
no `INTERNET` permission (the `play` build is the same app plus a Rate button). Build it with:

```powershell
cd App
.\gradlew assembleFossRelease   # → app/build/outputs/apk/foss/release/app-foss-release.apk
```

Every GitHub release attaches that APK as `Senstrument-v<version>.apk`. Store listing text,
icon, feature graphic, screenshots and per-version changelogs live in
[`fastlane/metadata/android/`](../../fastlane/metadata/android/) (en-US, he, es, ar) —
F-Droid and IzzyOnDroid read them straight from the repo; for other stores, copy from there.

**Upload-key certificate (SHA-256):**
`0eaee64d2185b10f2d3b902836fcdd070239041ba0ae3e5dc1f65d885ffbd20f` (CN=Idan)

## Signatures: users can't switch sources freely

| Source | Signed with |
|---|---|
| Google Play | Google's app-signing key (Play App Signing) |
| GitHub Releases, IzzyOnDroid, APKPure, Uptodown, Aptoide, … | the upload key above |
| F-Droid main repo | F-Droid's own key (unless reproducible builds are set up) |

Android refuses to update an app signed with a different key, so moving between these
groups means uninstalling first (local data is lost). Say so in store descriptions where
it matters.

## Status

Last updated 2026-12-11. Update this table whenever a submission moves.

| Store | Who | Status |
|---|---|---|
| GitHub Releases | you (tag + release) | ✅ v2.0.0 is the Latest release (2026-12-29, `Senstrument-v2.0.0.apk`); v1.3.0 stays a pre-release |
| Obtainium | nothing to submit | ✅ users add `https://github.com/DrummingBird1/Senstrument` |
| Google Play | you (Play Console) | ⚠️ not publicly available (checked 2026-11-21): `com.sensolab.devicemonitor` is in production (v1.3.2, code 6) but restricted to one organization in Play Console (a private app, no public page, 404), and Google does not allow converting it to public. Move in progress to a new public app, `com.sensolab.phonelab` (the `play` flavor id; app not yet created in Play Console). Old listing notes: store listing in en-US, he, es-ES, es-419 and ar was published 2026-10-31. store listing in en-US, he, es-ES, es-419 and ar published 2026-10-31 (submissions #7 and #8), no declarations pending ([guide](../play/README.md), [answers](../play/console-answers.md)) |
| IzzyOnDroid | you (Codeberg account) | ⛔ on hold: its [AI policy](https://izzyondroid.org/docs/general/AppInclusionPolicy/#ai-policy) rejects apps whose code was written with generative AI, and the request form asks how much was used (see below) |
| F-Droid | you (GitLab account) | ⬜ recipe ready in [`../fdroid/`](../fdroid/); merge request to fdroiddata not opened |
| APKPure | you (developer account) | ⬜ |
| Uptodown | you (developer account) | ⬜ |
| Aptoide | you (developer account) | ⬜ |
| Samsung Galaxy Store | you (seller account) | ⬜ optional |
| Huawei AppGallery | you (verified developer) | ⬜ optional |
| Amazon Appstore | you (developer account) | ⬜ optional — Fire tablets only now |

## IzzyOnDroid (fastest F-Droid-compatible route)

Usually live within days; F-Droid clients (F-Droid, Droid-ify, Neo Store) can add the repo.
It picks the APK from GitHub releases, so new versions show up automatically.

**On hold (checked 2026-10-31):** the [App Inclusion Policy](https://izzyondroid.org/docs/general/AppInclusionPolicy/#ai-policy)
says apps created fully or in part by generative AI tools will most likely be rejected
("vibe-coded apps will be rejected"); only README/changelog text and read-only uses
(research, debugging, look-ups) are accepted. The request form has a required
*AI Tools Usage* section, and lack of transparency can get an app rejected later. Most of
PhoneLab's code was written with Claude, so an honest request would most likely be
turned down. The technical requirements are met (GPL-3.0, no trackers, signed `foss` APK of
about 2.6 MB on GitHub releases, Fastlane metadata).

If you request it anyway:

1. Open an issue at <https://codeberg.org/IzzyOnDroid/repodata/issues> with the
   *"App Inclusion Request"* template (requests moved there from GitLab).
2. Repo: `https://github.com/DrummingBird1/Senstrument` · package `com.sensolab.devicemonitor` ·
   license GPL-3.0 · APK asset `*-v*.apk` (the foss build) · metadata in `fastlane/` ·
   Google Play link `https://play.google.com/store/apps/details?id=com.sensolab.phonelab` (once the new public Play app is live; the old id has no public page) ·
   categories *Science & Education*, *System* · build: `cd App && ./gradlew assembleFossRelease`.
3. Fill in the *AI Tools Usage* section truthfully, and mention the signing-cert SHA-256 above.
4. After it's live, add the IzzyOnDroid badge to the README.

## F-Droid (main repository)

Slower (reviews take weeks) and F-Droid builds the APK itself from the tag.

1. Fork <https://gitlab.com/fdroid/fdroiddata>.
2. Copy [`../fdroid/com.sensolab.devicemonitor.yml`](../fdroid/com.sensolab.devicemonitor.yml)
   to `metadata/com.sensolab.devicemonitor.yml` in the fork.
3. Optional local check (Linux/WSL, with `fdroidserver` installed):
   `fdroid readmeta && fdroid lint com.sensolab.devicemonitor && fdroid build -v -l com.sensolab.devicemonitor`
4. Commit, push and open a merge request with the *"App inclusion"* template. The fdroiddata
   CI builds it; reply to reviewer comments there.
5. Later releases: just push a new `v<x.y.z>` tag with a bumped `versionCode` — the recipe's
   `UpdateCheckMode: Tags` + `AutoUpdateMode: Version` picks it up. Add
   `fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt` for each release.

Recipe notes: it builds `App/app` with the `foss` flavor; the `prebuild` line deletes the
`playImplementation` Billing dependency so F-Droid's scanner never sees a non-free library.

## APKPure / Uptodown / Aptoide

All three accept a plain APK through a free developer console:

- APKPure — <https://developer.apkpure.com>
- Uptodown — <https://developer.uptodown.com>
- Aptoide — <https://connect.aptoide.com>

Upload `Senstrument-v<version>.apk` from the GitHub release, then paste the title, short and
full description from `fastlane/metadata/android/<locale>/`, the 512×512 icon, the
1024×500 feature graphic and the screenshots from `en-US/images/`. Category: *Tools*.
Some of them ask you to prove you own the package name (usually by uploading an APK signed
with the same key, or a signed file) — the upload key above covers that.

## Samsung Galaxy Store / Huawei AppGallery / Amazon Appstore (optional)

- Samsung — <https://seller.samsungapps.com> (seller account; reviews take ~1 week).
- Huawei — <https://developer.huawei.com/consumer/en/appgallery> (identity verification).
- Amazon — <https://developer.amazon.com/apps-and-games> — since Aug 2025 the Amazon
  Appstore only serves Fire devices, so the audience is Fire tablets.

Each needs its own account; upload the same foss APK and the fastlane listing text.
