# AleaKeys for Flutter

In-app keyboard for iOS and Android that moves its keys every time it opens, so a video of your hands can't
reveal your PIN or password. This package shows the native keyboards of
[AleaKeys](https://github.com/omerinero/AleaKeys) in Flutter. Read there how they protect the input.

## Requirements

- Flutter 3.44 or later.
- iOS 17 or later, Xcode 27.2 or later, and Swift Package Manager, which Flutter enables by default. There is no
  CocoaPods version.
- Android 8.0 (API 26) or later: set `minSdk = 26` in `android/app/build.gradle.kts`.

## Installation

```sh
flutter pub add aleakeys
```

In Xcode, set the minimum deployment of the `Runner` target to iOS 17.

## Usage

```dart
final keyboard = AleaKeyboardController();

AleaPinIndicator(length: enteredLength, capacity: 6, isError: isWrong)

AleaSecureKeyboard(
  controller: keyboard,
  config: const AleaConfig(profile: AleaProfile.pin),
  length: (min: 6, max: 6),
  onSubmit: (pin) {
    verify(pin); // Uint8List with ASCII bytes, never a String
    pin.fillRange(0, pin.length, 0);
  },
  onEvent: (event) {
    if (event is AleaInputChanged) setState(() => enteredLength = event.length);
  },
)

keyboard.reshuffle();
```

Place the keyboard at the bottom of the screen, without a `SafeArea` around it. It takes the whole width and the
height that the keys need, including the safe area.

The [example](example) shows a PIN, a password and a message.

## API at a glance

| Dart | Result |
|------|--------|
| `AleaSecureKeyboard(onSubmit: …)` | The keyboard. After Confirm or Send, `onSubmit` gets the input as bytes. A shorter input than `length` is ignored. |
| `AleaConfig(…)` | Profile, layout, shuffle policy, keys, theme… The names and defaults are those of the [native libraries](https://github.com/omerinero/AleaKeys#api-at-a-glance-150). |
| `onEvent` | Gets `AleaInputChanged(length)`, `AleaReshuffled`, `AleaConfirmed` or `AleaSendRequested`. Never the characters. |
| `AleaKeyboardController().reshuffle()` | The keys move. |
| `AleaPinIndicator(length: 3, capacity: 6)` | Six dots, three of them filled. `isError` shows them in red and shakes them. |

Values that are not valid throw an error.

The keyboard starts over with an empty input when its `config` or `length` change, and when another screen covers it.
Removing the widget also wipes the input, but sends no event: set the length that you show to 0. After a wrong PIN,
the event with length 0 arrives after `onSubmit`: clear `isError` when the length is greater than 0.

## Limits

- Android: in right-to-left languages, the fixed keys change sides only if the manifest of your app has
  `android:supportsRtl="true"` in `<application>`. The template of Flutter does not have it.
- **Dart memory cannot be reliably wiped.** The native buffer is erased as soon as its bytes were sent to Dart. Fill the
  list with zeros after using it, but copies made by the Flutter engine or the garbage collector may remain.
- There is only secure entry. The keyboard does not type into a `TextField`, whose content is a string.
- iOS shows the texts for screen readers in the languages listed in `CFBundleLocalizations` of your `Info.plist`.
- On iOS, use the package from pub.dev. As a Git or path dependency, Swift Package Manager confuses it with the native
  library, which has the same name.

## License

Copyright 2026 Oriol Merinero. Licensed under the [Apache License 2.0](LICENSE).
