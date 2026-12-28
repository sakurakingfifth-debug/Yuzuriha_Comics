import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:haka_comic/views/settings/app_icon.dart';

import '../../helpers/miuix_test_host.dart';

Widget _host() {
  return miuixTestApp(
    home: MiuixScaffold(
      content: (padding) => Padding(
        padding: padding,
        child: const Center(child: AppIcon()),
      ),
    ),
  );
}

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  const channel = MethodChannel('flutter_dynamic_icon');
  final calls = <MethodCall>[];

  setUp(() {
    calls.clear();
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (call) async {
          calls.add(call);
          switch (call.method) {
            case 'mGetAlternateIconName':
              return null;
            case 'mSupportsAlternateIcons':
              return true;
            case 'mSetAlternateIconName':
              return null;
          }
          return null;
        });
  });

  tearDown(() {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, null);
  });

  testWidgets('app icon selector opens the anchored Miuix dropdown', (
    tester,
  ) async {
    await tester.pumpWidget(_host());
    await tester.pump();

    await tester.tap(find.text('应用图标'));
    await tester.pumpAndSettle();

    // The row's selected value plus the dropdown's selected item.
    expect(find.text('经典'), findsNWidgets(2));
    expect(find.text('现代'), findsOneWidget);
    expect(find.text('选择应用图标'), findsNothing);
    expect(find.byType(MiuixOverlayDropdownPopup), findsOneWidget);
  });

  testWidgets('selecting an icon passes the Android alias to the plugin', (
    tester,
  ) async {
    await tester.pumpWidget(_host());
    await tester.pump();

    await tester.tap(find.text('应用图标'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('现代'));
    await tester.pumpAndSettle();

    final setIconCall = calls.singleWhere(
      (call) => call.method == 'mSetAlternateIconName',
    );
    expect(setIconCall.arguments, containsPair('iconName', 'IconModern'));
  });
}
