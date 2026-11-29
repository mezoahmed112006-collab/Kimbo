# Kimbo (Stage 1)

A small pixel companion that walks along the bottom of your screen, over other apps.
The character is drawn entirely in code. No third-party runtime libraries.

## Run in Android Studio
1. Unzip, then **File > Open** and choose the `Kimbo` folder.
2. Let Gradle sync (needs internet the first time; accept any SDK 36 download).
3. On the phone: enable Developer options and USB debugging, connect it, press **Run**.

## Build an APK
- Android Studio: **Build > Build Bundle(s) / APK(s) > Build APK(s)**
- Terminal (Gradle 8.14.3 installed): `gradle assembleDebug`
- Output: `app/build/outputs/apk/debug/app-debug.apk`
- Without a computer toolchain: push this folder to a GitHub repository; the
  "Build APK" action produces a downloadable `kimbo-debug-apk` artifact.

## Grant the overlay permission
Open Kimbo, tap **Allow drawing over apps**, switch on "Allow display over other apps", go back.
On Android 13+ also allow notifications, so you get the Hide / Stop buttons.
If the switch is greyed out for a sideloaded APK: system Settings > Apps > Kimbo >
three-dot menu > Allow restricted settings, then try again.

## Tests
`gradle testDebugUnitTest`

## Stage 1 checklist (on a real phone)
- [ ] Permission screen opens, and Start enables after granting
- [ ] Kimbo appears at the bottom, above the navigation bar
- [ ] He walks, turns at both edges, legs alternate, and pauses sometimes
- [ ] He stays visible over the home screen and other apps
- [ ] Taps elsewhere on the screen work normally
- [ ] Hide, Show and Stop work from both the app and the notification
- [ ] Rotating the phone keeps him on screen
- [ ] Screen off then on: he carries on

Known limits in this stage: tapping him does nothing yet (Stage 2). The small area
he covers does not pass touches to the app underneath. Some system screens
(permission dialogs, some banking apps) hide all overlays by design.
