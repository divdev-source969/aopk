# AOPK

A frosted-glass keyboard for Android, forked from [OpenBoard](https://github.com/openboard-team/openboard) (GPL-3.0).
See `LICENSE` and `NOTICE`.

## Look

- Translucent graphite panel and translucent glass keys (dark theme).
- Real background blur on Android 12 and up. On Android 11 the frosted look comes from the translucent panel and glass keys only.

## Build

The GitHub Actions workflow builds `AOPK.apk` on every push. Download it from the run's **AOPK-apk** artifact.
Tagging `v1.0` also attaches the APK to a Release.

Locally: `./gradlew assembleDebug`.
