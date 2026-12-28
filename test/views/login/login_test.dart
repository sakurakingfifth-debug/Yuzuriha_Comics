import 'dart:async';

import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/shared_preferences_util.dart';
import 'package:haka_comic/views/login/login.dart';
import 'package:haka_comic/views/login/register.dart';
import 'package:haka_comic/widgets/button.dart' as app_button;
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:material_ui/material_ui.dart';
import 'package:shared_preferences/shared_preferences.dart';
// ignore: depend_on_referenced_packages
import 'package:shared_preferences_platform_interface/in_memory_shared_preferences_async.dart';
// ignore: depend_on_referenced_packages
import 'package:shared_preferences_platform_interface/shared_preferences_async_platform_interface.dart';

import '../../helpers/miuix_test_host.dart';

void main() {
  setUp(() async {
    TestWidgetsFlutterBinding.ensureInitialized();
    _setPhoneSize();
    SharedPreferences.resetStatic();
    SharedPreferences.setMockInitialValues({});
    SharedPreferencesAsyncPlatform.instance =
        InMemorySharedPreferencesAsync.withData({});
    SharedPreferencesUtil.prefsWithCache =
        await SharedPreferencesWithCache.create(
          cacheOptions: const SharedPreferencesWithCacheOptions(),
        );
    await AppConf.initialize();
  });

  testWidgets('settings entries open from the top-right overflow menu', (
    tester,
  ) async {
    final semantics = tester.ensureSemantics();
    final router = _buildRouter();
    addTearDown(router.dispose);

    try {
      await _pumpRouter(tester, router);

      expect(find.text('线路切换'), findsNothing);
      expect(find.text('代理设置'), findsNothing);

      // 迁移后设置入口是顶栏 MiuixIconButton，通过 Semantics label 暴露“设置”。
      final settingsMenu = find.bySemanticsLabel('设置');
      expect(settingsMenu, findsOneWidget);
      expect(tester.getTopRight(settingsMenu).dx, greaterThan(360));
      expect(tester.getTopLeft(settingsMenu).dy, lessThan(80));

      await tester.tap(settingsMenu);
      await tester.pumpAndSettle();

      // 旧 MenuItemButton 弹出菜单已换成 Miuix ActionSheet。
      expect(find.text('线路切换'), findsOneWidget);
      expect(find.text('代理设置'), findsOneWidget);

      await tester.tap(find.text('线路切换'));
      await tester.pumpAndSettle();
      expect(find.text('API settings page'), findsOneWidget);

      router.go('/');
      await tester.pumpAndSettle();
      await tester.tap(settingsMenu);
      await tester.pumpAndSettle();
      await tester.tap(find.text('代理设置'));
      await tester.pumpAndSettle();
      expect(find.text('Proxy settings page'), findsOneWidget);
    } finally {
      // SemanticsHandle 必须在测试体返回前释放（addTearDown 会被框架判定为过晚）。
      semantics.dispose();
    }
  });

  testWidgets('一键注册成功后可复制凭据并回填登录表单', (tester) async {
    final pending = Completer<void>();
    final requests = <RegisterPayload>[];
    await _openRegister(tester, (payload) {
      requests.add(payload);
      return pending.future;
    });

    await tester.tap(find.text('一键注册'));
    await tester.pump();
    // 请求未完成前不弹凭据弹窗（新实现为 MiuixDialogCard）。
    expect(find.byType(MiuixDialogCard), findsNothing);
    // 加载中“注册”按钮（共享 Button.filled → MiuixButton）不可点击。
    final registerButton = find.widgetWithText(app_button.Button, '注册');
    expect(registerButton, findsOneWidget);
    expect(tester.widget<app_button.Button>(registerButton).onPressed, isNull);
    final payload = requests.single;
    final today = DateTime.now()
        .toIso8601String()
        .split('T')
        .first
        .replaceAll('-', '');
    expect(payload.name, matches(r'^[a-z0-9]{14}$'));
    expect(payload.password, matches('^[a-z0-9]{7}${today}p\$'));
    expect(payload.email, matches('^[a-z0-9]{7}${today}u\$'));
    expect(payload.gender, 'bot');
    expect(payload.birthday, '${DateTime.now().year - 18}-01-01');

    pending.complete();
    await tester.pumpAndSettle();
    final credentials = '用户名：${payload.email}\n密码：${payload.password}';
    final username = find.text('用户名：${payload.email}');
    final password = find.text('密码：${payload.password}');
    expect(
      tester.getTopLeft(password).dy - tester.getBottomLeft(username).dy,
      8,
    );
    expect(find.textContaining('截图保存'), findsOneWidget);

    String? copied;
    final messenger = tester.binding.defaultBinaryMessenger;
    messenger.setMockMethodCallHandler(SystemChannels.platform, (call) async {
      if (call.method == 'Clipboard.setData') copied = call.arguments['text'];
      return null;
    });
    await tester.tap(find.text('复制'));
    await tester.pump();
    expect(copied, credentials);
    messenger.setMockMethodCallHandler(SystemChannels.platform, null);

    await tester.tap(find.text('去登录'));
    await tester.pumpAndSettle();
    final fields = tester.widgetList<EditableText>(find.byType(EditableText));
    expect(fields.first.controller.text, payload.email);
    expect(fields.last.controller.text, payload.password);
    expect(fields.last.obscureText, isTrue);
    // 凭据回填后“登录”按钮恢复可点击。
    final loginButton = find.widgetWithText(app_button.Button, '登录');
    expect(loginButton, findsOneWidget);
    expect(tester.widget<app_button.Button>(loginButton).onPressed, isNotNull);
    await tester.pump(const Duration(seconds: 2));
  });

  testWidgets('一键注册失败后自动重新生成，成功后仅显示最后一次的凭据', (tester) async {
    final requests = <RegisterPayload>[];
    await _openRegister(tester, (payload) async {
      requests.add(payload);
      if (requests.length < 3) throw 'email is already exist';
    });
    // MiuixTextField 内部仍是 EditableText，首个输入框是昵称。
    await tester.enterText(find.byType(EditableText).first, '手动昵称');
    await tester.tap(find.text('一键注册'));
    await tester.pumpAndSettle();
    expect(requests, hasLength(1));
    expect(find.textContaining('自动重试'), findsOneWidget);
    expect(find.byType(MiuixDialogCard), findsNothing);
    expect(find.text('手动昵称'), findsOneWidget);

    await tester.pump(const Duration(seconds: 1));
    expect(requests, hasLength(2));
    await tester.pump(const Duration(seconds: 2));
    await tester.pumpAndSettle();
    expect(requests, hasLength(3));
    expect(requests.map((p) => p.email).toSet(), hasLength(3));
    expect(requests.map((p) => p.name).toSet(), hasLength(3));
    expect(requests.map((p) => p.password).toSet(), hasLength(3));
    expect(find.textContaining(requests.last.email), findsOneWidget);
    expect(find.textContaining(requests.last.password), findsOneWidget);
    await tester.pump(const Duration(minutes: 1));
    expect(requests, hasLength(3));
  });

  testWidgets('退出注册页后不再重试', (tester) async {
    final semantics = tester.ensureSemantics();
    var attempts = 0;
    try {
      await _openRegister(tester, (_) async {
        attempts++;
        throw '注册失败';
      });
      await tester.tap(find.text('一键注册'));
      await tester.pumpAndSettle();
      // 旧 pageBack 依赖 Material BackButton/tooltip；改为点击带“返回”语义的 Miuix 返回按钮。
      await tester.tap(find.bySemanticsLabel('返回'));
      await tester.pumpAndSettle();
      await tester.pump(const Duration(minutes: 1));
      expect(attempts, 1);
      expect(find.byType(Login), findsOneWidget);
    } finally {
      semantics.dispose();
    }
  });
}

