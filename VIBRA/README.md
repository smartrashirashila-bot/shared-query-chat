# VIBRA Android prototype

Android source project for the VIBRA paired-phone vibration prototype. Uses Firebase project `vibe-4d01d`, anonymous authentication and Realtime Database.

## Build
The GitHub Actions workflow builds a debug APK on pushes to `VIBRA/` and via Actions → Build VIBRA Android APK → Run workflow. Download the `VIBRA-debug-apk` artifact from the completed run.

## Firebase setup
Enable Anonymous Authentication. Publish the rules in `database.rules.json` to Realtime Database. Do not use public test-mode rules.

## Install
Install the APK on both Android phones. Open VIBRA on each. Phone 1 creates an 8-digit code; Phone 2 joins with that code. Grant the display-over-other-apps permission when prompted. Keep the foreground listener active.

Prototype only: compile and device-test before relying on it. Pairing codes are short-lived only by user practice, not enforced by backend expiry. Add expiry, rate limits, server-issued invite tokens and stricter validation before production use.
