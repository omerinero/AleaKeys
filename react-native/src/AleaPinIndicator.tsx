import { useEffect, useRef, useState } from 'react';
import type { ReactElement } from 'react';
import { AccessibilityInfo, Animated, Easing, StyleSheet, useColorScheme, View } from 'react-native';
import type { ColorValue, StyleProp, ViewStyle } from 'react-native';
import { indicatorLabel } from './strings';

export interface AleaPinIndicatorProps {
  /** The number of filled dots. Values out of range become 0 or `capacity`. */
  length: number;
  /** The number of dots. It must be positive. */
  capacity: number;
  /**
   * Draws the dots in `errorColor`, and shakes them when it turns `true`, unless the system reduces
   * motion. Set it when the PIN is wrong and clear it, for example, when the user types again.
   */
  isError?: boolean;
  /** Default: the color of the key labels, black in light mode and white in dark mode. */
  color?: ColorValue;
  /** Default: red. */
  errorColor?: ColorValue;
  style?: StyleProp<ViewStyle>;
  testID?: string;
}

const shakeOffsets = [0, -8, 8, -6, 6, -3, 3, 0];

/**
 * Shows how many characters of a PIN were entered, as dots. It only knows the length, never the
 * characters: set `length` from the event `inputChanged`.
 */
export function AleaPinIndicator(props: AleaPinIndicatorProps): ReactElement {
  const { capacity, isError = false, errorColor, style, testID } = props;
  if (!Number.isInteger(capacity) || capacity < 1) {
    throw new Error('AleaKeys: capacity must be a positive whole number');
  }
  const isDark = useColorScheme() === 'dark';
  const [shake] = useState(() => new Animated.Value(0));
  const wasError = useRef(isError);

  useEffect(() => {
    const isNew = isError && !wasError.current;
    wasError.current = isError;
    if (!isNew) return;
    let isCurrent = true;
    AccessibilityInfo.isReduceMotionEnabled().then(isReduced => {
      if (!isCurrent || isReduced) return;
      shake.setValue(0);
      Animated.timing(shake, { toValue: 1, duration: 400, easing: Easing.linear, useNativeDriver: true }).start();
    });
    return () => {
      isCurrent = false;
      shake.stopAnimation();
      shake.setValue(0);
    };
  }, [isError, shake]);

  const length = Math.min(Math.max(props.length, 0), capacity);
  const color = isError
    ? (errorColor ?? (isDark ? '#ff6961' : '#d70015'))
    : (props.color ?? (isDark ? 'white' : 'black'));
  const translateX = shake.interpolate({
    inputRange: shakeOffsets.map((_, index) => index / (shakeOffsets.length - 1)),
    outputRange: shakeOffsets,
  });

  return (
    <Animated.View
      accessible
      accessibilityLabel={indicatorLabel(Intl.DateTimeFormat().resolvedOptions().locale, length, capacity, isError)}
      testID={testID}
      style={[styles.row, style, { transform: [{ translateX }] }]}
    >
      {Array.from({ length: capacity }, (_, index) => (
        <View
          key={index}
          style={[styles.dot, { borderColor: color }, index < length && { backgroundColor: color }]}
        />
      ))}
    </Animated.View>
  );
}

const styles = StyleSheet.create({
  // The dots fill in the layout direction, as in the native indicators.
  row: { flexDirection: 'row', alignSelf: 'center', gap: 16 },
  dot: { width: 14, height: 14, borderRadius: 7, borderWidth: 1.5 },
});
