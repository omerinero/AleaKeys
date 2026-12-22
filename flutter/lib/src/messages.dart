import 'config.dart';

/// The arguments of the native `start` method. Values that were not given are left out, so that the
/// native defaults apply. Throws an [ArgumentError] if a value is not valid.
Map<String, Object> encodeStart(AleaConfig config, ({int min, int max})? length) {
  if (length != null && (length.min < 1 || length.max < length.min)) {
    throw ArgumentError.value(length, 'length', 'Must satisfy 1 <= min <= max');
  }
  return {
    'config': _encodeConfig(config),
    if (length != null) 'length': {'min': length.min, 'max': length.max},
  };
}

Map<String, Object> _encodeConfig(AleaConfig config) => {
  'profile': ?config.profile?.name,
  'layout': ?config.layout?.name,
  'shuffle': ?config.shuffle?.name,
  'shuffleModifierKeys': ?config.shuffleModifierKeys,
  'showSpaceKey': ?config.showSpaceKey,
  'shuffleSpace': ?config.shuffleSpace,
  'showNewlineKey': ?config.showNewlineKey,
  'showReshuffleKey': ?config.showReshuffleKey,
  'actionKey': ?config.actionKey?.name,
  'haptics': ?config.haptics?.name,
  'blockScreenCapture': ?config.blockScreenCapture,
  'reshuffleKeyPosition': ?config.reshuffleKeyPosition?.name,
  'numerals': ?config.numerals?.name,
  if (config.theme case final theme?) 'theme': _encodeTheme(theme),
};

Map<String, Object> _encodeTheme(AleaTheme theme) => {
  if (theme.lightColors case final colors?) 'lightColors': _encodeColors(colors),
  if (theme.darkColors case final colors?) 'darkColors': _encodeColors(colors),
  'labelSize': ?_size('labelSize', theme.labelSize, canBeZero: false),
  'keyHeight': ?_size('keyHeight', theme.keyHeight, canBeZero: false),
  'keySpacing': ?_size('keySpacing', theme.keySpacing, canBeZero: true),
  'cornerRadius': ?_size('cornerRadius', theme.cornerRadius, canBeZero: true),
};

Map<String, Object> _encodeColors(AleaColors colors) => {
  'background': ?colors.background?.toARGB32(),
  'key': ?colors.key?.toARGB32(),
  'label': ?colors.label?.toARGB32(),
};

double? _size(String name, double? value, {required bool canBeZero}) {
  if (value == null || value.isFinite && (value > 0 || canBeZero && value == 0)) return value;
  throw ArgumentError.value(value, name, canBeZero ? 'Must be 0 or more' : 'Must be greater than 0');
}
