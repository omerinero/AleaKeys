import { codegenNativeCommands, codegenNativeComponent } from 'react-native';
import type { CodegenTypes, HostComponent, ViewProps } from 'react-native';

type SubmitEvent = Readonly<{ bytes: CodegenTypes.Int32[] }>;

type KeyboardEvent = Readonly<{
  type: 'inputChanged' | 'reshuffled' | 'confirmed' | 'sendRequested';
  /** Only used by `inputChanged`. */
  length: CodegenTypes.Int32;
}>;

type HeightEvent = Readonly<{ height: CodegenTypes.Double }>;

export interface NativeProps extends ViewProps {
  /** Untyped, so that the native side knows which values were not given and applies its defaults. */
  options?: CodegenTypes.UnsafeMixed;
  onSubmitBytes?: CodegenTypes.DirectEventHandler<SubmitEvent>;
  onKeyboardEvent?: CodegenTypes.DirectEventHandler<KeyboardEvent>;
  /** The native view is in the window, and has no keyboard until it is active. */
  onViewReady?: CodegenTypes.DirectEventHandler<null>;
  onHeightChange?: CodegenTypes.DirectEventHandler<HeightEvent>;
}

interface NativeCommands {
  reshuffle: (viewRef: React.ElementRef<HostComponent<NativeProps>>) => void;
  /** The native keyboard exists, with its input, only while the view is active. */
  setActive: (viewRef: React.ElementRef<HostComponent<NativeProps>>, active: boolean) => void;
}

export const Commands: NativeCommands = codegenNativeCommands<NativeCommands>({
  supportedCommands: ['reshuffle', 'setActive'],
});

export default codegenNativeComponent<NativeProps>('AleaKeyboardView') as HostComponent<NativeProps>;
