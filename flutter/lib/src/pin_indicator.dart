import 'dart:math';

import 'package:flutter/widgets.dart';

import 'strings.dart';

/// Shows how many characters of a PIN were entered, as dots. It only knows the length, never the
/// characters: set [length] from [AleaInputChanged].
class AleaPinIndicator extends StatefulWidget {
  /// Throws an [ArgumentError] if [capacity] is not greater than 0.
  AleaPinIndicator({
    super.key,
    required this.length,
    required this.capacity,
    this.isError = false,
    this.color,
    this.errorColor,
  }) {
    if (capacity < 1) throw ArgumentError.value(capacity, 'capacity', 'Must be greater than 0');
  }

  /// The number of filled dots, between 0 and [capacity]. Other values are clamped.
  final int length;

  /// The number of dots.
  final int capacity;

  /// Draws the dots in [errorColor], and shakes them when it turns `true`, unless the system reduces
  /// motion. Set it when the PIN is wrong and clear it, for example, when the user types again.
  final bool isError;

  /// Color of the dots. Default: the one of the key labels, black in light mode and white in dark mode.
  final Color? color;

  /// Color of the dots when [isError] is `true`. Default: red.
  final Color? errorColor;

  @override
  State<AleaPinIndicator> createState() => _AleaPinIndicatorState();
}

class _AleaPinIndicatorState extends State<AleaPinIndicator> with SingleTickerProviderStateMixin {
  static const _dotSize = 14.0;
  static const _spacing = 16.0;
  static const _outlineWidth = 1.5;
  static const _shakeOffsets = [0.0, -8.0, 8.0, -6.0, 6.0, -3.0, 3.0, 0.0];

  late final _shake = AnimationController(vsync: this, duration: const Duration(milliseconds: 400));
  late final _offset = TweenSequence([
    for (var i = 1; i < _shakeOffsets.length; i++)
      TweenSequenceItem(
        tween: Tween(begin: _shakeOffsets[i - 1], end: _shakeOffsets[i]),
        weight: 1,
      ),
  ]).animate(_shake);

  @override
  void didUpdateWidget(AleaPinIndicator oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (!widget.isError) {
      _shake.value = 0;
    } else if (!oldWidget.isError && !_reducesMotion) {
      _shake.forward(from: 0);
    }
  }

  // iOS reports "Reduce Motion" apart from the setting that disables animations.
  bool get _reducesMotion =>
      MediaQuery.maybeDisableAnimationsOf(context) == true ||
      View.of(context).platformDispatcher.accessibilityFeatures.reduceMotion;

  @override
  void dispose() {
    _shake.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final isDark = MediaQuery.maybePlatformBrightnessOf(context) == Brightness.dark;
    final color = widget.isError
        ? widget.errorColor ?? (isDark ? const Color(0xFFFF6961) : const Color(0xFFD70015))
        : widget.color ?? (isDark ? const Color(0xFFFFFFFF) : const Color(0xFF000000));
    final length = min(max(widget.length, 0), widget.capacity);
    final direction = Directionality.maybeOf(context) ?? TextDirection.ltr;
    final platformLocale = View.of(context).platformDispatcher.locale;
    return Semantics(
      container: true,
      label: pinIndicatorLabel(
        Localizations.maybeLocaleOf(context) ?? platformLocale,
        length: length,
        capacity: widget.capacity,
        isError: widget.isError,
      ),
      textDirection: direction,
      child: AnimatedBuilder(
        animation: _offset,
        builder: (context, child) => Transform.translate(offset: Offset(_offset.value, 0), child: child),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          spacing: _spacing,
          // The dots fill in the layout direction, like those of the native indicators.
          textDirection: direction,
          children: [
            for (var i = 0; i < widget.capacity; i++)
              Container(
                width: _dotSize,
                height: _dotSize,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  color: i < length ? color : null,
                  border: Border.all(color: color, width: _outlineWidth),
                ),
              ),
          ],
        ),
      ),
    );
  }
}
