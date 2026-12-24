import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:flutter/gestures.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';

import 'config.dart';
import 'event.dart';
import 'messages.dart';

const _viewType = 'aleakeys/keyboard';

/// Controls an [AleaSecureKeyboard]. A controller belongs to one keyboard at a time.
class AleaKeyboardController {
  _AleaSecureKeyboardState? _keyboard;

  /// Moves the keys to new random positions. Does nothing while no keyboard is shown.
  void reshuffle() => _keyboard?._reshuffle();
}

/// The native keyboard in secure mode, which delivers the input as bytes.
///
/// It takes the whole width and the height that the keys need. At the bottom of the screen, the height
/// includes the safe area. The input is wiped when the widget is removed or its route is covered by
/// another one, and when [config] or [length] change.
class AleaSecureKeyboard extends StatefulWidget {
  /// Creates a keyboard. Values that are not valid throw an [ArgumentError].
  const AleaSecureKeyboard({
    super.key,
    this.config = const AleaConfig(),
    this.length,
    this.controller,
    required this.onSubmit,
    this.onEvent,
  });

  /// The configuration of the keyboard.
  final AleaConfig config;

  /// Accepted input length, up to 65536. Confirming a shorter input does nothing. `null` uses the default
  /// of the profile.
  final ({int min, int max})? length;

  /// Reshuffles the keys on request.
  final AleaKeyboardController? controller;

  /// Receives the input as ASCII bytes. Fill the list with zeros as soon as it has been used, and never
  /// turn it into a [String].
  final ValueChanged<Uint8List> onSubmit;

  /// Receives every [AleaEvent].
  final ValueChanged<AleaEvent>? onEvent;

  @override
  State<AleaSecureKeyboard> createState() => _AleaSecureKeyboardState();
}

class _AleaSecureKeyboardState extends State<AleaSecureKeyboard> {
  // The keyboard must receive every touch at once, also inside a scroll view.
  static final _gestureRecognizers = {
    const Factory<OneSequenceGestureRecognizer>(EagerGestureRecognizer.new),
  };

  late Map<String, Object> _arguments;
  MethodChannel? _channel;
  AndroidViewController? _androidView;
  TextDirection? _currentDirection;
  // Whether the native view of `_channel` exists.
  bool _isCreated = false;
  bool _isVisible = true;
  int _length = 0;
  // The native side sends the real height. Platform views without size are not created.
  double _height = 1;

  @override
  void initState() {
    super.initState();
    _arguments = encodeStart(widget.config, widget.length);
    widget.controller?._keyboard = this;
  }

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    // Disabled when another route or tab covers this one. The native view would stay in the window, with
    // its input, so it is removed.
    _isVisible = TickerMode.valuesOf(context).enabled;
    // The channel stays until the next view is created, because the native side still sends that it wiped the
    // input. The next view starts with the current values.
    if (!_isVisible) {
      _isCreated = false;
      _androidView = null;
    }
    // Neither `PlatformViewLink` nor `UiKitView` tells the native view that the direction changed.
    final direction = _direction(context);
    if (direction == _currentDirection) return;
    _currentDirection = direction;
    _androidView?.setLayoutDirection(direction);
    _sendDirection();
  }

  @override
  void didUpdateWidget(AleaSecureKeyboard oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (widget.controller != oldWidget.controller) {
      _release(oldWidget.controller);
      widget.controller?._keyboard = this;
    }
    if (widget.config != oldWidget.config || widget.length != oldWidget.length) {
      _arguments = encodeStart(widget.config, widget.length);
      _invoke('start', _arguments);
    }
  }

  @override
  void dispose() {
    _release(widget.controller);
    _channel?.setMethodCallHandler(null);
    _channel = null;
    _androidView = null;
    super.dispose();
  }

  TextDirection _direction(BuildContext context) => Directionality.maybeOf(context) ?? TextDirection.ltr;

  /// Another keyboard may have taken the controller already.
  void _release(AleaKeyboardController? controller) {
    if (controller?._keyboard == this) controller?._keyboard = null;
  }

  void _reshuffle() => _invoke('reshuffle');

  void _onCreated(int id) {
    if (!mounted || !_isVisible) return;
    _channel?.setMethodCallHandler(null);
    _channel = MethodChannel('${_viewType}_$id')..setMethodCallHandler(_onCall);
    _isCreated = true;
    // The previous view may not have sent yet that it wiped its input, and is no longer heard.
    if (_length > 0) _onCall(const MethodCall('inputChanged', 0));
    _sendDirection();
    // The native keyboard starts here, when its messages can already be received.
    _invoke('start', _arguments);
  }

  /// On iOS, Flutter does not send the direction itself.
  void _sendDirection() {
    if (defaultTargetPlatform != TargetPlatform.iOS) return;
    _invoke('setRightToLeft', _currentDirection == TextDirection.rtl);
  }

  /// Errors of the native side are not caught, so that they reach the error handler of the app.
  Future<void> _invoke(String method, [Object? arguments]) async {
    final channel = _channel;
    if (channel == null || !_isCreated) return;
    try {
      await channel.invokeMethod<void>(method, arguments);
    } on MissingPluginException {
      // Expected only if the native view was removed in the meantime.
      if (mounted && _isCreated && channel == _channel) rethrow;
    }
  }

  Future<void> _onCall(MethodCall call) async {
    try {
      switch (call.method) {
        case 'height':
          setState(() => _height = call.arguments as double);
        case 'submit':
          widget.onSubmit(call.arguments as Uint8List);
        case 'inputChanged':
          _length = call.arguments as int;
          widget.onEvent?.call(AleaInputChanged(_length));
        case 'reshuffled':
          widget.onEvent?.call(const AleaReshuffled());
        case 'confirmed':
          widget.onEvent?.call(const AleaConfirmed());
        case 'sendRequested':
          widget.onEvent?.call(const AleaSendRequested());
      }
    } catch (error, stack) {
      // The channel would send the errors of the app to the native side, where nobody sees them.
      FlutterError.reportError(
        FlutterErrorDetails(exception: error, stack: stack, library: 'aleakeys_flutter'),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    return SizedBox(width: double.infinity, height: _height, child: _isVisible ? _buildView(context) : null);
  }

  Widget _buildView(BuildContext context) {
    final direction = _currentDirection!;
    switch (defaultTargetPlatform) {
      case TargetPlatform.iOS:
        return UiKitView(
          viewType: _viewType,
          layoutDirection: direction,
          gestureRecognizers: _gestureRecognizers,
          onPlatformViewCreated: _onCreated,
        );
      case TargetPlatform.android:
        // `AndroidView` may use a virtual display. The keyboard would then be in another window, where
        // FLAG_SECURE does not protect the app and screen readers get a copy of its keys. A surface view
        // is always inside the window of the app, and receives the original touches.
        return PlatformViewLink(
          viewType: _viewType,
          surfaceFactory: (context, controller) => AndroidViewSurface(
            controller: controller as AndroidViewController,
            gestureRecognizers: _gestureRecognizers,
            hitTestBehavior: PlatformViewHitTestBehavior.opaque,
          ),
          onCreatePlatformView: (params) => _androidView =
              PlatformViewsService.initSurfaceAndroidView(
                  id: params.id,
                  viewType: _viewType,
                  layoutDirection: direction,
                  onFocus: () => params.onFocusChanged(true),
                )
                ..addOnPlatformViewCreatedListener(params.onPlatformViewCreated)
                ..addOnPlatformViewCreatedListener(_onCreated)
                ..create(),
        );
      default:
        throw UnsupportedError('AleaKeys supports only iOS and Android');
    }
  }
}
