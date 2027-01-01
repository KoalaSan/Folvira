# Folvira development

- Android Kotlin / Jetpack Compose, with :app, :core, :ui and :baselineprofile modules.
- Keep the installed production identity `es.koalasan.folvira` and the separate debug identity `es.koalasan.folvira.debug`.
- Retain the Findex upstream attribution and Apache-2.0 LICENSE. Do not copy upstream signing credentials, analytics endpoints or developer tool configurations.
- Follow the shared semantic Material 3 palette; preserve accessibility and localization.
- Do not silently upload diagnostics or inspect private file contents. Reporting is voluntary and previewed.
- Keep destructive file operations explicit, retain protected vault/trash isolation, and add tests for changed behavior.
- Run `./gradlew :core:testDebugUnitTest :ui:testDebugUnitTest :app:assembleDebug` before proposing a release.
- Release signing requires the app-specific persistent key and certificate pin; no unsigned or debug release publishing. Do not commit credentials.
