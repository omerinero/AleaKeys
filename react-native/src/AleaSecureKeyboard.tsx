import { useEffect, useImperativeHandle, useRef, useState } from 'react';
import type { ComponentRef, ReactElement, Ref } from 'react';
import type { StyleProp, ViewStyle } from 'react-native';
import NativeKeyboard, { Commands } from './AleaKeyboardViewNativeComponent';
import { nativeOptions } from './options';
import type { AleaConfig, AleaEvent, AleaLength } from './types';

/** What a ref to `AleaSecureKeyboard` gives. */
export interface AleaSecureKeyboardRef {
  /** Moves the keys to new random positions. */
  reshuffle(): void;
}

export interface AleaSecureKeyboardProps {
  ref?: Ref<AleaSecureKeyboardRef>;
  /** A new value starts over with empty input. An equal one changes nothing. */
  config?: AleaConfig;
  /** Default: 4-6 for `pin`, 1-128 for `password`, 1-4096 for `message`. */
  length?: AleaLength;
  /**
   * Receives the input as ASCII bytes. The native buffer is already wiped. Call `bytes.fill(0)` as
   * soon as you have used them.
   */
  onSubmit: (bytes: Uint8Array) => void;
  onEvent?: (event: AleaEvent) => void;
  /** The height is always the one that the keyboard needs. */
  style?: StyleProp<ViewStyle>;
  testID?: string;
}

/**
 * Keyboard whose keys are placed in random positions. It delivers the input as bytes, never as a
 * string. Removing it wipes the input.
 */
export function AleaSecureKeyboard(props: AleaSecureKeyboardProps): ReactElement {
  const { ref, config, length, onSubmit, onEvent, style, testID } = props;
  const [height, setHeight] = useState(0);
  const native = useRef<ComponentRef<typeof NativeKeyboard>>(null);

  useImperativeHandle(ref, () => ({
    reshuffle() {
      if (native.current) Commands.reshuffle(native.current);
    },
  }), []);

  // The native view wipes its input when it is removed, but its events no longer arrive then.
  const last = useRef({ length: 0, onEvent });
  useEffect(() => {
    last.current.onEvent = onEvent;
  });
  useEffect(() => {
    const { current } = last;
    return () => {
      if (current.length > 0) current.onEvent?.({ type: 'inputChanged', length: 0 });
      current.length = 0;
    };
  }, []);

  return (
    <NativeKeyboard
      ref={native}
      testID={testID}
      style={[style, { height }]}
      options={nativeOptions(config, length)}
      onHeightChange={({ nativeEvent }) => setHeight(nativeEvent.height)}
      onSubmitBytes={({ nativeEvent }) => {
        const values = nativeEvent.bytes;
        const bytes = Uint8Array.from(values);
        values.fill(0);
        onSubmit(bytes);
      }}
      onKeyboardEvent={({ nativeEvent: { type, length: count } }) => {
        if (type === 'inputChanged') last.current.length = count;
        onEvent?.(type === 'inputChanged' ? { type, length: count } : { type });
      }}
    />
  );
}
