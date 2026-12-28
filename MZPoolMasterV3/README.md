# MZ Pool Master V3

Native Kotlin Android screenshot-based pool practice and aiming assistant.

## Implemented
- Landscape Android app with dark charcoal/cyan MZ identity drawn natively in-app.
- Screenshot import via Android document picker (no storage permission or network permission).
- Lightweight on-device table-felt and ball candidate heuristic; six inferred pocket locations.
- Editable ball positions by dragging, ball selection, cue-ball candidate, and manual ball addition.
- Direct / three-line / bank / kick modes with geometric contact-point and cut-angle calculations.
- One-cushion and two-cushion idealized reflected route markers.
- Independent cue, object, and target guideline visibility; color, length, and thickness controls.
- Local preferences for line visibility, length, and width; reset and help.
- Custom Canvas rendering; no background service and no network permission.

## Important accuracy note
Detection is intentionally a lightweight heuristic, not a trained vision model or OpenCV pipeline. It may miss balls or classify table graphics as balls. All detections are editable and must be corrected manually. Bank/kick routes are idealized geometric guides and do not model spin, throw, friction, rail response, or game-specific physics. The imported screenshot is scaled to the detected table rectangle for the practice canvas.

## Build
Requirements: Android Studio Ladybug or newer, JDK 17, Android SDK Platform 35, Gradle 8.9.

Open this folder in Android Studio and choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**, or run:

```bash
gradle --no-daemon assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

A GitHub Actions workflow is included at `.github/workflows/android.yml`; push the project to a GitHub repository and run the **Android Debug APK** workflow. The APK is uploaded as an Actions artifact.

## Install
Copy `app-debug.apk` to the phone, open it, and allow installation from that file manager if Android asks. This is a debug-signed build.
