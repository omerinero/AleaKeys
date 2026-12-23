# AleaKeys

[![CI](https://github.com/omerinero/AleaKeys/actions/workflows/ci.yml/badge.svg)](https://github.com/omerinero/AleaKeys/actions/workflows/ci.yml)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)

In-app keyboard for iOS and Android that moves its keys every time it opens, so a video of your hands can't
reveal your PIN or password. "Alea" is Latin for "dice" or "chance".

|         | PIN | Password |
|---------|-----|----------|
| iOS     | <img src="screenshots/ios-pin.gif" width="220" alt="iOS PIN keypad with new digit positions every time it opens"> | <img src="screenshots/ios-password.gif" width="220" alt="iOS letter keyboard with new key positions every time it opens"> |
| Android | <img src="screenshots/android-pin.gif" width="220" alt="Android PIN keypad with new digit positions every time it opens"> | <img src="screenshots/android-password.gif" width="220" alt="Android letter keyboard with new key positions every time it opens"> |

## Why AleaKeys?

AI can now guess what you type on your phone from a short video of your hands. On a normal keyboard
every key is always in the same place, so your finger movements give it away.

AleaKeys moves the keys every time the keyboard opens, so the same movement types something
different each time.

## Features

- Keys are shuffled with Fisher–Yates over the system CSPRNG. Delete and confirm stay in place.
- No per-key highlight, sound, or haptic that could reveal which key was pressed.
- Secure mode returns bytes in an `AleaSecureBuffer`, never a `String`, and wipes them.
- Field mode types into a `UITextField`, `UITextView`, `EditText`, or Compose text field.
- Profiles: `pin` (digits), `password` and `message` (letters, digits, and symbols).
- Shuffle policies: `never`, `onShow` (default), `onEachWord`, `onEachKeystroke`. Except with `never`, the
  keys also move after every accepted input.
- Optional key that lets users shuffle the keys themselves, next to the other keys or as an icon above them.
- PIN indicator: one dot per character, with an error state.
- 17 languages, and digits in the numerals of the user's language.
- Screen capture protection by default: blocked on Android, labels hidden while recording on iOS.
- UIKit and SwiftUI on iOS, Views and Compose on Android, with the same API names.
- Wrappers for [React Native](react-native/README.md) and [Flutter](flutter/README.md).
- No dependencies beyond the platform, and Jetpack Compose for the Compose module.

## Requirements

- iOS 17 or later. Xcode 27.2 or later.
- Android 8.0 (API 26) or later. Apps compile with SDK 34 or later, or 35 with Compose 1.9 or later.
  Kotlin 2.2 or later.

## Installation

**Swift Package Manager**

```swift
.package(url: "https://github.com/omerinero/AleaKeys.git", from: "1.5.0")
```

Add the `AleaKeys` product, and `AleaKeysSwiftUI` for SwiftUI.

**Gradle (Kotlin DSL)**

The libraries are on Maven Central. `settings.gradle.kts` usually lists it already:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
```

In the `build.gradle.kts` of your app module:

```kotlin
android {
    compileSdk = 35 // 34 is enough without Compose
    defaultConfig {
        minSdk = 26
    }
}

dependencies {
    // Views (EditText, ViewGroup):
    implementation("io.github.omerinero:aleakeys-core:1.5.0")
    // Jetpack Compose. It includes aleakeys-core, so this line alone is enough:
    implementation("io.github.omerinero:aleakeys-compose:1.5.0")
}
```

With a version catalog, in `gradle/libs.versions.toml`:

```toml
[versions]
aleakeys = "1.5.0"

[libraries]
aleakeys-core = { module = "io.github.omerinero:aleakeys-core", version.ref = "aleakeys" }
aleakeys-compose = { module = "io.github.omerinero:aleakeys-compose", version.ref = "aleakeys" }
```

and in `build.gradle.kts`:

```kotlin
dependencies {
    implementation(libs.aleakeys.compose) // or libs.aleakeys.core for Views only
}
```

## Usage

Secure entry of a PIN:

```swift
let keyboard = AleaKeyboard()
keyboard.startSecureEntry(in: container, length: 4...6) { pin in
    verify(pin)
    pin.wipe()
}
```

```kotlin
val keyboard = AleaKeyboard()
keyboard.startSecureEntry(container, length = 4..6) { pin ->
    verify(pin)
    pin.wipe()
}
```

A text field with the shuffled letter keyboard:

```swift
let keyboard = AleaKeyboard(config: AleaConfig(profile: .password))
keyboard.attach(to: textField)
```

```kotlin
val keyboard = AleaKeyboard(AleaConfig(AleaProfile.Password))
keyboard.attachTo(editText)
```

SwiftUI and Compose:

```swift
AleaTextField("Password", text: $password, keyboard: keyboard, isSecure: true)

content.aleaKeyboard(keyboard) { pin in verify(pin); pin.wipe() }
```

```kotlin
AleaSecureKeyboard(state = rememberAleaKeyboardState(AleaConfig(AleaProfile.Pin))) { pin ->
    verify(pin)
    pin.wipe()
}
```

A PIN indicator, and an icon above the keys that shuffles them:

```swift
let indicator = AleaPinIndicatorView(capacity: 6)
let keyboard = AleaKeyboard(config: AleaConfig(showReshuffleKey: true, reshuffleKeyPosition: .top))
keyboard.onEvent = { event in
    if case .inputChanged(let length) = event { indicator.length = length }
}
indicator.isError = true // after a wrong PIN; set it to false when the user types again
```

```kotlin
val indicator = AleaPinIndicatorView(context, capacity = 6)
val keyboard = AleaKeyboard(
    AleaConfig(showReshuffleKey = true, reshuffleKeyPosition = AleaReshuffleKeyPosition.Top),
)
keyboard.onEvent = { event ->
    if (event is AleaEvent.InputChanged) indicator.length = event.length
}
indicator.isError = true // after a wrong PIN; set it to false when the user types again
```

The example apps in `ios/Example` and `android/sample` show every mode.

## API at a glance (1.5.0)

The same names on both platforms. `kb` is an `AleaKeyboard`, `pin` an `AleaSecureBuffer`.

**Keyboard**

| iOS | Android | Result |
|-----|---------|--------|
| `AleaKeyboard(config: AleaConfig(profile: .pin))` | `AleaKeyboard(AleaConfig(AleaProfile.Pin))` | A keyboard. Nothing is shown yet. |
| `kb.attach(to: textField)` | `kb.attachTo(editText)` | The shuffled keyboard replaces the system keyboard of the field. Typing `1234` sets the field's text to `"1234"`. |
| `kb.attach(to: textView)` | `kb.attachTo(editText)` | The same for multiline text. |
| `kb.startSecureEntry(in: view, length: 4...6) { pin in … }` | `kb.startSecureEntry(container, 4..6) { pin -> … }` | The keyboard appears inside the view. After Confirm, the closure gets the input as bytes, never as a `String`. A shorter input is ignored. |
| `kb.reshuffle()` | `kb.reshuffle()` | The keys move. `onEvent` gets `reshuffled`. |
| `kb.detach()` | `kb.detach()` | The keyboard is removed. In secure mode its input is wiped. An attached field keeps its text: clear it yourself. |
| `kb.onEvent = { event in … }` | `kb.onEvent = { event -> … }` | Gets `inputChanged(length: 3)`, `reshuffled`, `confirmed`, or `sendRequested` (`InputChanged(3)`, `Reshuffled`… on Android). Never the characters. |

**Secure input**

| iOS | Android | Result |
|-----|---------|--------|
| `pin.count` | `pin.size` | `4` after typing `1234`. |
| `pin.withBytes { bytes in verify(bytes) }` | `pin.withBytes { bytes -> verify(bytes) }` | `bytes` holds `31 32 33 34` (ASCII of `1234`). Returns what the closure returns. On Android `bytes` is a copy, zeroed afterwards. |
| `pin.wipe()` | `pin.wipe()` | Every byte set to zero. `count` / `size` becomes `0`. |

**SwiftUI and Compose**

| SwiftUI | Compose | Result |
|---------|---------|--------|
| `AleaTextField("PIN", text: $pin, keyboard: kb, isSecure: true)` | `WithoutSystemKeyboard { BasicTextField(state) }` and `AleaFieldKeyboard(state)` | A text field with the shuffled keyboard. `$pin` / `state.text` updates as the user types. |
| `AleaTextEditor(text: $message, keyboard: kb)` | The same, with a multiline `BasicTextField` | Multiline text. |
| `content.aleaKeyboard(kb) { pin in … }` | `AleaSecureKeyboard(state = s) { pin -> … }` | The keyboard in secure mode. The closure gets an `AleaSecureBuffer`. |
| — | `rememberAleaKeyboardState(config)`, `s.reshuffle()` | Keeps the keyboard across recompositions. Moves its keys. |

**PIN indicator**

| iOS | Android | Result |
|-----|---------|--------|
| `AleaPinIndicatorView(capacity: 6)` | `AleaPinIndicatorView(context, capacity = 6)` | Six empty dots. Set `length` to fill them and `isError` to show an error. It never receives the characters. |
| `AleaPinIndicator(length: 3, capacity: 6, isError: false)` | `AleaPinIndicator(length = 3, capacity = 6, isError = false)` | The same for SwiftUI and Compose. |

**Profiles**: `AleaConfig(profile:)` sets these defaults. Every value can be overridden.

| Profile | Keys | Length in secure mode | Action key | Shift and page keys shuffled | Space and new line | Reshuffle key |
|---------|------|-----------------------|------------|------------------------------|--------------------|---------------|
| `pin` | Digits | 4–6 | Confirm | — | No | No |
| `password` | Letters, digits, symbols | 1–128 | Confirm | Yes | No | Yes |
| `message` | Letters, digits, symbols | 1–4096 | Send | No | Yes | Yes |

For every profile, the keys move each time the keyboard opens and after each accepted input (`onShow`), and
there is no vibration. Holding delete repeats it. `reshuffleKeyPosition` is `inline` (or `top`).

`numerals` is `automatic`: the keys show the digits of the user's region. In SwiftUI, the `\.locale` of the
environment does not change them. With `latin` they always show 0 to 9. The input is ASCII in both cases.

Screen capture is limited: Android blocks screenshots and recordings of the window while the keyboard is
visible. iOS hides the key labels while the screen is recorded or mirrored, but cannot block screenshots. The
documentation comments in the code describe every type and parameter.

In landscape, the letter keyboard takes most of the height of a phone: put your content in a scroll view.

## License

Copyright 2026 Oriol Merinero. Licensed under the [Apache License 2.0](LICENSE).
