# AleaKeys

Native iOS and Android in-app keyboard with randomized key positions that protects PIN and password entry from video-based keystroke inference. "Alea" is Latin for "dice" or "chance".

**Install** with SPM: `https://github.com/omerinero/AleaKeys.git`, or Gradle: `io.github.omerinero:aleakeys-core` and `io.github.omerinero:aleakeys-compose`.

```swift
keyboard.startSecureEntry(in: container, length: 4...6) { pin in verify(pin); pin.wipe() } // let keyboard = AleaKeyboard()
```
```kotlin
keyboard.startSecureEntry(container, length = 4..6) { pin -> verify(pin); pin.wipe() } // val keyboard = AleaKeyboard()
```

Copyright 2026 Oriol Merinero. Licensed under the [Apache License 2.0](LICENSE).
