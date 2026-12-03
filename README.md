# Baron Desktop

## Quick Start

* `./gradlew run` - run locally.
* `./gradlew runSandbox` - run locally against the real inFakt sandbox. Requires INFAKT_SANDBOX_KEY.
* `./gradlew test` - run the fast unit tests.
* `./gradlew testUiSandbox` - run the slow UI tests against the real inFakt sandbox. Requires INFAKT_SANDBOX_KEY.
* `./gradlew dist` - create the `build/distributions/baron-<version>.zip` archive for both Linux and Windows.

Recorded UI use case tests can be found in `build/recordings`.

## Releasing

To publish a new release, update the version in `gradle.properties`, and push the change to master.
