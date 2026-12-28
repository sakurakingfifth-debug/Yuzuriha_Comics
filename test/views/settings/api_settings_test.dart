import 'dart:async';
import 'dart:io';

import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/network/utils.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/shared_preferences_util.dart';
import 'package:haka_comic/views/settings/api_settings.dart';
import 'package:haka_comic/views/settings/widgets/block.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:shared_preferences/shared_preferences.dart';
// ignore: depend_on_referenced_packages
import 'package:shared_preferences_platform_interface/in_memory_shared_preferences_async.dart';
// ignore: depend_on_referenced_packages
import 'package:shared_preferences_platform_interface/shared_preferences_async_platform_interface.dart';

import '../../helpers/miuix_test_host.dart';

const _timeoutColor = Color(0xFFC62828);

void main() {
  setUp(() async {
    TestWidgetsFlutterBinding.ensureInitialized();
    SharedPreferences.resetStatic();
    SharedPreferences.setMockInitialValues({'api': Api.go2778.name});
    SharedPreferencesAsyncPlatform.instance =
        InMemorySharedPreferencesAsync.withData({'api': Api.go2778.name});
    SharedPreferencesUtil.prefsWithCache =
        await SharedPreferencesWithCache.create(
          cacheOptions: const SharedPreferencesWithCacheOptions(),
        );
    AppConf().api = Api.go2778;
  });

  testWidgets('API settings use settings-style list and show selected API', (
    tester,
  ) async {
    await tester.pumpWidget(miuixTestApp(home: const ApiSettings()));

    // Flutter 测试环境默认返回 HTTP 400，也应正常显示延迟。
    await tester.pump();
    expect(
      find.textContaining(RegExp(r'^\d+ ms$')),
      findsNWidgets(Api.values.length),
    );
    expect(find.byType(Block), findsNWidgets(2));
    expect(find.text('直连'), findsOneWidget);
    expect(find.text('CDN分流'), findsOneWidget);
    expect(find.byType(MiuixRadioButtonPreference), findsNothing);
    expect(find.byType(MiuixBasicComponent), findsNWidgets(Api.values.length));
    expect(find.byIcon(Icons.check_circle), findsOneWidget);

    expect(_apiTile(Api.go2778), findsOneWidget);
    expect(_apiTile(Api.picacomic), findsOneWidget);
    _expectSelected(tester, Api.go2778);
    _expectUnselected(tester, Api.picacomic);

    await tester.tap(_apiTile(Api.picacomic));
    await tester.pump();

    expect(AppConf().api, Api.picacomic);
    _expectSelected(tester, Api.picacomic);
    _expectUnselected(tester, Api.go2778);
  });

  testWidgets('API groups reflow on resize and preserve selection', (
    tester,
  ) async {
    tester.view.devicePixelRatio = 1;
    tester.view.physicalSize = const Size(390, 844);
    addTearDown(tester.view.resetDevicePixelRatio);
    addTearDown(tester.view.resetPhysicalSize);

    await tester.pumpWidget(miuixTestApp(home: const ApiSettings()));
    await tester.pump();

    final proxies = Api.values.where((api) => api.type == .proxy);
    void checkColumns(int count) {
      final positions = proxies.map((api) => tester.getTopLeft(_apiTile(api)));
      expect(positions.map((p) => p.dx).toSet(), hasLength(count));
      expect(
        positions.map((p) => p.dy).toSet(),
        hasLength((proxies.length / count).ceil()),
      );
      expect(
        find.textContaining(RegExp(r'^\d+ ms$')),
        findsNWidgets(Api.values.length),
      );
      expect(tester.takeException(), isNull);
    }

    checkColumns(1);
    await tester.tap(_apiTile(proxies.first));
    await tester.pump();
    _expectSelected(tester, proxies.first);
    _expectUnselected(tester, Api.go2778);

    tester.view.physicalSize = const Size(800, 600);
    await tester.pump();
    checkColumns(2);

    tester.view.physicalSize = const Size(1920, 1080);
    await tester.pump();
    checkColumns(3);
    final direct = tester.getRect(_apiTile(Api.picacomic));
    expect(direct.center.dx, 960);
    expect(direct.width, 1080);
    _expectSelected(tester, proxies.first);

    await tester.tap(_apiTile(proxies.last));
    await tester.pump();
    expect(AppConf().api, proxies.last);
    _expectSelected(tester, proxies.last);
    _expectUnselected(tester, proxies.first);
  });

  testWidgets('limits probes to four and reports timeouts', (tester) async {
    final previous = HttpOverrides.current;
    final overrides = _StalledOverrides();
    HttpOverrides.global = overrides;
    addTearDown(() => HttpOverrides.global = previous);

    await tester.pumpWidget(miuixTestApp(home: const ApiSettings()));
    expect(find.byType(MiuixCircularProgressIndicator), findsOneWidget);
    expect(overrides.urls, hasLength(4));
    await tester.pump();
    final ripples = find.descendant(
      of: find.byType(MiuixBasicComponent),
      matching: find.byType(RepeatingAnimationBuilder<double>),
    );
    expect(ripples, findsNWidgets(4));
    final cloud = find.byIcon(Icons.cloud_queue_outlined).first;
    final center = tester.getCenter(cloud);
    final ring = find.descendant(
      of: ripples.first,
      matching: find.byType(Transform),
    );
    double scale() => tester.widget<Transform>(ring).transform.entry(0, 0);
    final initialScale = scale();
    await tester.pump(const Duration(milliseconds: 300));
    expect(scale(), greaterThan(initialScale));
    expect(tester.getCenter(cloud), center);
    await tester.pump(const Duration(milliseconds: 4700));
    expect(ripples, findsNWidgets(Api.values.length - 4));
    expect(find.text('超时'), findsNWidgets(4));
    expect(
      tester.widget<Text>(find.text('超时').first).style?.color,
      _timeoutColor,
    );
    expect(
      tester
          .widget<MiuixBasicComponent>(
            find.widgetWithText(MiuixBasicComponent, '超时').first,
          )
          .summaryColor
          ?.resolve(true),
      _timeoutColor,
    );
    expect(overrides.urls, unorderedEquals(Api.values.map((api) => api.host)));
    await tester.pump(const Duration(seconds: 5));
    expect(find.text('超时'), findsNWidgets(Api.values.length));
    expect(ripples, findsNothing);
    expect(find.byIcon(Icons.bolt_rounded), findsOneWidget);

    overrides.urls.clear();
    await tester.tap(find.byIcon(Icons.bolt_rounded));
    await tester.pump();
    expect(find.byIcon(Icons.bolt_rounded), findsNothing);
    expect(find.byType(MiuixCircularProgressIndicator), findsOneWidget);
    expect(find.text('测速中…'), findsNWidgets(Api.values.length));
    expect(overrides.urls, hasLength(4));
    expect(ripples, findsNWidgets(4));
    await tester.pump(const Duration(seconds: 10));
    expect(ripples, findsNothing);
    expect(overrides.urls, unorderedEquals(Api.values.map((api) => api.host)));
    expect(find.byIcon(Icons.bolt_rounded), findsOneWidget);
    expect(find.byType(MiuixCircularProgressIndicator), findsNothing);
  });
}

