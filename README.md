# Waktu Solat

A small Android widget that shows today's JAKIM E-Solat prayer times for your zone
(default: **TRG01 — Kuala Terengganu, Marang, Kuala Nerus**) with the next prayer
highlighted. The app itself is only a zone picker.

- 4×2 home-screen widget, Material You (dynamic) colours, Malay labels, 24-hour times.
- Next prayer is highlighted; after Isyak it highlights tomorrow's Subuh labelled `Subuh · esok`.
- Tapping the widget opens the app.
- Times come from JAKIM only — nothing is calculated on the device.

`minSdk 33` (Android 13) · `targetSdk 36` · Kotlin + Jetpack Glance + Compose Material 3.

## Data source

```
GET https://www.e-solat.gov.my/index.php?r=esolatApi/takwimsolat&period=year&zone=TRG01
```

The endpoint is **unofficial and undocumented**; JAKIM may move or change it without notice.
Times shown are JAKIM's responsibility, not this app's. The URL and response format live in
`data/JakimApi.kt` and `data/PrayerTimesParser.kt`, so swapping sources is a two-file change.

Note that JAKIM sends **Malay** month abbreviations (`04-Dis-2026`, `17-Ogos-2026`), not the
English ones `SimpleDateFormat`/`DateTimeFormatter` would produce; the parser handles both.

### Why a whole year and not a month

The original plan was "fetch a month, rotate locally". Two endpoint facts rule that out:

- `period=month` only ever returns the **current** month, and
- `period=duration` (the only way to ask for a specific date range) is broken server-side —
  every documented parameter combination returns HTTP 400/500 (verified 2026-12).

So there is no way to prefetch next month. `period=year` returns all 365 days in one ~77 KB
response, which means **one request per year**, no month-rollover gap, and no prefetch logic.
The cache keeps the current year plus the previous blob for a silent fallback.

## Build

Requirements: JDK 21 and an Android SDK with `platforms;android-36` and `build-tools;36.1.0`.

```fish
set -Ux ANDROID_HOME $HOME/Android/Sdk            # fish; use export in bash
fish_add_path $ANDROID_HOME/cmdline-tools/latest/bin $ANDROID_HOME/platform-tools

cd waktusolat
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

No system Gradle needed — the wrapper is committed. Never run Gradle with `sudo`.

## Install on your phone

```fish
adb devices -l
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then long-press the home screen → Widgets → **Waktu Solat** → drag into a 4×2 slot.

## Release

Push a tag (`v1.0`, `v1.1`, …) and `.github/workflows/release.yml` builds, signs and attaches
the APK to a GitHub Release. Repository secrets required:

| Secret | Meaning |
|---|---|
| `KEYSTORE_BASE64` | `base64 -w0 release.jks` |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | key alias inside the keystore |
| `KEY_PASSWORD` | key password |

`versionName` comes from the tag, `versionCode` from the workflow run number. The workflow
fails loudly if a secret is missing rather than shipping an unsigned APK.

Create the keystore once:

```fish
keytool -genkeypair -v -keystore release.jks -alias waktusolat \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 release.jks   # paste into KEYSTORE_BASE64
```

Keep `release.jks` out of git (already in `.gitignore`).

## How it works

| Piece | File | Notes |
|---|---|---|
| Widget UI | `widget/PrayerWidget.kt` | Glance, `SizeMode.Exact`, `GlanceTheme` + dynamic colour |
| Row building | `widget/WidgetState.kt` | Pure logic: highlight, `esok`, `--:--` fallback |
| Next prayer | `data/NextPrayer.kt` | First time strictly after now, in `Asia/Kuala_Lumpur` |
| Cache | `data/PrayerStore.kt` + `data/PrayerCache.kt` | One JSON blob in Preferences DataStore |
| Sync | `work/SyncWorker.kt` | Daily WorkManager check; fetches only when the year changed |
| Repaint | `widget/WidgetAlarms.kt` | Inexact `setAndAllowWhileIdle` at midnight and each boundary +5 s |

No Room, no DI, no Retrofit, no location permission, no exact-alarm permission.
Permissions: `INTERNET` and `RECEIVE_BOOT_COMPLETED` only.

## Tests

```fish
./gradlew :app:testDebugUnitTest
```

Covers the parser (Malay/English months, bad status, wrong zone, HTML error pages, incomplete
rows), next-prayer selection (including exactly-at-boundary and after-Isyak), widget row
rendering (`esok`, `--:--`, stale cache), the cache codec, and the vendored zone list.

## Known limits

- Not yet installed on a physical device: the 4×2 layout (5 rows in ~110 dp) is the tightest
  constraint. If a launcher clips the last row, raise `minHeight`/`targetCellHeight` to 3 rows
  instead of shrinking the 12 sp text.
- Battery optimisers on some ROMs delay the (inexact) repaint alarms by a few minutes. The
  highlight is still correct on the next launcher redraw.
- The widget shows times for the selected zone only, and a zone change invalidates the cache
  until the next sync completes.
