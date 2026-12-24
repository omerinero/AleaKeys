import 'dart:async';

import 'package:aleakeys_flutter/aleakeys_flutter.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

/// Plays the native side of the platform views and their channels.
class FakePlatform {
  FakePlatform(this.tester) {
    messenger.setMockMethodCallHandler(SystemChannels.platform_views, (call) async {
      switch (call.method) {
        case 'create':
          final arguments = call.arguments as Map<Object?, Object?>;
          await creation?.future;
          id = arguments['id']! as int;
          views.add(arguments);
          messenger.setMockMethodCallHandler(channel, (call) async {
            if (call.method == 'setRightToLeft') {
              directions.add(call.arguments as bool);
            } else {
              calls.add(call);
            }
            return null;
          });
          // The id of the texture, on Android.
          return 1;
        case 'setDirection':
          // `View.LAYOUT_DIRECTION_RTL` is 1.
          directions.add((call.arguments as Map)['direction'] == 1);
          return null;
        case 'resize':
          return call.arguments;
        case 'dispose':
          // The answer when nobody listens to the channel.
          messenger.setMockMessageHandler(channel.name, (_) async => null);
          return null;
        default:
          return null;
      }
    });
  }

  final WidgetTester tester;
  final views = <Map<Object?, Object?>>[];
  final calls = <MethodCall>[];

  /// The layout directions sent to views that exist: whether they are right to left.
  final directions = <bool>[];
  late int id;

  /// Delays the creation of the next views until it completes.
  Completer<void>? creation;

  TestDefaultBinaryMessenger get messenger => tester.binding.defaultBinaryMessenger;
  MethodChannel get channel => MethodChannel('aleakeys/keyboard_$id');

  /// The native side calls [method].
  Future<void> send(String method, [Object? arguments]) => messenger.handlePlatformMessage(
    channel.name,
    const StandardMethodCodec().encodeMethodCall(MethodCall(method, arguments)),
    null,
  );
}

