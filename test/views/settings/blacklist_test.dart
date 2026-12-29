import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/shared_preferences_util.dart';
import 'package:haka_comic/views/settings/blacklist.dart';
import 'package:shared_preferences/shared_preferences.dart';
// ignore: depend_on_referenced_packages
import 'package:shared_preferences_platform_interface/in_memory_shared_preferences_async.dart';
// ignore: depend_on_referenced_packages
import 'package:shared_preferences_platform_interface/shared_preferences_async_platform_interface.dart';

import '../../helpers/miuix_test_host.dart';

void main() {
  setUp(() async {
    TestWidgetsFlutterBinding.ensureInitialized();
    SharedPreferences.resetStatic();
    SharedPreferences.setMockInitialValues({
      'blacklist': ['全彩'],
    });
    SharedPreferencesAsyncPlatform.instance =
        InMemorySharedPreferencesAsync.withData({
          'blacklist': ['全彩'],
        });
    SharedPreferencesUtil.prefsWithCache =
        await SharedPreferencesWithCache.create(
          cacheOptions: const SharedPreferencesWithCacheOptions(),
        );
    AppConf().blacklist = ['全彩'];
  });

  testWidgets('blacklist uses a responsive grid of tappable category tiles', (
    tester,
  ) async {
    await tester.pumpWidget(miuixTestApp(home: const Blacklist()));
    // MiuixScaffold reports its content padding after the first layout pass.
    await tester.pumpAndSettle();

    expect(find.byType(GridView), findsOneWidget);
    expect(find.byType(MiuixSwitchPreference), findsNothing);
    final selectedTile = find.widgetWithText(MiuixCard, '全彩');
    expect(selectedTile, findsOneWidget);
    expect(tester.widget<MiuixCard>(selectedTile).onPressed, isNotNull);

    await tester.tap(selectedTile);
    await tester.pump();

    expect(AppConf().blacklist, isNot(contains('全彩')));
    expect(
      tester.widget<MiuixCard>(selectedTile).colors?.color,
      tester.element(selectedTile).miuixColors.surfaceContainerHigh,
    );

    final anotherTile = find.widgetWithText(MiuixCard, '長篇');
    expect(anotherTile, findsOneWidget);

    await tester.tap(anotherTile);
    await tester.pump();

    expect(AppConf().blacklist, contains('長篇'));
    expect(
      tester.widget<MiuixCard>(anotherTile).colors?.color,
      tester.element(anotherTile).miuixColors.tertiaryContainer,
    );
  });
}
