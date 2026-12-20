# AOPK: Android Open Source Keyboard

A Gboard-style keyboard for Android 11 and up, with a frosted-glass look.

## Features

- Letters in four layouts: English QWERTY, French AZERTY, German QWERTZ, Spanish (ñ). Tap the 🌐 key to switch. Your choice is remembered.
- Swipe typing: drag across the letters of a word. Uses a built-in word list (English and French for now).
- Symbols page (`?123` / `ABC`), comma, period, and an enter key that changes to Go, Search, Send, Done, or Next.
- Shift: tap once for one capital, double-tap to lock.
- Auto-capitalise at the start of a field and after `. `, `! `, `? `.
- Hold backspace to repeat. Haptic tap feedback, keys squish on press.

## Not in this version

- Full dictionary for swipe typing (the built-in list is small).
- Accent long-press (é, è, ü, and so on). German and Spanish have no swipe word list yet.
- Word suggestions, emoji, and voice typing.

## Install

1. Get `AOPK.apk` from the **Actions** tab (artifact `AOPK-apk`), or from a Release for tags `v*`.
2. Install it, open AOPK, tap **Enable AOPK**, switch it on, then tap **Switch keyboard** and pick AOPK.

## Blur

Real background blur needs Android 12+. On Android 11 the keyboard uses a translucent glass gradient instead.

## Build locally

JDK 17 and the Android SDK are needed. Run `gradle assembleRelease`. The APK lands in `app/build/outputs/apk/release/`.
