import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:path_provider/path_provider.dart';
import 'package:yaml/yaml.dart';

// 全局导航键
final GlobalKey<NavigatorState> navigatorKey = GlobalKey<NavigatorState>();

class SetupConf {
  static late String dataPath;
  static late String appVersion;

  /// Display version without Flutter's `+build` suffix, e.g. `1.2.21+3` → `1.2.21`.
  static String get appVersionName => appVersion.split('+').first;

  static Future<void> initialize() async {
    await initPath();
    final manifest = loadYaml(await rootBundle.loadString('pubspec.yaml'));
    appVersion = manifest['version'] as String;
  }

  static Future<void> initPath() async {
    final dir = await getApplicationSupportDirectory();
    dataPath = dir.path;
  }
}
