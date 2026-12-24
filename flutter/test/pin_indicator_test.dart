import 'package:aleakeys_flutter/aleakeys_flutter.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  Widget indicator({
    int length = 0,
    int capacity = 4,
    bool isError = false,
    Color? color,
    Color? errorColor,
    MediaQueryData media = const MediaQueryData(),
    Locale locale = const Locale('en'),
    TextDirection direction = TextDirection.ltr,
  }) => MediaQuery(
    data: media,
    child: Localizations(
      locale: locale,
      delegates: const [DefaultWidgetsLocalizations.delegate],
      child: Directionality(
        textDirection: direction,
        child: Center(
          child: AleaPinIndicator(
            length: length,
            capacity: capacity,
            isError: isError,
            color: color,
            errorColor: errorColor,
          ),
        ),
      ),
    ),
  );

  List<BoxDecoration> dots(WidgetTester tester) => [
    for (final dot in tester.widgetList<Container>(find.byType(Container))) dot.decoration! as BoxDecoration,
  ];

  int filled(WidgetTester tester) => dots(tester).where((dot) => dot.color != null).length;

  Finder label(String text) => find.bySemanticsLabel(text);

  double position(WidgetTester tester) => tester.getTopLeft(find.byType(Row)).dx;

  testWidgets('shows one dot per character and has a fixed size', (tester) async {
    await tester.pumpWidget(indicator(length: 3, capacity: 6));
    expect(dots(tester), hasLength(6));
    expect(filled(tester), 3);
    expect(tester.getSize(find.byType(AleaPinIndicator)), const Size(6 * 14 + 5 * 16, 14));
  });

  testWidgets('clamps the length', (tester) async {
    await tester.pumpWidget(indicator(length: 9));
    expect(filled(tester), 4);
    expect(label('4 of 4 characters entered'), findsOneWidget);
    await tester.pumpWidget(indicator(length: -1));
    expect(filled(tester), 0);
  });

  testWidgets('fills in the layout direction', (tester) async {
    bool isFilled(Widget dot) => ((dot as Container).decoration! as BoxDecoration).color != null;
    final filledDot = find.byWidgetPredicate((widget) => widget is Container && isFilled(widget));
    await tester.pumpWidget(indicator(length: 1));
    expect(tester.getTopLeft(filledDot), tester.getTopLeft(find.byType(AleaPinIndicator)));
    await tester.pumpWidget(indicator(length: 1, direction: TextDirection.rtl));
    expect(tester.getTopRight(filledDot), tester.getTopRight(find.byType(AleaPinIndicator)));
  });

  test('needs a capacity', () {
    expect(() => AleaPinIndicator(length: 0, capacity: 0), throwsArgumentError);
  });

  testWidgets('is one element that does not announce its changes', (tester) async {
    await tester.pumpWidget(indicator(length: 2));
    final node = tester.getSemantics(find.byType(AleaPinIndicator));
    expect(node, matchesSemantics(label: '2 of 4 characters entered'));
    expect(node.childrenCount, 0);
    await tester.pumpWidget(indicator(isError: true));
    expect(label('Incorrect. 0 of 4 characters entered'), findsOneWidget);
  });

  testWidgets('uses the language of the app', (tester) async {
    await tester.pumpWidget(indicator(length: 1, locale: const Locale('es')));
    expect(label('1 de 4 caracteres introducidos'), findsOneWidget);
    await tester.pumpWidget(indicator(length: 1, locale: const Locale('zh', 'TW')));
    expect(label('1 of 4 characters entered'), findsOneWidget);
  });

  testWidgets('follows dark mode and accepts other colors', (tester) async {
    await tester.pumpWidget(indicator(length: 1));
    expect(dots(tester).first.color, const Color(0xFF000000));
    await tester.pumpWidget(
      indicator(length: 1, media: const MediaQueryData(platformBrightness: Brightness.dark)),
    );
    expect(dots(tester).first.color, const Color(0xFFFFFFFF));
    const color = Color(0xFF0000FF);
    const errorColor = Color(0xFFFF00FF);
    await tester.pumpWidget(indicator(length: 1, color: color, errorColor: errorColor));
    expect(dots(tester).first.color, color);
    await tester.pumpWidget(indicator(length: 1, isError: true, color: color, errorColor: errorColor));
    expect(dots(tester).first.color, errorColor);
  });

  testWidgets('shakes once when the error appears', (tester) async {
    await tester.pumpWidget(indicator());
    final start = position(tester);
    await tester.pumpWidget(indicator(isError: true));
    await tester.pump(const Duration(milliseconds: 60));
    expect(position(tester), isNot(start));
    await tester.pumpAndSettle();
    expect(position(tester), start);
    await tester.pumpWidget(indicator(isError: true, length: 1));
    expect(tester.hasRunningAnimations, isFalse);
  });

  testWidgets('does not shake when the system reduces motion', (tester) async {
    addTearDown(tester.platformDispatcher.clearAccessibilityFeaturesTestValue);
    const media = MediaQueryData(disableAnimations: true);
    await tester.pumpWidget(indicator(media: media));
    await tester.pumpWidget(indicator(media: media, isError: true));
    expect(tester.hasRunningAnimations, isFalse);

    await tester.pumpWidget(indicator());
    tester.platformDispatcher.accessibilityFeaturesTestValue = const FakeAccessibilityFeatures(
      reduceMotion: true,
    );
    await tester.pumpWidget(indicator(isError: true));
    expect(tester.hasRunningAnimations, isFalse);
  });
}
