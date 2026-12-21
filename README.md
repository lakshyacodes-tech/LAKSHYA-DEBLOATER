# LAKSHYA DEBLOATER

A minimal dark Android app-management starter using Shizuku. Made by LAKSHYACODES.

## What it does
- Lists installed apps, including system apps.
- Searches by app label or package name.
- Detects active Device Admin packages and warns that they must be deactivated through Android Settings first.
- Uses Shizuku to run `pm uninstall --user 0 PACKAGE` after confirmation.
- No root is required.

## Important limitations
- This removes an app for Android user 0; it does not erase the APK from the system partition.
- Some OEM/system packages cannot be removed or may be restored by the OS.
- Removing essential packages can break phone functions. Only remove packages you understand.
- Device Admin is detected, not bypassed. Android requires the admin to be deactivated through its supported settings flow.
- This is a starter project and has not been compiled or device-tested in this environment.

## Build
Open the project in Android Studio (JDK 17, Android SDK 35), or push it to GitHub.
The included GitHub Actions workflow builds a debug APK on push or manual workflow dispatch.

APK artifact:
`app/build/outputs/apk/debug/app-debug.apk`

## Shizuku setup
1. Install Shizuku from its official distribution.
2. Start Shizuku using the supported wireless debugging or computer method for your Android version.
3. Open LAKSHYA DEBLOATER and tap CONNECT / REQUEST SHIZUKU.
4. Approve the permission prompt.

Made by LAKSHYACODES
Telegram: @lakshyaxgod1
WhatsApp: +225 08 10 75 50
