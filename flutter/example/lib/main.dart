import 'dart:typed_data';

import 'package:aleakeys_flutter/aleakeys_flutter.dart';
import 'package:material_ui/material_ui.dart';

void main() => runApp(
  MaterialApp(
    title: 'AleaKeys',
    theme: ThemeData.light(),
    darkTheme: ThemeData.dark(),
    home: const HomeScreen(),
  ),
);

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  var _blockScreenCapture = true;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('AleaKeys')),
      body: ListView(
        children: [
          SwitchListTile(
            title: const Text('Block screen capture'),
            value: _blockScreenCapture,
            onChanged: (value) => setState(() => _blockScreenCapture = value),
          ),
          _link('PIN', PinScreen(blockScreenCapture: _blockScreenCapture)),
          _link('Password', _text(AleaProfile.password)),
          _link('Message', _text(AleaProfile.message)),
        ],
      ),
    );
  }

  Widget _text(AleaProfile profile) => TextScreen(profile: profile, blockScreenCapture: _blockScreenCapture);

  Widget _link(String title, Widget screen) => ListTile(
    title: Text(title),
    onTap: () => Navigator.push(context, MaterialPageRoute<void>(builder: (_) => screen)),
  );
}

/// The correct PIN is 1234.
class PinScreen extends StatefulWidget {
  const PinScreen({super.key, required this.blockScreenCapture});

  final bool blockScreenCapture;

  @override
  State<PinScreen> createState() => _PinScreenState();
}

class _PinScreenState extends State<PinScreen> {
  static const _length = 4;
  static const _pin = [0x31, 0x32, 0x33, 0x34];

  final _keyboard = AleaKeyboardController();
  var _enteredLength = 0;
  var _isWrong = false;
  var _message = 'Enter 1234';

  void _onEvent(AleaEvent event) {
    if (event is! AleaInputChanged) return;
    setState(() {
      _enteredLength = event.length;
      // The keyboard also reports the empty input after a wrong PIN.
      if (event.length > 0) _isWrong = false;
    });
  }

  void _onSubmit(Uint8List pin) {
    var isCorrect = pin.length == _pin.length;
    for (var i = 0; isCorrect && i < pin.length; i++) {
      isCorrect = pin[i] == _pin[i];
    }
    pin.fillRange(0, pin.length, 0);
    setState(() {
      _isWrong = !isCorrect;
      _message = isCorrect ? 'Correct PIN' : 'Wrong PIN';
    });
  }

  @override
  Widget build(BuildContext context) {
    return KeyboardScreen(
      title: 'PIN',
      keyboard: _keyboard,
      onEvent: _onEvent,
      content: [
        Text(_message),
        AleaPinIndicator(length: _enteredLength, capacity: _length, isError: _isWrong),
      ],
      builder: (onEvent) => AleaSecureKeyboard(
        controller: _keyboard,
        config: AleaConfig(
          showReshuffleKey: true,
          reshuffleKeyPosition: AleaReshuffleKeyPosition.top,
          blockScreenCapture: widget.blockScreenCapture,
        ),
        length: (min: _length, max: _length),
        onSubmit: _onSubmit,
        onEvent: onEvent,
      ),
    );
  }
}

/// Passwords and messages. It only shows how many bytes were received.
class TextScreen extends StatefulWidget {
  const TextScreen({super.key, required this.profile, required this.blockScreenCapture});

  final AleaProfile profile;
  final bool blockScreenCapture;

  @override
  State<TextScreen> createState() => _TextScreenState();
}

class _TextScreenState extends State<TextScreen> {
  final _keyboard = AleaKeyboardController();
  var _message = 'Nothing received';

  @override
  Widget build(BuildContext context) {
    return KeyboardScreen(
      title: widget.profile == AleaProfile.password ? 'Password' : 'Message',
      keyboard: _keyboard,
      content: [Text(_message)],
      builder: (onEvent) => AleaSecureKeyboard(
        controller: _keyboard,
        config: AleaConfig(profile: widget.profile, blockScreenCapture: widget.blockScreenCapture),
        onSubmit: (input) {
          final length = input.length;
          input.fillRange(0, length, 0);
          setState(() => _message = 'Received $length bytes');
        },
        onEvent: onEvent,
      ),
    );
  }
}

/// Shows [content], the last events and the keyboard.
class KeyboardScreen extends StatefulWidget {
  const KeyboardScreen({
    super.key,
    required this.title,
    required this.keyboard,
    required this.content,
    required this.builder,
    this.onEvent,
  });

  final String title;
  final AleaKeyboardController keyboard;
  final List<Widget> content;
  final Widget Function(ValueChanged<AleaEvent> onEvent) builder;
  final ValueChanged<AleaEvent>? onEvent;

  @override
  State<KeyboardScreen> createState() => _KeyboardScreenState();
}

class _KeyboardScreenState extends State<KeyboardScreen> {
  final _events = <String>[];

  void _onEvent(AleaEvent event) {
    setState(() {
      _events.add(switch (event) {
        AleaInputChanged(:final length) => 'length $length',
        AleaReshuffled() => 'reshuffled',
        AleaConfirmed() => 'confirmed',
        AleaSendRequested() => 'send requested',
      });
      if (_events.length > 4) _events.removeAt(0);
    });
    widget.onEvent?.call(event);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Text(widget.title),
        actions: [TextButton(onPressed: widget.keyboard.reshuffle, child: const Text('Reshuffle'))],
      ),
      body: Column(
        children: [
          Expanded(
            child: SingleChildScrollView(
              padding: const EdgeInsets.all(16),
              child: Center(
                child: Column(
                  spacing: 16,
                  children: [...widget.content, Text('Events: ${_events.join(', ')}')],
                ),
              ),
            ),
          ),
          widget.builder(_onEvent),
        ],
      ),
    );
  }
}
