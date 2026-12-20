# AOPK: Android Open Source Keyboard

A Gboard-style keyboard for Android 11 and up, with a frosted-glass look.

## Features

- QWERTY letters, symbols page (`?123` / `ABC`), comma, space, period, and context-aware enter key (Go, Search, Send, Done, Next).
- Shift: tap once for one capital, double-tap to lock.
- Auto-capitalise at the start of a field and after `. `, `! `, `? `.
- Hold backspace to repeat.
- Haptic tap feedback, keys squish on press.

## Not in this version

Word suggestions, swipe typing, emoji, and voice typing. These are the next things to add.

## Install

1. Get `AOPK.apk` from the **Actions** tab (artifact `AOPK-apk`), or from a Release for tags `v*`.
2. Install it, open AOPK, tap **Enable AOPK**, switch it on, then tap **Switch keyboard** and pick AOPK.

## Blur

Real background blur needs Android 12+. On Android 11 the keyboard uses a translucent glass gradient instead.

## Build locally

JDK 17 and the Android SDK are needed. Run `gradle assembleRelease`. The APK lands in `app/build/outputs/apk/release/`.
