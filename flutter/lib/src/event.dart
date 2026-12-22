import 'package:flutter/foundation.dart';

/// Keyboard events. They never reveal which key was pressed.
@immutable
sealed class AleaEvent {
  const AleaEvent();
}

/// The input now contains [length] characters. It is 0 after the input is submitted or wiped.
final class AleaInputChanged extends AleaEvent {
  /// Created by the keyboard.
  const AleaInputChanged(this.length);

  /// The number of characters entered.
  final int length;

  @override
  bool operator ==(Object other) => other is AleaInputChanged && other.length == length;

  @override
  int get hashCode => length.hashCode;

  @override
  String toString() => 'AleaInputChanged($length)';
}

/// The keys moved to new positions.
final class AleaReshuffled extends AleaEvent {
  /// Created by the keyboard.
  const AleaReshuffled();
}

/// The confirm key was pressed and the input was accepted.
final class AleaConfirmed extends AleaEvent {
  /// Created by the keyboard.
  const AleaConfirmed();
}

/// The send key was pressed and the input was accepted.
final class AleaSendRequested extends AleaEvent {
  /// Created by the keyboard.
  const AleaSendRequested();
}
