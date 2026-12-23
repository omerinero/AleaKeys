import { Activity, createRef } from 'react';
import { act, create } from 'react-test-renderer';
import type { ReactTestRenderer } from 'react-test-renderer';
import NativeKeyboard, { Commands } from '../AleaKeyboardViewNativeComponent';
import { AleaSecureKeyboard } from '../AleaSecureKeyboard';
import type { AleaSecureKeyboardProps, AleaSecureKeyboardRef } from '../AleaSecureKeyboard';
import defaults from '../../../test-resources/defaults.json';

let renderer: ReactTestRenderer | undefined;

const setActive = jest.spyOn(Commands, 'setActive').mockImplementation(() => {});
beforeEach(() => setActive.mockClear());

function render(props: Partial<AleaSecureKeyboardProps> = {}) {
  act(() => {
    renderer = create(<AleaSecureKeyboard onSubmit={() => {}} {...props} />);
  });
  return renderer!.root.findByType(NativeKeyboard).props;
}

afterEach(() => act(() => renderer?.unmount()));

const invalid = (value: unknown) => value as AleaSecureKeyboardProps;

describe('options', () => {
  it('sends nothing that was not given', () => {
    expect(render().options).toEqual({});
    expect(render({ config: {} }).options).toEqual({ config: {} });
    const config = { profile: 'password', shuffle: undefined, theme: { keyHeight: 48 } } as const;
    expect(render({ config }).options).toStrictEqual({ config: { profile: 'password', theme: { keyHeight: 48 } } });
  });

  it('sends every value of the native configuration', () => {
    const config: AleaSecureKeyboardProps['config'] = {
      profile: 'message',
      layout: 'numeric',
      shuffle: 'onEachKeystroke',
      shuffleModifierKeys: true,
      showSpaceKey: false,
      shuffleSpace: true,
      showNewlineKey: false,
      showReshuffleKey: false,
      actionKey: 'confirm',
      haptics: 'uniform',
      blockScreenCapture: false,
      reshuffleKeyPosition: 'top',
      numerals: 'latin',
    };
    expect(Object.keys(config).sort()).toEqual(Object.keys(defaults.AleaConfig).sort());
    const theme = { labelSize: 20, keyHeight: 50, keySpacing: 0, cornerRadius: 0 };
    expect(Object.keys(theme).sort()).toEqual(Object.keys(defaults.AleaTheme).sort());
    const options = render({ config: { ...config, theme }, length: { min: 1, max: 8 } }).options;
    expect(options).toEqual({ config: { ...config, theme }, length: { min: 1, max: 8 } });
  });

  it('sends colors as ARGB', () => {
    const theme = { lightColors: { key: '#fff' }, darkColors: { background: 'rgba(0, 0, 255, 0.5)' } };
    expect(render({ config: { theme } }).options).toEqual({
      config: { theme: { lightColors: { key: 0xffffffff }, darkColors: { background: 0x800000ff } } },
    });
  });

  it.each([
    [{ config: { shuffle: 'onshow' } }, 'config.shuffle must be one of never, onShow'],
    [{ config: { shuffle: null } }, 'config.shuffle must be one of'],
    [{ config: { profile: 'toString' } }, 'config.profile must be one of'],
    [{ config: { blockScreenCapture: 'false' } }, 'config.blockScreenCapture must be a boolean'],
    [{ config: { blockScreencapture: true } }, 'config.blockScreencapture does not exist'],
    [{ config: { toString: true } }, 'config.toString does not exist'],
    [{ config: null }, 'config must be an object'],
    [{ config: { theme: { keyHeight: 0 } } }, 'config.theme.keyHeight must be a positive number'],
    [{ config: { theme: { keySpacing: 1000.5 } } }, 'config.theme.keySpacing must be a positive number'],
    [{ config: { theme: { labelSize: 1e39 } } }, 'config.theme.labelSize must be a positive number'],
    [{ config: { theme: { keySpacing: NaN } } }, 'config.theme.keySpacing must be a positive number'],
    [{ config: { theme: { lightColors: { key: 'blu' } } } }, 'config.theme.lightColors.key must be a color'],
    [{ length: { min: 4 } }, 'length must be { min, max }'],
    [{ length: { min: 6, max: 4 } }, 'length must be { min, max }'],
    [{ length: { min: 0, max: 0 } }, 'length must be { min, max }'],
    [{ length: { min: 0, max: 4 } }, 'length must be { min, max }'],
    [{ length: { min: 1, max: 65537 } }, 'length must be { min, max }'],
    [{ length: { min: -1, max: 4 } }, 'length.min must be a whole number'],
    [{ length: { min: 1, max: 4.5 } }, 'length.max must be a whole number'],
  ])('rejects %j', (props, message) => {
    const error = jest.spyOn(console, 'error').mockImplementation(() => {});
    expect(() => render(invalid(props))).toThrow(message);
    error.mockRestore();
  });
});

it('accepts the longest length', () => {
  expect(render({ length: { min: 1, max: 65536 } }).options).toEqual({ length: { min: 1, max: 65536 } });
});

