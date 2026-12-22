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
  onHeightChange?: CodegenTypes.DirectEventHandler<HeightEvent>;
}

interface NativeCommands {
  reshuffle: (viewRef: React.ElementRef<HostComponent<NativeProps>>) => void;
}

export const Commands: NativeCommands = codegenNativeCommands<NativeCommands>({
  supportedCommands: ['reshuffle'],
});

export default codegenNativeComponent<NativeProps>('AleaKeyboardView') as HostComponent<NativeProps>;
