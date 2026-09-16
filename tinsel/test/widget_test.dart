// Basic smoke test: the Tinsel app boots and lands on the onboarding screen.

import 'package:flutter_test/flutter_test.dart';

import 'package:tinsel/main.dart';

void main() {
  testWidgets('Tinsel boots to onboarding', (WidgetTester tester) async {
    await tester.pumpWidget(const TinselApp());
    await tester.pump();

    expect(find.text('One circle, one secret each'), findsOneWidget);
    expect(find.text('Skip'), findsOneWidget);
  });
}
