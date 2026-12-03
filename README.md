# Baron

The desktop app is in `desktop`, the Android app in `android`, and the code they share in `core`.

## Quick Start

* `./gradlew run` - run the desktop app locally.
* `./gradlew runSandbox` - run the desktop app locally against the real inFakt sandbox. Requires INFAKT_SANDBOX_KEY.
* `./gradlew test` - run the fast unit tests.
* `./gradlew testUiSandbox` - run the slow UI tests of both apps against the real inFakt sandbox, recorded to
  `desktop/build/recordings` and `android/build/recordings`. Requires INFAKT_SANDBOX_KEY and ffmpeg.
* `./gradlew dist` - create the `desktop/build/distributions/baron-<version>.zip` archive for both Linux and Windows.
* `./gradlew :android:assembleRelease` - create `android/build/outputs/apk/release/android-release.apk`.

The Android app needs the Android SDK: set ANDROID_HOME, or `sdk.dir` in `local.properties`. Its UI tests run on
the JVM, with no device or emulator.

## Releasing

To publish a new release, update the version in `gradle.properties`, and push the change to master.

The APK is signed with the keystore in the BARON_KEYSTORE_BASE64, BARON_KEYSTORE_PASSWORD, BARON_KEY_ALIAS and
BARON_KEY_PASSWORD secrets. Without them it gets a throwaway debug signature, and cannot update an installed app.
