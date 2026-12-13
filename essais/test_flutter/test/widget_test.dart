import 'package:flutter_test/flutter_test.dart';
import 'package:test_flutter/main.dart';

void main() {
  testWidgets("L'application MedicaScan demarre", (WidgetTester tester) async {
    await tester.pumpWidget(const TestEnvApp());
    expect(find.byType(TestPage), findsOneWidget);
  });
}