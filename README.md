# AleaKeys

In-app keyboard for iOS and Android with randomized key positions, for PINs, passwords, and other
sensitive fields. "Alea" is Latin for "dice" or "chance".

## Why AleaKeys?

Recent AI models can work out what someone typed on a phone from a short video of their hand,
without ever seeing the screen. On a normal keyboard every key is always in the same place, so each
finger movement maps to one key, and the same PIN always produces the same pattern.

AleaKeys moves the keys every time the keyboard opens. The same movement now lands on a different
key, so the hand movements in a recording no longer match what was typed, and typing the same PIN
twice does not repeat a pattern. Delete and confirm stay in place, so the keyboard stays easy to use.

It does not hide how many keys were pressed, or the time between presses.

|         | PIN | Password |
|---------|-----|----------|
| iOS     | <img src="screenshots/ios-pin.gif" width="220" alt="iOS PIN keypad with new digit positions every time it opens"> | <img src="screenshots/ios-password.gif" width="220" alt="iOS letter keyboard with new key positions every time it opens"> |
| Android | <img src="screenshots/android-pin.gif" width="220" alt="Android PIN keypad with new digit positions every time it opens"> | <img src="screenshots/android-password.gif" width="220" alt="Android letter keyboard with new key positions every time it opens"> |

## Features

- Keys are shuffled with Fisher–Yates over the system CSPRNG. Delete and confirm stay in place.
- No per-key highlight, sound, or haptic that could reveal which key was pressed.
- Secure mode returns bytes in an `AleaSecureBuffer`, never a `String`, and wipes them.
- Field mode types into a `UITextField`, `UITextView`, `EditText`, or Compose text field.
- Profiles: `pin` (digits), `password` and `message` (letters, digits, and symbols).
- Shuffle policies: `never`, `onShow` (default), `onEachWord`, `onEachKeystroke`.
- Screen capture protection by default: blocked on Android, labels hidden while recording on iOS.
- UIKit and SwiftUI on iOS, Views and Compose on Android, with the same API names.
- No dependencies beyond the platform, and Jetpack Compose for the Compose module.

## Requirements

- iOS 17 or later. Xcode 27.2 or later.
- Android 8.0 (API 26) or later. Apps compile with SDK 34 or later, or 35 with Compose 1.9 or later.

## Installation

**Swift Package Manager**

```swift
.package(url: "https://github.com/omerinero/AleaKeys.git", from: "1.0.0")
```

Add the `AleaKeys` product, and `AleaKeysSwiftUI` for SwiftUI.

**Gradle**

```kotlin
implementation("io.github.omerinero:aleakeys-core:1.0.0")
implementation("io.github.omerinero:aleakeys-compose:1.0.0") // Compose only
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

The example apps in `ios/Example` and `android/sample` show every mode.

## License

Copyright 2026 Oriol Merinero. Licensed under the [Apache License 2.0](LICENSE).
