// ignore_for_file: deprecated_member_use
import 'dart:async';

// flutter_miuix builds on the SDK's legacy Material primitives (for example
// MiuixTextField uses flutter/material.dart's TextField). Keep an importer
// prefix so the legacy Material ancestor can coexist with material_ui.
import 'package:flutter/material.dart' as legacy;
import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_transitions/go_transitions.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/config/setup_config.dart';
import 'package:haka_comic/database/images_helper.dart';
import 'package:haka_comic/providers/block_provider.dart';
import 'package:haka_comic/providers/search_provider.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/providers/theme_color_provider.dart';
import 'package:haka_comic/providers/theme_mode_provider.dart';
import 'package:haka_comic/providers/user_provider.dart';
import 'package:haka_comic/router/app_router.dart';
import 'package:haka_comic/startup_prepare.dart';
import 'package:haka_comic/ui/haka_miuix_theme.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/common.dart' show isDesktop, isMacOS;
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/about/about.dart';
import 'package:haka_comic/widgets/global_mouse_back_listener.dart';
import 'package:nativeapi/nativeapi.dart' as native;
import 'package:provider/provider.dart';
import 'package:window_manager/window_manager.dart';
import 'package:local_auth/local_auth.dart';
import 'package:haka_comic/utils/log.dart';

void main(List<String> args) {
  runZonedGuarded(
    () async {
      WidgetsFlutterBinding.ensureInitialized();
      await StartupPrepare.prepare();
      final desktopWindow = prepareDesktopWindow();
      if (desktopWindow != null) {
        WidgetsBinding.instance.addPostFrameCallback((_) {
          desktopWindow.show();
          desktopWindow.focus();
        });
      }
      runApp(
        MultiProvider(
          providers: [
            ChangeNotifierProvider(create: (_) => ThemeModeProvider()),
            ChangeNotifierProvider(create: (_) => ThemeColorProvider()),
            ChangeNotifierProvider(create: (_) => SearchProvider()),
            ChangeNotifierProvider(create: (_) => UserProvider()),
            ChangeNotifierProvider(create: (_) => BlockProvider(), lazy: false),
          ],
          child: App(desktopWindow: desktopWindow),
        ),
      );
    },
    (Object error, StackTrace stackTrace) {
      Log.f('runZonedGuarded', error: error, stackTrace: stackTrace);
    },
  );
}

class App extends StatefulWidget {
  const App({super.key, this.desktopWindow});

  final Window? desktopWindow;

  @override
  State<App> createState() => _AppState();
}

class _AppState extends State<App> with RequestMixin {
  late final _desktopWindow = widget.desktopWindow;
  ListenerId? _windowListenerId;
  native.Brightness? _titleBarBrightness;

  late final _handler = checkIsUpdated.useRequest(
    manual: !AppConf().checkUpdate,
    onSuccess: (v) async {
      if (v && mounted) {
        await Future.delayed(const Duration(milliseconds: 1500));
        showUpdateDialog();
      }
    },
    onError: (error) {
      Log.e('checkIsUpdated', error: error);
    },
  );

  bool isAuthorized = false;
  bool isVerifying = false;

  void auth() async {
    setState(() => isVerifying = true);
    final auth = LocalAuthentication();
    final canCheckBiometrics = await auth.canCheckBiometrics;
    if (!canCheckBiometrics && !await auth.isDeviceSupported()) {
      setState(() => isAuthorized = true);
      return;
    }
    try {
      final didAuthenticate = await auth.authenticate(
        localizedReason: 'Please authenticate to access the app',
      );
      setState(() {
        isAuthorized = didAuthenticate;
        isVerifying = false;
      });
    } catch (e, st) {
      Log.w('LocalAuthentication', error: e, stackTrace: st);
      setState(() {
        isAuthorized = false;
        isVerifying = false;
      });
    }
  }

  @override
  initState() {
    super.initState();
    SystemChrome.setEnabledSystemUIMode(SystemUiMode.edgeToEdge);

    // 清理图片宽高缓存
    ImagesHelper().trim();

    final window = _desktopWindow;
    if (window != null) {
      _windowListenerId = window.addListener(
        (event) => _onWindowEvent(window, event),
      );
    }

    if (AppConf().needAuth) {
      WidgetsBinding.instance.addPostFrameCallback((_) {
        auth();
      });
    }
  }

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    if (!isDesktop) return;

