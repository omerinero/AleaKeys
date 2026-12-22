# AleaKeys for React Native

In-app keyboard that moves its keys every time it opens, so a video of your hands can't reveal your PIN or
password. It shows the native keyboards of [AleaKeys](https://github.com/omerinero/AleaKeys) for iOS and Android.

## Requirements

- React Native 0.89 or later, with the New Architecture.
- iOS 17 or later. Xcode 27.2 or later.
- Android 8.0 (API 26) or later.

## Installation

```sh
npm install aleakeys-react-native
```

**iOS**: set the deployment target of the app to 17.0, also in the `Podfile` if you use CocoaPods:

```ruby
platform :ios, '17.0'
```

Then run `npx react-native spm update` (Swift Package Manager) or `pod install` (CocoaPods).

**Android**: in `android/build.gradle`, set `minSdkVersion = 26`.

## Usage

```tsx
import { AleaPinIndicator, AleaSecureKeyboard } from 'aleakeys-react-native';

function PinScreen() {
  const [length, setLength] = useState(0);
  const [isError, setIsError] = useState(false);

  async function submit(pin: Uint8Array) {
    const isCorrect = await verify(pin);
    pin.fill(0);
    setIsError(!isCorrect);
  }

  return (
    <View style={{ flex: 1, justifyContent: 'space-between' }}>
      <AleaPinIndicator length={length} capacity={6} isError={isError} />
      <AleaSecureKeyboard
        config={{ profile: 'pin' }}
        length={{ min: 4, max: 6 }}
        onSubmit={submit}
        onEvent={event => {
          if (event.type !== 'inputChanged') return;
          setLength(event.length);
          if (event.length > 0) setIsError(false);
        }}
      />
    </View>
  );
}
```

Place the keyboard at the bottom of the screen, edge to edge. It takes the height that it needs, including the
safe area. The app in `example/` shows every profile.

## API

**`AleaSecureKeyboard`**

| Prop | Result |
|------|--------|
| `config` | See below. Values that you leave out keep the defaults of the native libraries. |
| `length` | `{ min, max }`, up to 65536. A shorter input cannot be confirmed. Default: 4–6 for `pin`, 1–128 for `password`, 1–4096 for `message`. |
| `onSubmit(bytes)` | Gets the input as a `Uint8Array` of ASCII codes: `1234` is `31 32 33 34`. Never a string. |
| `onEvent(event)` | Gets `{ type: 'inputChanged', length }`, `{ type: 'reshuffled' }`, `{ type: 'confirmed' }`, or `{ type: 'sendRequested' }`. Never the characters. |
| `ref` | `ref.current.reshuffle()` moves the keys. |

A new value of `config` or `length` starts over with empty input. Removing the component wipes the input,
and so does hiding it with `<Activity>`.
A value that is not valid throws an error.

**`config`**

| Value | Options |
|-------|---------|
| `profile` | `pin` (default), `password`, `message` |
| `layout` | `numeric`, `alphanumeric` |
| `shuffle` | `never`, `onShow` (default), `onEachWord`, `onEachKeystroke` |
| `shuffleModifierKeys`, `showSpaceKey`, `shuffleSpace`, `showNewlineKey`, `showReshuffleKey` | `true`, `false` |
| `reshuffleKeyPosition` | `inline` (default), `top` |
| `actionKey` | `confirm`, `send` |
| `numerals` | `automatic` (default), `latin` |
| `haptics` | `none` (default), `uniform` |
| `blockScreenCapture` | `true` (default), `false` |
| `theme` | `lightColors` and `darkColors` (`background`, `key`, `label`), `labelSize`, `keyHeight`, `keySpacing`, `cornerRadius` |

The defaults of each profile are in the
[main documentation](https://github.com/omerinero/AleaKeys#api-at-a-glance-150).

**`AleaPinIndicator`**: `length`, `capacity`, `isError`, `color`, and `errorColor`. One dot for each character. It
only knows the length of the input.

## Memory

The native keyboard wipes its input as soon as the bytes are sent to JavaScript. JavaScript cannot guarantee the
same: `bytes.fill(0)` clears the array that you got, but React Native and the garbage collector may leave other
copies in memory. Use the bytes at once, clear them, and never turn them into a string.

## Tests with Jest

Add the package to the ones that Jest transforms:

```js
transformIgnorePatterns: ['node_modules/(?!(react-native|@react-native|aleakeys-react-native)/)'],
```

## Development

```sh
npm install
npm test
npm run typecheck
```

To run the example with local copies of the native libraries:

```sh
# iOS: path of the Swift package
export ALEAKEYS_SWIFT_PACKAGE=/path/to/AleaKeys
cd example/ios && pod install && cd .. && npm run ios

# Android: publish to a local folder, then build with it
cd android && ./gradlew publishAllPublicationsToStagingRepository
cd ../react-native/example/android
./gradlew installDebug -PaleakeysMavenRepo=/path/to/AleaKeys/android/build/staging-deploy
```

Without them, the example uses the published versions.

## License

Copyright 2026 Oriol Merinero. Licensed under the [Apache License 2.0](LICENSE).
