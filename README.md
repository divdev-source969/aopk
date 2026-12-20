# AOPK

Android open source keyboard, a fork of [FlorisBoard](https://github.com/florisboard/florisboard) (Apache-2.0).
Original copyright: The FlorisBoard Contributors. See `LICENSE` and `NOTICE`.

## Build

The GitHub Actions workflow builds `AOPK.apk` on every push. Download it from the run's **AOPK-apk** artifact.
Pushing a tag like `v1.0` also attaches the APK to a Release.

Locally: `./gradlew assembleDebug`.

## Install

Open the app, enable the AOPK keyboard in system settings, then select it as the current keyboard.