void main() {
  Widget app(Widget child) => Directionality(
    textDirection: TextDirection.ltr,
    child: Align(alignment: Alignment.bottomCenter, child: child),
  );

  Widget keyboard({
    AleaConfig config = const AleaConfig(),
    ({int min, int max})? length,
    AleaKeyboardController? controller,
    ValueChanged<Uint8List>? onSubmit,
    ValueChanged<AleaEvent>? onEvent,
  }) => app(
    AleaSecureKeyboard(
      config: config,
      length: length,
      controller: controller,
      onSubmit: onSubmit ?? (_) {},
      onEvent: onEvent,
    ),
  );

  final platforms = TargetPlatformVariant({TargetPlatform.iOS, TargetPlatform.android});

  testWidgets('sends only the values that were given', variant: platforms, (tester) async {
    final platform = FakePlatform(tester);
    await tester.pumpWidget(keyboard());
    await tester.pumpAndSettle();
    expect(platform.views.single['viewType'], 'aleakeys/keyboard');
    expect(platform.calls.single.method, 'start');
    expect(platform.calls.single.arguments, {'config': <String, Object>{}});
  });

  testWidgets('sends every value with its native name', variant: platforms, (tester) async {
    final platform = FakePlatform(tester);
    await tester.pumpWidget(
      keyboard(
        length: (min: 8, max: 64),
        config: const AleaConfig(
          profile: AleaProfile.password,
          layout: AleaLayout.alphanumeric,
          shuffle: AleaShuffle.onEachKeystroke,
          shuffleModifierKeys: false,
          showSpaceKey: true,
          shuffleSpace: true,
          showNewlineKey: false,
          showReshuffleKey: true,
          actionKey: AleaActionKey.send,
          haptics: AleaHaptics.uniform,
          blockScreenCapture: false,
          reshuffleKeyPosition: AleaReshuffleKeyPosition.top,
          numerals: AleaNumerals.latin,
          theme: AleaTheme(
            lightColors: AleaColors(background: Color(0xFF112233), key: Color(0x80445566)),
            darkColors: AleaColors(label: Color(0xFFFFFFFF)),
            labelSize: 20,
            keyHeight: 48,
            keySpacing: 0,
            cornerRadius: 4,
          ),
        ),
      ),
    );
    await tester.pumpAndSettle();
    expect(platform.calls.single.arguments, {
      'length': {'min': 8, 'max': 64},
      'config': {
        'profile': 'password',
        'layout': 'alphanumeric',
        'shuffle': 'onEachKeystroke',
        'shuffleModifierKeys': false,
        'showSpaceKey': true,
        'shuffleSpace': true,
        'showNewlineKey': false,
        'showReshuffleKey': true,
        'actionKey': 'send',
        'haptics': 'uniform',
        'blockScreenCapture': false,
        'reshuffleKeyPosition': 'top',
        'numerals': 'latin',
        'theme': {
          'lightColors': {'background': 0xFF112233, 'key': 0x80445566},
          'darkColors': {'label': 0xFFFFFFFF},
          'labelSize': 20.0,
          'keyHeight': 48.0,
          'keySpacing': 0.0,
          'cornerRadius': 4.0,
        },
      },
    });
  });

  testWidgets('delivers the input as bytes that can be erased', variant: platforms, (tester) async {
    final platform = FakePlatform(tester);
    Uint8List? input;
    await tester.pumpWidget(keyboard(onSubmit: (bytes) => input = bytes));
    await tester.pumpAndSettle();
    await platform.send('submit', Uint8List.fromList([0x31, 0x32, 0x33, 0x34]));
    expect(input, [0x31, 0x32, 0x33, 0x34]);
    input!.fillRange(0, 4, 0);
    expect(input, [0, 0, 0, 0]);
  });

  testWidgets('maps the events and keeps their order', variant: platforms, (tester) async {
    final platform = FakePlatform(tester);
    final events = <AleaEvent>[];
    await tester.pumpWidget(keyboard(onEvent: events.add));
    await tester.pumpAndSettle();
    await platform.send('inputChanged', 3);
    await platform.send('reshuffled');
    await platform.send('confirmed');
    await platform.send('sendRequested');
    expect(events, const [AleaInputChanged(3), AleaReshuffled(), AleaConfirmed(), AleaSendRequested()]);
  });

  testWidgets('takes the height of the native keyboard', variant: platforms, (tester) async {
    final platform = FakePlatform(tester);
    await tester.pumpWidget(keyboard());
    await tester.pumpAndSettle();
    await platform.send('height', 272.5);
    await tester.pump();
    expect(tester.getSize(find.byType(AleaSecureKeyboard)), const Size(800, 272.5));
  });

  testWidgets('starts again only when the config or the length change', variant: platforms, (tester) async {
    final platform = FakePlatform(tester);
    await tester.pumpWidget(keyboard(config: AleaConfig(theme: AleaTheme(keyHeight: 50))));
    await tester.pumpAndSettle();
    await tester.pumpWidget(keyboard(config: AleaConfig(theme: AleaTheme(keyHeight: 50))));
    expect(platform.calls, hasLength(1));
    await tester.pumpWidget(keyboard(config: AleaConfig(theme: AleaTheme(keyHeight: 51))));
    await tester.pumpWidget(
      keyboard(
        config: AleaConfig(theme: AleaTheme(keyHeight: 51)),
        length: (min: 4, max: 4),
      ),
    );
    expect(platform.calls.map((call) => call.method), ['start', 'start', 'start']);
    expect(platform.views, hasLength(1));
  });

  testWidgets('the controller reshuffles the keyboard that has it', variant: platforms, (tester) async {
    final platform = FakePlatform(tester);
    final controller = AleaKeyboardController()..reshuffle();
    await tester.pumpWidget(keyboard(controller: controller));
    await tester.pumpAndSettle();
    controller.reshuffle();
    expect(platform.calls.last.method, 'reshuffle');
    await tester.pumpWidget(keyboard(controller: AleaKeyboardController()));
    controller.reshuffle();
    await tester.pumpWidget(const SizedBox());
    controller.reshuffle();
    expect(platform.calls, hasLength(2));
  });

  testWidgets('removes the native keyboard while another route covers it', variant: platforms, (
    tester,
  ) async {
    final platform = FakePlatform(tester);
    Widget covered(bool isCovered) => app(
      TickerMode(
        enabled: !isCovered,
        child: AleaSecureKeyboard(onSubmit: (_) {}),
      ),
    );
    await tester.pumpWidget(covered(false));
    await tester.pumpAndSettle();
    await platform.send('height', 272.0);
    await tester.pumpWidget(covered(true));
    expect(tester.getSize(find.byType(AleaSecureKeyboard)).height, 272);
    expect(find.byType(UiKitView), findsNothing);
    expect(find.byType(PlatformViewLink), findsNothing);
    await tester.pumpWidget(covered(false));
    await tester.pumpAndSettle();
    expect(platform.views, hasLength(2));
    expect(platform.calls.map((call) => call.method), ['start', 'start']);
  });

  testWidgets('sends nothing until the keyboard that was covered exists again', variant: platforms, (
    tester,
  ) async {
    final platform = FakePlatform(tester);
    final controller = AleaKeyboardController();
    final events = <AleaEvent>[];
    Widget covered(bool isCovered, {int max = 6}) => app(
      TickerMode(
        enabled: !isCovered,
        child: AleaSecureKeyboard(
          controller: controller,
          length: (min: 4, max: max),
          onSubmit: (_) {},
          onEvent: events.add,
        ),
      ),
    );
    await tester.pumpWidget(covered(false));
    await tester.pumpAndSettle();
    await tester.pumpWidget(covered(true));
    controller.reshuffle();
    // The native side wipes the input when its view is removed.
    await platform.send('inputChanged', 0);
    expect(events, const [AleaInputChanged(0)]);

    platform.creation = Completer();
    await tester.pumpWidget(covered(false));
    await tester.pumpWidget(covered(false, max: 8));
    controller.reshuffle();
    await tester.pumpAndSettle();
    expect(tester.takeException(), isNull);
    expect(platform.calls, hasLength(1));

    platform.creation!.complete();
    await tester.pumpAndSettle();
    expect(platform.calls.map((call) => call.method), ['start', 'start']);
    expect((platform.calls.last.arguments as Map)['length'], {'min': 4, 'max': 8});
    controller.reshuffle();
    expect(platform.calls.last.method, 'reshuffle');
  });

  testWidgets('reports the wiped input if the previous view did not', variant: platforms, (tester) async {
    final platform = FakePlatform(tester);
    final events = <AleaEvent>[];
    Widget covered(bool isCovered) => app(
      TickerMode(
        enabled: !isCovered,
        child: AleaSecureKeyboard(onSubmit: (_) {}, onEvent: events.add),
      ),
    );
    await tester.pumpWidget(covered(false));
    await tester.pumpAndSettle();
    await platform.send('inputChanged', 3);
    await tester.pumpWidget(covered(true));
    await tester.pumpWidget(covered(false));
    await tester.pumpAndSettle();
    expect(events, const [AleaInputChanged(3), AleaInputChanged(0)]);
  });

  testWidgets('follows the layout direction and keeps the input', variant: platforms, (tester) async {
    final platform = FakePlatform(tester);
    Widget directed(TextDirection direction) => Directionality(
      textDirection: direction,
      child: AleaSecureKeyboard(onSubmit: (_) {}),
    );
    await tester.pumpWidget(directed(TextDirection.ltr));
    await tester.pumpAndSettle();
    await tester.pumpWidget(directed(TextDirection.rtl));
    await tester.pumpAndSettle();
    expect(platform.views, hasLength(1));
    expect(platform.calls, hasLength(1));
    // On Android, the first one is part of the creation.
    expect(platform.directions, [if (defaultTargetPlatform == TargetPlatform.iOS) false, true]);
  });

  testWidgets('messages after the widget was removed are ignored', variant: platforms, (tester) async {
    final platform = FakePlatform(tester);
    final events = <AleaEvent>[];
    await tester.pumpWidget(keyboard(onEvent: events.add));
    await tester.pumpAndSettle();
    await tester.pumpWidget(const SizedBox());
    await platform.send('inputChanged', 0);
    expect(events, isEmpty);
  });

  testWidgets('reports the errors of the callbacks', variant: platforms, (tester) async {
    final platform = FakePlatform(tester);
    await tester.pumpWidget(keyboard(onEvent: (_) => throw StateError('app')));
    await tester.pumpAndSettle();
    await platform.send('reshuffled');
    expect(tester.takeException(), isStateError);
  });

  testWidgets('the longest length is valid', variant: platforms, (tester) async {
    final platform = FakePlatform(tester);
    await tester.pumpWidget(keyboard(length: (min: 1, max: 65536)));
    await tester.pumpAndSettle();
    expect((platform.calls.single.arguments as Map)['length'], {'min': 1, 'max': 65536});
  });

  testWidgets('invalid values are errors', (tester) async {
    for (final widget in [
      keyboard(length: (min: 0, max: 4)),
      keyboard(length: (min: 5, max: 4)),
      keyboard(length: (min: 1, max: 65537)),
      keyboard(config: const AleaConfig(theme: AleaTheme(labelSize: 0))),
      keyboard(
        config: const AleaConfig(theme: AleaTheme(keyHeight: double.nan)),
      ),
      keyboard(config: const AleaConfig(theme: AleaTheme(keySpacing: -1))),
      keyboard(config: const AleaConfig(theme: AleaTheme(keySpacing: 1000.5))),
      keyboard(config: const AleaConfig(theme: AleaTheme(labelSize: 1e39))),
      keyboard(
        config: const AleaConfig(theme: AleaTheme(cornerRadius: double.infinity)),
      ),
    ]) {
      await tester.pumpWidget(widget);
      expect(tester.takeException(), isArgumentError);
      await tester.pumpWidget(const SizedBox());
    }
  });
}
