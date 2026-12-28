import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/shared_preferences_util.dart';
import 'package:haka_comic/views/settings/visible_categories.dart';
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
      'visibleCategories': ['排行榜'],
    });
    SharedPreferencesAsyncPlatform.instance =
        InMemorySharedPreferencesAsync.withData({
          'visibleCategories': ['排行榜'],
        });
    SharedPreferencesUtil.prefsWithCache =
        await SharedPreferencesWithCache.create(
          cacheOptions: const SharedPreferencesWithCacheOptions(),
        );
    AppConf().visibleCategories = ['排行榜'];
  });

  testWidgets('visible categories use a responsive grid of tappable tiles', (
    tester,
  ) async {
    await tester.pumpWidget(miuixTestApp(home: const VisibleCategories()));
    // MiuixScaffold reports its content padding after the first layout pass.
    await tester.pumpAndSettle();

    expect(find.byType(GridView), findsOneWidget);
    expect(find.byType(MiuixSwitchPreference), findsNothing);
    final selectedTile = find.widgetWithText(MiuixCard, '排行榜');
    expect(selectedTile, findsOneWidget);
    expect(tester.widget<MiuixCard>(selectedTile).onPressed, isNotNull);

    await tester.tap(selectedTile);
    await tester.pump();

    expect(AppConf().visibleCategories, isNot(contains('排行榜')));
    expect(
      tester.widget<MiuixCard>(selectedTile).colors?.color,
      tester.element(selectedTile).miuixColors.surfaceContainerHigh,
    );

    final anotherTile = find.widgetWithText(MiuixCard, '全彩');
    expect(anotherTile, findsOneWidget);

    await tester.tap(anotherTile);
    await tester.pump();

    expect(AppConf().visibleCategories, contains('全彩'));
    expect(
      tester.widget<MiuixCard>(anotherTile).colors?.color,
      tester.element(anotherTile).miuixColors.tertiaryContainer,
    );
  });
}