Future<void> _openRegister(
  WidgetTester tester,
  Future<void> Function(RegisterPayload) onRegister,
) async {
  final router = _buildRouter(registerPage: Register(onRegister: onRegister));
  addTearDown(router.dispose);
  await _pumpRouter(tester, router);
  await tester.tap(find.text('注册'));
  await tester.pumpAndSettle();
}

/// Pumps the router with the same legacy-Material/Miuix bridge as `main.dart`,
/// so MiuixTextField and overlay widgets get their legacy ancestors.
Future<void> _pumpRouter(WidgetTester tester, GoRouter router) async {
  await tester.pumpWidget(
    MaterialApp.router(routerConfig: router, builder: miuixTestAppBuilder),
  );
}

GoRouter _buildRouter({Widget registerPage = const Register()}) {
  return GoRouter(
    routes: [
      GoRoute(path: '/', builder: (_, _) => const Login()),
      GoRoute(
        path: '/api_settings',
        builder: (_, _) => const Scaffold(body: Text('API settings page')),
      ),
      GoRoute(
        path: '/proxy_settings',
        builder: (_, _) => const Scaffold(body: Text('Proxy settings page')),
      ),
      GoRoute(path: '/register', builder: (_, _) => registerPage),
    ],
  );
}

void _setPhoneSize() {
  final binding = TestWidgetsFlutterBinding.instance;
  binding.platformDispatcher.views.single.physicalSize = const Size(400, 800);
  binding.platformDispatcher.views.single.devicePixelRatio = 1.0;
  addTearDown(() {
    binding.platformDispatcher.views.single.resetPhysicalSize();
    binding.platformDispatcher.views.single.resetDevicePixelRatio();
  });
}
