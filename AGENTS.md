# Project Guidelines

## Project Shape

- This is a single-module Android app using Kotlin, Jetpack Glance for the home-screen widget, and Compose Material 3 for the zone picker.
- Read [README.md](README.md) for the authoritative product behavior, data-source notes, release process, and known launcher limitations.
- The widget rendering boundary is [PrayerWidget.kt](app/src/main/java/dev/hayyan/waktusolat/widget/PrayerWidget.kt); pure row and phase logic belongs in [WidgetState.kt](app/src/main/java/dev/hayyan/waktusolat/widget/WidgetState.kt).

## Architecture Invariants

- Keep the widget Glance-based. Do not introduce a parallel `RemoteViews` implementation.
- Keep network access out of widget rendering and `WidgetRows`; rendering must remain instant from cached state.
- Preserve `SizeMode.Exact`, size-aware metrics, `WidgetSnapshots.requestRefresh()`, and the `Asia/Kuala_Lumpur` time zone when changing time-dependent behavior.
- Keep widget metadata, picker preview, and runtime rendering visually consistent.
- Add or update focused unit tests under `app/src/test` when changing row selection, formatting, phases, cache behavior, or other pure logic.

## Build and Test

- Use the committed wrapper: `./gradlew :app:testDebugUnitTest :app:assembleDebug`.
- The expected environment is JDK 21 with Android SDK platform 36 and build-tools 36.1.0; do not use `sudo` with Gradle.
- For a widget visual change, also inspect the result on a launcher at the minimum 4x2 size and at least one resized height. Check light/dark dynamic colors, long labels, missing data, and the highlighted next-prayer row.

## Device and Launcher QA

- Confirm ADB sees the target before installing: `adb devices -l`.
- If more than one device appears, select one explicitly on every command: `adb -s SERIAL devices -l`, `adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk`.
- Prefer a stable USB serial when available. Network ADB serials may contain `._adb-tls-connect._tcp` and can disappear when the device changes network.
- Build before install: `./gradlew :app:assembleDebug`.
- Install the debug APK without removing app data: `adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk`.
- Open the zone picker when needed: `adb -s SERIAL shell am start -n dev.hayyan.waktusolat/.MainActivity`.
- Place or resize the widget through the launcher UI. Verify the minimum 4x2 layout and at least one taller layout such as 4x3; Android does not provide a reliable generic ADB command to place a widget.
- Capture visual evidence from the device: `adb -s SERIAL exec-out screencap -p > /tmp/waktusolat-widget.png`.
- Inspect launcher accessibility and widget bounds when needed: `adb -s SERIAL shell uiautomator dump /sdcard/window.xml` followed by `adb -s SERIAL shell cat /sdcard/window.xml`; use `adb -s SERIAL shell dumpsys appwidget` for provider and widget-instance details.
- Check the live widget in light and dark mode, long labels, missing data, the highlighted next-prayer row, Friday `Jumaat`, and after-Isyak `Subuh · esok`.
- Do not treat a successful APK install as visual validation. Record whether launcher placement, resizing, screenshot capture, and state coverage were actually completed.
- For `offline`, `unauthorized`, or missing-device states, run `adb kill-server`, `adb start-server`, reconnect or unlock the device, accept the USB-debugging prompt, then rerun `adb devices -l`. Do not use `sudo adb`.

## Editing Style

- Follow existing Kotlin official formatting and small, local changes.
- Reuse existing Glance, Material 3, and resource patterns before adding dependencies or new abstractions.
- Keep user-facing strings in `app/src/main/res/values/strings.xml` when they are not strictly widget-rendered data.