describe('events', () => {
  it('delivers the input as bytes, and clears the copy of the message', () => {
    const onSubmit = jest.fn();
    const message = [49, 50, 51, 126];
    render({ onSubmit }).onSubmitBytes({ nativeEvent: { bytes: message } });
    expect(onSubmit).toHaveBeenCalledTimes(1);
    const bytes = onSubmit.mock.calls[0][0];
    expect(bytes).toBeInstanceOf(Uint8Array);
    expect([...bytes]).toEqual([49, 50, 51, 126]);
    expect(message).toEqual([0, 0, 0, 0]);
  });

  it('maps the events', () => {
    const onEvent = jest.fn();
    const { onKeyboardEvent } = render({ onEvent });
    for (const nativeEvent of [
      { type: 'inputChanged', length: 3 },
      { type: 'reshuffled', length: 0 },
      { type: 'confirmed', length: 0 },
      { type: 'sendRequested', length: 0 },
    ]) onKeyboardEvent({ nativeEvent });
    expect(onEvent.mock.calls.map(([event]) => event)).toStrictEqual([
      { type: 'inputChanged', length: 3 },
      { type: 'reshuffled' },
      { type: 'confirmed' },
      { type: 'sendRequested' },
    ]);
  });

  it('reports the wiped input when it is removed', () => {
    const onEvent = jest.fn();
    const { onKeyboardEvent } = render({ onEvent });
    onKeyboardEvent({ nativeEvent: { type: 'inputChanged', length: 2 } });
    act(() => renderer!.unmount());
    expect(onEvent.mock.calls.map(([event]) => event)).toEqual([
      { type: 'inputChanged', length: 2 },
      { type: 'inputChanged', length: 0 },
    ]);
  });

  it('reports nothing when it is removed without input', () => {
    const onEvent = jest.fn();
    const { onKeyboardEvent } = render({ onEvent });
    onKeyboardEvent({ nativeEvent: { type: 'inputChanged', length: 0 } });
    act(() => renderer!.unmount());
    expect(onEvent).toHaveBeenCalledTimes(1);
  });

  it('works without onEvent', () => {
    expect(() => render().onKeyboardEvent({ nativeEvent: { type: 'reshuffled', length: 0 } })).not.toThrow();
  });
});

it('has no native keyboard while an Activity hides it', () => {
  const onEvent = jest.fn();
  const screen = (mode: 'visible' | 'hidden') => (
    <Activity mode={mode}>
      <AleaSecureKeyboard onSubmit={() => {}} onEvent={onEvent} />
    </Activity>
  );
  act(() => {
    renderer = create(screen('visible'));
  });
  const states = () => setActive.mock.calls.map(([, active]) => active);
  expect(states()).toEqual([true]);
  const { onKeyboardEvent } = renderer!.root.findByType(NativeKeyboard).props;
  const send = (length: number) => onKeyboardEvent({ nativeEvent: { type: 'inputChanged', length } });
  send(3);
  act(() => renderer!.update(screen('hidden')));
  expect(states()).toEqual([true, false]);
  // The native event of the same wipe arrives later, and is not repeated.
  send(0);
  expect(onEvent.mock.calls.map(([event]) => event.length)).toEqual([3, 0]);

  act(() => renderer!.update(screen('visible')));
  expect(states()).toEqual([true, false, true]);
  send(1);
  send(0);
  expect(onEvent.mock.calls.map(([event]) => event.length)).toEqual([3, 0, 1, 0]);
});

it('starts the native keyboard only when a hidden Activity is shown', () => {
  const screen = (mode: 'visible' | 'hidden') => (
    <Activity mode={mode}>
      <AleaSecureKeyboard onSubmit={() => {}} />
    </Activity>
  );
  act(() => {
    renderer = create(screen('hidden'));
  });
  expect(setActive).not.toHaveBeenCalled();
  act(() => renderer!.update(screen('visible')));
  expect(setActive.mock.calls.map(([, active]) => active)).toEqual([true]);
});

it('starts a native view that replaces the first one', () => {
  const onEvent = jest.fn();
  const { onKeyboardEvent, onViewReady } = render({ onEvent });
  onViewReady({ nativeEvent: null });
  expect(onEvent).not.toHaveBeenCalled();
  onKeyboardEvent({ nativeEvent: { type: 'inputChanged', length: 2 } });
  setActive.mockClear();
  onViewReady({ nativeEvent: null });
  expect(setActive.mock.calls.map(([, active]) => active)).toEqual([true]);
  expect(onEvent.mock.calls.map(([event]) => event.length)).toEqual([2, 0]);
});

it('takes the height of the native keyboard', () => {
  const { onHeightChange } = render({ style: { height: 10, margin: 5 } });
  act(() => onHeightChange({ nativeEvent: { height: 238.5 } }));
  expect(renderer!.root.findByType(NativeKeyboard).props.style).toEqual([{ height: 10, margin: 5 }, { height: 238.5 }]);
});

it('reshuffles through the ref', () => {
  const reshuffle = jest.spyOn(Commands, 'reshuffle').mockImplementation(() => {});
  const ref = createRef<AleaSecureKeyboardRef>();
  render({ ref });
  ref.current!.reshuffle();
  expect(reshuffle).toHaveBeenCalledTimes(1);
  reshuffle.mockRestore();
});
