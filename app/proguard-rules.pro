# Release builds currently run with isMinifyEnabled = false, so these rules are inert.
# They are here for the day minification is turned on.
-keep class dev.hayyan.waktusolat.widget.** { *; }
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