    final mode = context.watch<ThemeModeProvider>().themeMode;
    final brightness = switch (mode) {
      ThemeModeOption.light => native.Brightness.light,
      ThemeModeOption.dark => native.Brightness.dark,
      // Clear AppKit's appearance override so it follows macOS changes.
      ThemeModeOption.system when isMacOS => native.Brightness.system,
      ThemeModeOption.system =>
        MediaQuery.platformBrightnessOf(context) == Brightness.dark
            ? native.Brightness.dark
            : native.Brightness.light,
    };
    if (_titleBarBrightness != brightness) {
      _titleBarBrightness = brightness;
      native.Application.instance.setBrightness(brightness);
    }
  }

  @override
  void dispose() {
    final listenerId = _windowListenerId;
    if (listenerId != null) {
      _desktopWindow?.removeListener(listenerId);
    }
    super.dispose();
  }

  void _onWindowEvent(Window window, WindowEvent event) {
    switch (event) {
      case WindowFocusedEvent():
        setState(() {});
      case WindowMovedEvent() ||
          WindowResizedEvent() ||
          WindowMaximizedEvent() ||
          WindowRestoredEvent() ||
          WindowEnteredFullScreenEvent() ||
          WindowExitedFullScreenEvent():
        _saveWindowState(window);
      default:
        break;
    }
  }

  void _saveWindowState(Window window) {
    final conf = AppConf();
    final isFullScreen = window.isFullScreen;
    conf.windowFullscreen = isFullScreen;

    if (!isFullScreen) {
      final bounds = window.bounds.toRect();
      conf.windowX = bounds.left;
      conf.windowY = bounds.top;
      conf.windowWidth = bounds.width;
      conf.windowHeight = bounds.height;
    }
  }

  static const _pageTransitions = PageTransitionsTheme(
    builders: {
      TargetPlatform.windows: GoTransitions.fade,
      TargetPlatform.android: PredictiveBackPageTransitionsBuilder(
        allowSnapshotting: false,
      ),
      TargetPlatform.iOS: GoTransitions.cupertino,
      TargetPlatform.macOS: GoTransitions.fade,
      TargetPlatform.linux: GoTransitions.fade,
    },
  );

  @override
  Widget build(BuildContext context) {
    final themeMode = context.themeModeSelector((p) => p.themeMode);
    final themeColor = context.themeColorSelector((p) => p.themeColor);
    return MaterialApp.router(
      title: 'Yuzuriha  Comics',
      routerConfig: appRouter,
      theme: hakaThemeFromMiuix(
        MiuixThemeData.light(),
        pageTransitionsTheme: _pageTransitions,
      ),
      darkTheme: hakaThemeFromMiuix(
        MiuixThemeData.dark(),
        pageTransitionsTheme: _pageTransitions,
      ),
      themeMode: themeMode.mode,
      debugShowCheckedModeBanner: false,
      builder: (context, child) {
        final canUseGlobalBack = !AppConf().needAuth || isAuthorized;
        return HakaMiuixThemeHost(
          themeMode: themeMode,
          themeColor: themeColor,
          pageTransitionsTheme: _pageTransitions,
          // MiuixTextField / tooltips use the SDK's legacy Material primitives.
          // The compatibility bridge provides their legacy Theme; a transparent
          // legacy Material ancestor satisfies debugCheckHasMaterial without
          // drawing a Material surface anywhere in the UI.
          child: MaterialUiCompatibilityBridge(
            child: legacy.Material(
              type: legacy.MaterialType.transparency,
              child: GlobalMouseBackListener(
                navigatorKey: navigatorKey,
                enabled: canUseGlobalBack,
                child: Stack(
                  children: [
                    Positioned.fill(child: _SystemUiProvider(child!)),
                    if (AppConf().needAuth && !isAuthorized)
                      Positioned.fill(
                        child: ColoredBox(
                          color: context.miuixColors.surface,
                          child: Center(
                            child: Column(
                              mainAxisSize: MainAxisSize.min,
                              spacing: 20,
                              children: [
                                MiuixText(
                                  '需要进行身份验证以访问应用程序',
                                  textAlign: TextAlign.center,
                                  style: context.miuixText.title4.copyWith(
                                    fontWeight: FontWeight.w600,
                                  ),
                                ),
                                MiuixPrimaryButton(
                                  expanded: false,
                                  isLoading: isVerifying,
                                  onPressed: auth,
                                  child: const Text('验证'),
                                ),
                              ],
                            ),
                          ),
                        ),
                      ),
                  ],
                ),
              ),
            ),
          ),
        );
      },
    );
  }

  @override
  List<RequestHandler> registerHandler() => [_handler];
}

class _SystemUiProvider extends StatelessWidget {
  const _SystemUiProvider(this.child);

  final Widget child;

  @override
  Widget build(BuildContext context) {
    var brightness = Theme.brightnessOf(context);
    SystemUiOverlayStyle systemUiStyle;
    if (brightness == Brightness.light) {
      systemUiStyle = SystemUiOverlayStyle.dark.copyWith(
        statusBarColor: Colors.transparent,
        systemNavigationBarColor: Colors.transparent,
        systemNavigationBarIconBrightness: Brightness.dark,
      );
    } else {
      systemUiStyle = SystemUiOverlayStyle.light.copyWith(
        statusBarColor: Colors.transparent,
        systemNavigationBarColor: Colors.transparent,
        systemNavigationBarIconBrightness: Brightness.light,
      );
    }
    return AnnotatedRegion<SystemUiOverlayStyle>(
      value: systemUiStyle,
      child: child,
    );
  }
}
