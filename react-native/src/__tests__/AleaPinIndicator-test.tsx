import { AccessibilityInfo, Animated, StyleSheet, View } from 'react-native';
import { act, create } from 'react-test-renderer';
import type { ReactTestRenderer } from 'react-test-renderer';
import { AleaPinIndicator } from '../AleaPinIndicator';
import type { AleaPinIndicatorProps } from '../AleaPinIndicator';
import { indicatorLabel, strings } from '../strings';

declare const __dirname: string;
const { readFileSync } = jest.requireActual('fs');

let renderer: ReactTestRenderer | undefined;

async function render(props: AleaPinIndicatorProps) {
  await act(async () => {
    if (renderer) renderer.update(<AleaPinIndicator {...props} />);
    else renderer = create(<AleaPinIndicator {...props} />);
  });
}

const container = () => renderer!.root.findByType(Animated.View);
const dots = () => container().findAllByType(View).filter(view => !view.props.accessible)
  .map(view => StyleSheet.flatten(view.props.style));

afterEach(async () => {
  await act(async () => renderer?.unmount());
  renderer = undefined;
  jest.restoreAllMocks();
});

const label = () => container().props.accessibilityLabel;

it('fills one dot for each character', async () => {
  await render({ length: 2, capacity: 4 });
  expect(dots().map(dot => dot.backgroundColor)).toEqual(['black', 'black', undefined, undefined]);
  expect(dots().every(dot => dot.borderColor === 'black' && dot.width === 14)).toBe(true);
  await render({ length: 9, capacity: 4 });
  expect(dots().filter(dot => dot.backgroundColor)).toHaveLength(4);
  await render({ length: -1, capacity: 4 });
  expect(dots().filter(dot => dot.backgroundColor)).toHaveLength(0);
});

it('uses the given colors', async () => {
  await render({ length: 1, capacity: 1, color: 'blue', errorColor: 'orange' });
  expect(dots()[0]!.backgroundColor).toBe('blue');
  await render({ length: 1, capacity: 1, color: 'blue', errorColor: 'orange', isError: true });
  expect(dots()[0]!.backgroundColor).toBe('orange');
});

it('is one element for screen readers, which does not announce by itself', async () => {
  await render({ length: 2, capacity: 4 });
  expect(container().props.accessible).toBe(true);
  expect(label()).toBe('2 of 4 characters entered');
  expect(container().props.accessibilityLiveRegion).toBeUndefined();
  await render({ length: 7, capacity: 4, isError: true });
  expect(label()).toBe('Incorrect. 4 of 4 characters entered');
});

it('shakes when isError turns true, unless the system reduces motion', async () => {
  const timing = jest.spyOn(Animated, 'timing');
  const reduced = jest.spyOn(AccessibilityInfo, 'isReduceMotionEnabled').mockResolvedValue(false);
  await render({ length: 0, capacity: 4, isError: false });
  expect(timing).not.toHaveBeenCalled();
  await render({ length: 0, capacity: 4, isError: true });
  await render({ length: 1, capacity: 4, isError: true });
  expect(timing).toHaveBeenCalledTimes(1);
  await render({ length: 0, capacity: 4, isError: false });
  reduced.mockResolvedValue(true);
  await render({ length: 0, capacity: 4, isError: true });
  expect(timing).toHaveBeenCalledTimes(1);
});

it.each([0, -1, 1.5, NaN])('rejects the capacity %p', async capacity => {
  jest.spyOn(console, 'error').mockImplementation(() => {});
  await expect(render({ length: 0, capacity })).rejects.toThrow('capacity must be a positive whole number');
});

it('has the texts of the native indicator', () => {
  const path = `${__dirname}/../../../ios/Sources/AleaKeys/Resources/Localizable.xcstrings`;
  const catalog = JSON.parse(readFileSync(path, 'utf8')).strings;
  const progress = catalog['%lld of %lld characters entered'].localizations;
  const incorrect = catalog['Incorrect. %@'].localizations;
  const languages = Object.keys(progress).filter(language => language !== 'en');
  expect(languages.map(language => language.split('-')[0]).sort())
    .toEqual(Object.keys(strings).filter(language => language !== 'en').sort());
  for (const language of languages) {
    // Where the capacity comes first, the catalog numbers its arguments.
    const expected = progress[language].stringUnit.value
      .replace('%1$lld', '3').replace('%2$lld', '5').replace('%lld', '3').replace('%lld', '5');
    expect(indicatorLabel(language, 3, 5, false)).toBe(expected);
    expect(indicatorLabel(language, 3, 5, true))
      .toBe(incorrect[language].stringUnit.value.replace('%@', expected));
  }
});

it.each([
  ['es-MX', '1 de 4 caracteres introducidos'],
  ['zh-CN', '已输入 1 个字符，共 4 个'],
  ['zh-Hans-HK', '已输入 1 个字符，共 4 个'],
  ['zh-TW', '1 of 4 characters entered'],
  ['zh-Hant-CN', '1 of 4 characters entered'],
  ['sv-SE', '1 of 4 characters entered'],
])('chooses the language of %s', (locale, text) => {
  expect(indicatorLabel(locale, 1, 4, false)).toBe(text);
});
