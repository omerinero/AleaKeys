import { useEffect, useImperativeHandle, useLayoutEffect, useRef, useState } from 'react';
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

  // The native view exists also while an `Activity` hides it. React then runs only the cleanup, and the
  // effect when it is shown. A layout effect, because the ref is already empty in the cleanup of the others.
  const isShown = useRef(false);
  useLayoutEffect(() => {
    const view = native.current;
    if (!view) return;
    isShown.current = true;
    Commands.setActive(view, true);
    return () => {
      isShown.current = false;
      Commands.setActive(view, false);
    };
  }, []);

  // The event of the wiped input does not arrive if the component was removed, so it is sent here.
  const last = useRef({ length: 0, isWipeReported: false, onEvent });
  useEffect(() => {
    last.current.onEvent = onEvent;
  });
  useEffect(() => {
    const { current } = last;
    return () => {
      if (current.length === 0) return;
      current.length = 0;
      current.isWipeReported = true;
      current.onEvent?.({ type: 'inputChanged', length: 0 });
    };
  }, []);

  return (
    <NativeKeyboard
      ref={native}
      testID={testID}
      style={[style, { height }]}
      options={nativeOptions(config, length)}
      onViewReady={() => {
        // React Native may replace the native view without telling React, and the new one is empty.
        if (native.current && isShown.current) Commands.setActive(native.current, true);
        if (last.current.length === 0) return;
        last.current.length = 0;
        onEvent?.({ type: 'inputChanged', length: 0 });
      }}
      onHeightChange={({ nativeEvent }) => setHeight(nativeEvent.height)}
      onSubmitBytes={({ nativeEvent }) => {
        const values = nativeEvent.bytes;
        const bytes = Uint8Array.from(values);
        values.fill(0);
        onSubmit(bytes);
      }}
      onKeyboardEvent={({ nativeEvent: { type, length: count } }) => {
        if (type === 'inputChanged') {
          const isKnown = count === 0 && last.current.isWipeReported;
          last.current.length = count;
          last.current.isWipeReported = false;
          if (isKnown) return;
        }
        onEvent?.(type === 'inputChanged' ? { type, length: count } : { type });
      }}
    />
  );
}
