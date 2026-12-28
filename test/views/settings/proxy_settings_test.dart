import 'package:flutter_miuix/miuix.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:haka_comic/network/proxy_config.dart';
import 'package:haka_comic/network/proxy_controller.dart';
import 'package:haka_comic/views/settings/proxy_settings.dart';

import '../../helpers/miuix_test_host.dart';

void main() {
  testWidgets('enables SOCKS5 only after required fields are valid', (
    tester,
  ) async {
    final saved = <ProxyConfig>[];
    final applied = <ProxyConfig>[];
    final controller = ProxyController(
      loadProxy: () => ProxyConfig.direct,
      saveProxy: saved.add,
      applyProxy: applied.add,
    )..start();

    await tester.pumpWidget(
      miuixTestApp(home: ProxySettings(controller: controller)),
    );

    expect(find.text('保存'), findsNothing);

    final hostField = find.widgetWithText(MiuixTextField, '主机');
    final portField = find.widgetWithText(MiuixTextField, '端口');
    final switchTile = find.byType(MiuixSwitchPreference);
    expect(
      tester.getTopLeft(switchTile).dy,
      greaterThan(tester.getTopLeft(portField).dy),
    );
    expect(
      tester.getTopLeft(switchTile).dy,
      greaterThan(
        tester.getTopLeft(find.textContaining('SOCKS5 会让代理服务器解析目标域名')).dy,
      ),
    );

    expect(_switch(tester).enabled, isFalse);
    expect(tester.widget<MiuixSwitchPreference>(switchTile).enabled, isFalse);
    expect(
      tester.widget<MiuixSwitchPreference>(switchTile).onChanged,
      isNotNull,
    );

    await tester.enterText(hostField, '127.0.0.1');
    await tester.pumpAndSettle();
    expect(_switch(tester).enabled, isFalse);
    expect(tester.widget<MiuixSwitchPreference>(switchTile).enabled, isFalse);

    await tester.enterText(portField, '1080');
    await tester.enterText(find.widgetWithText(MiuixTextField, '用户名'), 'user');
    await tester.enterText(find.widgetWithText(MiuixTextField, '密码'), 'pass');
    await tester.pumpAndSettle();

    expect(_switch(tester).enabled, isTrue);
    expect(tester.widget<MiuixSwitchPreference>(switchTile).enabled, isTrue);
    expect(saved.last, _directWithSavedFields);

    await tester.tap(find.byType(MiuixSwitch));
    await tester.pumpAndSettle();

    expect(saved.last, _socks5WithSavedFields);
    expect(applied.last, saved.last);
    expect(_fieldIsEnabled(tester, '主机'), isFalse);
    expect(_fieldIsEnabled(tester, '端口'), isFalse);
    expect(_fieldIsEnabled(tester, '用户名'), isFalse);
    expect(_fieldIsEnabled(tester, '密码'), isFalse);

    await tester.tap(find.byType(MiuixSwitch));
    await tester.pumpAndSettle();

    expect(saved.last, _directWithSavedFields);
    expect(_fieldIsEnabled(tester, '主机'), isTrue);
    expect(_fieldIsEnabled(tester, '端口'), isTrue);
    expect(_fieldIsEnabled(tester, '用户名'), isTrue);
    expect(_fieldIsEnabled(tester, '密码'), isTrue);
  });

  testWidgets('keeps manual proxy fields when proxy is disabled', (
    tester,
  ) async {
    final controller = ProxyController(
      loadProxy: () => _directWithSavedFields,
      saveProxy: (_) {},
      applyProxy: (_) {},
    )..start();

    await tester.pumpWidget(
      miuixTestApp(home: ProxySettings(controller: controller)),
    );

    expect(
      tester
          .widget<MiuixTextField>(find.widgetWithText(MiuixTextField, '主机'))
          .controller
          ?.text,
      '127.0.0.1',
    );
    expect(
      tester
          .widget<MiuixTextField>(find.widgetWithText(MiuixTextField, '端口'))
          .controller
          ?.text,
      '1080',
    );
    expect(
      tester
          .widget<MiuixTextField>(find.widgetWithText(MiuixTextField, '用户名'))
          .controller
          ?.text,
      'user',
    );
    expect(
      tester
          .widget<MiuixTextField>(find.widgetWithText(MiuixTextField, '密码'))
          .controller
          ?.text,
      'pass',
    );
  });
}

const _directWithSavedFields = ProxyConfig.directWith(
  host: '127.0.0.1',
  port: 1080,
  username: 'user',
  password: 'pass',
);

const _socks5WithSavedFields = ProxyConfig.socks5(
  host: '127.0.0.1',
  port: 1080,
  username: 'user',
  password: 'pass',
);

MiuixSwitch _switch(WidgetTester tester) {
  return tester.widget<MiuixSwitch>(find.byType(MiuixSwitch));
}

bool _fieldIsEnabled(WidgetTester tester, String label) {
  return tester
      .widget<MiuixTextField>(find.widgetWithText(MiuixTextField, label))
      .enabled;
}