Finder _apiTile(Api api) {
  return find.widgetWithText(MiuixBasicComponent, api.title);
}

void _expectSelected(WidgetTester tester, Api api) {
  final tile = _apiTile(api);
  expect(tile, findsOneWidget);
  final colors = tester.element(tile).miuixColors;
  final component = tester.widget<MiuixBasicComponent>(tile);
  expect(component.titleColor?.resolve(true), colors.primary);
  final check = find.descendant(
    of: tile,
    matching: find.byIcon(Icons.check_circle),
  );
  expect(check, findsOneWidget);
  expect(tester.widget<Icon>(check).color, colors.primary);
  expect(
    find.descendant(
      of: tile,
      matching: find.byIcon(Icons.radio_button_unchecked),
    ),
    findsNothing,
  );
}

void _expectUnselected(WidgetTester tester, Api api) {
  final tile = _apiTile(api);
  expect(tile, findsOneWidget);
  final colors = tester.element(tile).miuixColors;
  final component = tester.widget<MiuixBasicComponent>(tile);
  expect(component.titleColor?.resolve(true), colors.onBackground);
  expect(
    find.descendant(of: tile, matching: find.byIcon(Icons.check_circle)),
    findsNothing,
  );
  final unselectedIcon = find.descendant(
    of: tile,
    matching: find.byIcon(Icons.radio_button_unchecked),
  );
  expect(unselectedIcon, findsOneWidget);
  expect(
    tester.widget<Icon>(unselectedIcon).color,
    colors.onSurfaceVariantSummary,
  );
}

class _StalledOverrides extends HttpOverrides {
  final urls = <String>[];

  @override
  HttpClient createHttpClient(SecurityContext? context) => _StalledClient(urls);
}

class _StalledClient extends Fake implements HttpClient {
  _StalledClient(this.urls);

  final List<String> urls;

  @override
  Future<HttpClientRequest> getUrl(Uri url) {
    urls.add(url.toString());
    return Completer<HttpClientRequest>().future;
  }

  @override
  void close({bool force = false}) {}
}
