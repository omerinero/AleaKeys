import 'package:flutter/widgets.dart';

/// Keyboard configuration. A value that is `null` takes the default of the native library, which
/// depends on [profile] and is the most secure one, except for [shuffle].
@immutable
class AleaConfig {
  /// Every argument is optional.
  const AleaConfig({
    this.profile,
    this.layout,
    this.shuffle,
    this.shuffleModifierKeys,
    this.showSpaceKey,
    this.shuffleSpace,
    this.showNewlineKey,
    this.showReshuffleKey,
    this.actionKey,
    this.haptics,
    this.blockScreenCapture,
    this.reshuffleKeyPosition,
    this.numerals,
    this.theme,
  });

  /// The kind of input. It sets the defaults of the other properties. Default: [AleaProfile.pin].
  final AleaProfile? profile;

  /// The keys shown. Default: [AleaLayout.numeric] for [AleaProfile.pin], [AleaLayout.alphanumeric]
  /// otherwise.
  final AleaLayout? layout;

  /// When the keys move to new positions. Default: [AleaShuffle.onShow].
  final AleaShuffle? shuffle;

  /// Places shift and the page keys randomly among the characters. When `false`, a video reveals when
  /// uppercase letters or symbols are used. Default: `true` for [AleaProfile.password].
  final bool? shuffleModifierKeys;

  /// Alphanumeric layout only. Default: `true` for [AleaProfile.message].
  final bool? showSpaceKey;

  /// Makes space a normal-sized key placed randomly among the characters. When `false`, the fixed space
  /// bar reveals the length of every word. Default: `false`.
  final bool? shuffleSpace;

  /// Alphanumeric layout only. Default: `true` for [AleaProfile.message].
  final bool? showNewlineKey;

  /// Adds a key, in a fixed position, that lets the user reshuffle manually. It is never shown with
  /// [AleaShuffle.never]. Default: `false` for [AleaProfile.pin], `true` otherwise.
  final bool? showReshuffleKey;

  /// The key that finishes the input. Default: [AleaActionKey.send] for [AleaProfile.message],
  /// [AleaActionKey.confirm] otherwise.
  final AleaActionKey? actionKey;

  /// Vibration on key presses. Default: [AleaHaptics.none].
  final AleaHaptics? haptics;

  /// Android: blocks screenshots and recordings of the window while the keyboard is visible. iOS: hides
  /// the key labels while the screen is recorded or mirrored; screenshots cannot be blocked.
  /// Default: `true`.
  final bool? blockScreenCapture;

  /// Where the reshuffle key is. [showReshuffleKey] decides whether there is one.
  /// Default: [AleaReshuffleKeyPosition.inline].
  final AleaReshuffleKeyPosition? reshuffleKeyPosition;

  /// The digits drawn on the keys. The input always contains 0 to 9. Default: [AleaNumerals.automatic].
  final AleaNumerals? numerals;

  /// Colors and sizes.
  final AleaTheme? theme;

  Object get _values => (
    profile,
    layout,
    shuffle,
    shuffleModifierKeys,
    showSpaceKey,
    shuffleSpace,
    showNewlineKey,
    showReshuffleKey,
    actionKey,
    haptics,
    blockScreenCapture,
    reshuffleKeyPosition,
    numerals,
    theme,
  );

  @override
  bool operator ==(Object other) => other is AleaConfig && other._values == _values;

  @override
  int get hashCode => _values.hashCode;
}

/// Preset for a kind of input. It only provides defaults: [AleaConfig] can override every value.
enum AleaProfile {
  /// Numeric keypad for PINs. The default length is 4 to 6.
  pin,

  /// Letters, digits and symbols, without space. The default length is 1 to 128.
  password,

  /// Letters, digits, symbols, space and new line. The default length is 1 to 4096. For long messages,
  /// prefer [AleaShuffle.onEachWord] over the default [AleaShuffle.onShow].
  message,
}

/// The set of keys.
enum AleaLayout {
  /// Digits 0 to 9.
  numeric,

  /// Latin letters, digits and symbols, in pages.
  alphanumeric,
}

/// When the keys move to new positions.
///
/// Except with [never], the keys also move when a page is opened and when an input is accepted.
enum AleaShuffle {
  /// Fixed layout. **It does not protect against video-based keystroke inference**, because finger
  /// positions map directly to keys.
  never,

  /// New positions every time the keyboard is shown. Within an input, a repeated character is a repeated
  /// finger position. Long text can be recovered by letter frequency: use [onEachWord] for it.
  onShow,

  /// Like [onShow], and also after every space or new line.
  onEachWord,

  /// New positions when the keyboard is shown and after every key press. The most protective option.
  onEachKeystroke,
}

/// The key that finishes the input. It stays in a fixed position.
enum AleaActionKey {
  /// Sends [AleaConfirmed].
  confirm,

  /// Sends [AleaSendRequested].
  send,
}

/// Vibration on key presses. It is never different between keys, so it reveals nothing.
enum AleaHaptics {
  /// No vibration. The default.
  none,

  /// The same vibration for every key.
  uniform,
}

/// Where the reshuffle key is.
enum AleaReshuffleKeyPosition {
  /// Among the keys that do not move.
  inline,

  /// An icon in a bar above the keys.
  top,
}

/// The digits drawn on the keys and read by screen readers. They never change the input.
enum AleaNumerals {
  /// The default digits of the language and region of the app.
  automatic,

  /// Always 0 to 9.
  latin,
}

/// Visual style. Sizes are in logical pixels, up to 1000.
@immutable
class AleaTheme {
  /// Every argument is optional.
  const AleaTheme({
    this.lightColors,
    this.darkColors,
    this.labelSize,
    this.keyHeight,
    this.keySpacing,
    this.cornerRadius,
  });

  /// Colors in light mode.
  final AleaColors? lightColors;

  /// Colors in dark mode.
  final AleaColors? darkColors;

  /// Size of the key labels. Default: 26.
  final double? labelSize;

  /// Height of each key. Default: 52.
  final double? keyHeight;

  /// Space between keys. Default: 6.
  final double? keySpacing;

  /// Corner radius of the keys. Default: 8.
  final double? cornerRadius;

  Object get _values => (lightColors, darkColors, labelSize, keyHeight, keySpacing, cornerRadius);

  @override
  bool operator ==(Object other) => other is AleaTheme && other._values == _values;

  @override
  int get hashCode => _values.hashCode;
}

/// Colors of the keyboard. A color that is `null` keeps the default one.
@immutable
class AleaColors {
  /// Every argument is optional.
  const AleaColors({this.background, this.key, this.label});

  /// Behind the keys.
  final Color? background;

  /// The keys.
  final Color? key;

  /// The key labels and icons.
  final Color? label;

  Object get _values => (background, key, label);

  @override
  bool operator ==(Object other) => other is AleaColors && other._values == _values;

  @override
  int get hashCode => _values.hashCode;
}
