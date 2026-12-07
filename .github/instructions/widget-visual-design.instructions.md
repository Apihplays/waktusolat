---
description: "Use when improving the Waktu Solat home-screen widget, its Glance layout, visual theme, preview drawable, watermark, timeline, responsive sizing, or eye-candy polish."
name: "Waktu Solat Widget Visual Design"
applyTo:
  - "app/src/main/java/dev/hayyan/waktusolat/widget/**/*.kt"
  - "app/src/main/res/drawable/widget_*.xml"
  - "app/src/main/res/xml/prayer_widget_info.xml"
---
# Widget Visual Design

- Treat [PrayerWidget.kt](../../app/src/main/java/dev/hayyan/waktusolat/widget/PrayerWidget.kt) as the visual owner and [WidgetState.kt](../../app/src/main/java/dev/hayyan/waktusolat/widget/WidgetState.kt) as the state/logic owner. Keep those responsibilities separate.
- Preserve the current visual language: prayer-window color changes, a restrained mosque watermark, a readable timeline rail, a clear next-prayer highlight, Malay labels, and Material You dynamic colors.
- Make polish functional: improve hierarchy, contrast, rhythm, and glanceability before adding decoration. Avoid visual noise, tiny text, excessive transparency, or effects that compete with the highlighted prayer.
- Design for `SizeMode.Exact`. Keep dimensions stable across the minimum 4x2 widget, short landscape cells, and taller resizes. Never assume a single launcher cell size.
- Check both dynamic light and dark color schemes. Any custom accent must preserve readable text and sufficient contrast against the generated background and highlighted container.
- Keep the runtime widget and `app/src/main/res/drawable/widget_preview.xml` aligned so the widget picker preview communicates the real layout and emphasis.
- Do not add network work, blocking I/O, or time-zone assumptions to composables. Use the snapshot supplied by `WidgetSnapshots`; preserve refresh ticks for time-dependent repainting.
- When visual behavior depends on state, add or update a focused test in `app/src/test/java/dev/hayyan/waktusolat/WidgetRowsTest.kt` or the nearest existing test rather than testing UI details through string hacks.
- Validate with `./gradlew :app:testDebugUnitTest :app:assembleDebug`, then inspect the installed APK on a launcher at minimum and resized dimensions when the change affects layout.