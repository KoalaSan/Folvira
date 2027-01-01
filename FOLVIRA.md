# Folvira independent edition

Folvira is a fork of [Findex](https://github.com/aiyu-ayaan/Findex), revision `23262a58d3961309d5eed8fad11f16dc38ace00d`, retaining Apache-2.0 licensing, original authorship, source structure, and full file-manager functionality.

## Changes in this edition

- Application identity: `es.koalasan.folvira` (debug: `es.koalasan.folvira.debug`). The original Findex installation, credentials and database are untouched. Independent vault and trash directory names; old protected Findex data is excluded from scans.
- Material 3 Expressive shared green/purple design, dark and AMOLED variants, opt-in Material You wallpaper colors, custom folder mark.
- No upstream analytics/crash-reporting/feedback-service SDK dependencies; voluntary reporting in Settings previews a local diagnostic report, optionally includes bounded technical crash summaries (no exception messages, logs, file contents or automatic transmission), and opens a GitHub issue draft only when the user chooses. Network storage and local sharing remain supported.
- Settings → Updates uses GitHub releases at `KoalaSan/Folvira`, retains update notifications and daily checks, and asks for user confirmation before installation. Only releases with matching Folvira APK name, version and GitHub SHA-256 digest are offered. The downloaded APK is checked for its SHA-256 digest, expected package, higher version code and installed signing certificate before handing it to Android.
- Initial independent build: 0.1.0, versionCode 1 (not published or certified stable until verified). Subsequent versions must monotonically increase build code.

## Release

Use a distinct durable signing identity for this app. Configure GitHub Actions secrets KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD. Never commit signing credentials. Dispatch Folvira signed release only after checking test results. Assets must be named `Folvira-<version>.apk` and be signed with the same signer as the installed copy. GitHub provides the APK's digest in releases metadata; CI also publishes update.json containing packageName, versionName, versionCode, apkName and sha256. Use public downloads if the app should check without credentials; no embedded token is used.

Build/debug: `./gradlew :app:assembleDebug` (Android SDK 37, original pinned Gradle wrapper, JDK 21). The debug app has a different package and cannot update itself with the release APK. Do not remove the original app for migration; no migration is claimed.
