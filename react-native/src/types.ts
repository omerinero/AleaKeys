import type { ColorValue } from 'react-native';

/** Preset for a kind of input. It provides the defaults of the other values. */
export type AleaProfile = 'pin' | 'password' | 'message';

/** The set of keys. */
export type AleaLayout = 'numeric' | 'alphanumeric';

/**
 * When the keys move to new positions. `never` does not protect against video-based keystroke
 * inference. `onEachKeystroke` is the most protective option.
 */
export type AleaShuffle = 'never' | 'onShow' | 'onEachWord' | 'onEachKeystroke';

/** The key that finishes the input. It stays in a fixed position. */
export type AleaActionKey = 'confirm' | 'send';

/** Vibration on key presses. It is never different between keys. */
export type AleaHaptics = 'none' | 'uniform';

/** Where the reshuffle key is: among the fixed keys, or in a bar above the keys. */
export type AleaReshuffleKeyPosition = 'inline' | 'top';

/** Digits of the key labels: those of the device language, or always 0-9. */
export type AleaNumerals = 'automatic' | 'latin';

/** Colors of the keyboard. `PlatformColor` is not supported. */
export interface AleaColors {
  /** Behind the keys. */
  background?: ColorValue;
  /** The keys. */
  key?: ColorValue;
  /** The key labels and icons. */
  label?: ColorValue;
}

/** Visual style. Sizes are in points (iOS) or dp (Android), up to 1000. */
export interface AleaTheme {
  lightColors?: AleaColors;
  darkColors?: AleaColors;
  labelSize?: number;
  keyHeight?: number;
  keySpacing?: number;
  cornerRadius?: number;
}

/** Keyboard configuration. Values that are not given take the default of `profile`. */
export interface AleaConfig {
  /** Default: `pin`. */
  profile?: AleaProfile;
  /** Default: `numeric` for `pin`, `alphanumeric` otherwise. */
  layout?: AleaLayout;
  /** Default: `onShow`. */
  shuffle?: AleaShuffle;
  /** Places shift and the page keys randomly among the characters. */
  shuffleModifierKeys?: boolean;
  /** Alphanumeric layout only. */
  showSpaceKey?: boolean;
  /** Makes space a normal-sized key placed randomly among the characters. */
  shuffleSpace?: boolean;
  /** Alphanumeric layout only. */
  showNewlineKey?: boolean;
  /** Adds a key that lets the user reshuffle. It is never shown with the shuffle `never`. */
  showReshuffleKey?: boolean;
  /** Default: `send` for `message`, `confirm` otherwise. */
  actionKey?: AleaActionKey;
  /** Default: `none`. */
  haptics?: AleaHaptics;
  /**
   * Android: blocks screenshots and recordings of the window while the keyboard is visible.
   * iOS: hides the key labels while the screen is recorded or mirrored. Default: `true`.
   */
  blockScreenCapture?: boolean;
  theme?: AleaTheme;
  /** Default: `inline`. */
  reshuffleKeyPosition?: AleaReshuffleKeyPosition;
  /** Default: `automatic`. */
  numerals?: AleaNumerals;
}

/** Accepted input length, with `1 <= min <= max <= 65536`. Confirming a shorter input does nothing. */
export interface AleaLength {
  min: number;
  max: number;
}

/** Keyboard events. They never reveal which key was pressed. */
export type AleaEvent =
  /** The input now contains `length` characters. It is 0 after the input is submitted or wiped. */
  | { type: 'inputChanged'; length: number }
  /** The keys moved to new positions. */
  | { type: 'reshuffled' }
  /** The confirm key was pressed and the input was accepted. */
  | { type: 'confirmed' }
  /** The send key was pressed and the input was accepted. */
  | { type: 'sendRequested' };
