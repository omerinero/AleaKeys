import { processColor } from 'react-native';
import type { AleaConfig, AleaLength } from './types';

type Check = (value: unknown, name: string) => unknown;

/** Never falls back to a default: a typo could silently select a less secure option. */
function fail(name: string, expected: string): never {
  throw new Error(`AleaKeys: ${name} must be ${expected}`);
}

const oneOf =
  (...values: string[]): Check =>
  (value, name) =>
    values.includes(value as string) ? value : fail(name, `one of ${values.join(', ')}`);

const bool: Check = (value, name) => (typeof value === 'boolean' ? value : fail(name, 'a boolean'));

/** Larger than any screen. */
const maximumSize = 1_000;

const size: Check = (value, name) =>
  typeof value === 'number' && value > 0 && value <= maximumSize ? value : fail(name, `a positive number up to ${maximumSize}`);

const sizeOrZero: Check = (value, name) => (value === 0 ? value : size(value, name));

const count: Check = (value, name) =>
  Number.isInteger(value) && (value as number) >= 0 && (value as number) <= 0x7fffffff
    ? value
    : fail(name, 'a whole number');

/** Colors travel as ARGB integers. */
const color: Check = (value, name) => {
  const argb = typeof value === 'string' || typeof value === 'number' ? processColor(value) : null;
  return typeof argb === 'number' ? argb >>> 0 : fail(name, 'a color such as "#1c1c1c"');
};

/** Keeps only the values that were given, so that the native defaults apply to the others. */
const object =
  (checks: Record<string, Check>): Check =>
  (value, name) => {
    if (typeof value !== 'object' || value === null || Array.isArray(value)) fail(name, 'an object');
    const result: Record<string, unknown> = {};
    for (const [key, item] of Object.entries(value)) {
      const check = Object.hasOwn(checks, key) ? checks[key] : undefined;
      if (!check) throw new Error(`AleaKeys: ${name}.${key} does not exist`);
      if (item !== undefined) result[key] = check(item, `${name}.${key}`);
    }
    return result;
  };

const colors = object({ background: color, key: color, label: color });

const checkConfig = object({
  profile: oneOf('pin', 'password', 'message'),
  layout: oneOf('numeric', 'alphanumeric'),
  shuffle: oneOf('never', 'onShow', 'onEachWord', 'onEachKeystroke'),
  shuffleModifierKeys: bool,
  showSpaceKey: bool,
  shuffleSpace: bool,
  showNewlineKey: bool,
  showReshuffleKey: bool,
  actionKey: oneOf('confirm', 'send'),
  haptics: oneOf('none', 'uniform'),
  blockScreenCapture: bool,
  theme: object({
    lightColors: colors,
    darkColors: colors,
    labelSize: size,
    keyHeight: size,
    keySpacing: sizeOrZero,
    cornerRadius: sizeOrZero,
  }),
  reshuffleKeyPosition: oneOf('inline', 'top'),
  numerals: oneOf('automatic', 'latin'),
});

/** The native buffer reserves the memory for the longest input at once. */
const maximumLength = 65_536;

const checkLength = object({ min: count, max: count });

/** The value of the native `options` prop. Throws if a value is not valid. */
export function nativeOptions(config?: AleaConfig, length?: AleaLength): Record<string, unknown> {
  const options: Record<string, unknown> = {};
  if (config !== undefined) options.config = checkConfig(config, 'config');
  if (length !== undefined) {
    const { min, max } = checkLength(length, 'length') as Partial<AleaLength>;
    if (min === undefined || max === undefined || min < 1 || min > max || max > maximumLength) {
      fail('length', `{ min, max } with 1 <= min <= max <= ${maximumLength}`);
    }
    options.length = { min, max };
  }
  return options;
}
