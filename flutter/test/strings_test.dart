import 'dart:convert';
import 'dart:io';
import 'dart:ui';

import 'package:aleakeys_flutter/src/strings.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  // Only exists in the repository, not in the published package.
  final catalog = File('../ios/Sources/AleaKeys/Resources/Localizable.xcstrings');

  test('the texts are those of the native indicator', skip: !catalog.existsSync(), () {
    final json = jsonDecode(catalog.readAsStringSync()) as Map<String, dynamic>;
    final strings = json['strings'] as Map<String, dynamic>;
    Map<String, dynamic> translations(String key) =>
        (strings[key] as Map<String, dynamic>)['localizations'] as Map<String, dynamic>;
    String value(Object? translation) =>
        ((translation! as Map<String, dynamic>)['stringUnit'] as Map<String, dynamic>)['value'] as String;

    final progress = translations('%lld of %lld characters entered');
    final incorrect = translations('Incorrect. %@');
    expect(progress.length, greaterThanOrEqualTo(16));
    for (final language in progress.keys) {
      final text = value(progress[language]).replaceFirst(r'%1$lld', '3').replaceFirst(r'%2$lld', '6');
      final locale = Locale(language.split('-').first);
      expect(pinIndicatorLabel(locale, length: 3, capacity: 6, isError: false), text);
      expect(
        pinIndicatorLabel(locale, length: 3, capacity: 6, isError: true),
        value(incorrect[language]).replaceFirst('%@', text),
      );
    }
  });
}
