# Body OS (Android)

Native Kotlin app + Jetpack Compose + Jetpack Glance widget.

## Build
Requires JDK 17 and Gradle 8.11.1:
```bash
gradle :app:assembleDebug
```
The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Push to GitHub to run `.github/workflows/build.yml`; download the `body-os-debug-apk` artifact from the Actions run.

## Add widget
Long-press the Android Home Screen → Widgets → Body OS. Android launchers may let you resize the widget to small, medium, or large.

## Notes
- All state is local in Preferences DataStore.
- No sample habits or weight records are preloaded.
- Weight is informational and excluded from the perfect-day count.
- The habit model and repository are separate from Compose/Glance so Settings can be added later.
