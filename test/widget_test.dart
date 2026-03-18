import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:headphones/main.dart';

void main() {
  testWidgets('App renders without crashing', (WidgetTester tester) async {
    // Pump the app and let it render one frame.
    await tester.pumpWidget(const HeadphonesApp());
    // The app bar title should be visible.
    expect(find.text('Headphones'), findsOneWidget);
  });
}
