import 'package:flutter/widgets.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:provider/provider.dart';

enum ThemeColorOption {
  system(Color(0xFF3482FF), 'System'),
  red(Color(0xFFFF3B30), 'Red'),
  pink(Color(0xFFE91E63), 'Pink'),
  green(Color(0xFF36D167), 'Green'),
  blue(Color(0xFF3482FF), 'Blue'),
  yellow(Color(0xFFFFB21D), 'Yellow'),
  orange(Color(0xFFFF5722), 'Orange'),
  purple(Color(0xFF7C4DFF), 'Purple');

  final Color color;
  final String title;
  const ThemeColorOption(this.color, this.title);

  static ThemeColorOption fromTitle(String title) {
    return ThemeColorOption.values.firstWhere(
      (x) => x.title == title,
      orElse: () => ThemeColorOption.system,
    );
  }
}

extension BuildContextThemeColorExt on BuildContext {
  ThemeColorProvider get themeColorReader => read<ThemeColorProvider>();
  ThemeColorProvider get themeColorWatcher => watch<ThemeColorProvider>();
  T themeColorSelector<T>(T Function(ThemeColorProvider) s) =>
      select<ThemeColorProvider, T>(s);
}

class ThemeColorProvider extends ChangeNotifier {
  ThemeColorOption _themeColor = ThemeColorOption.fromTitle(
    AppConf().primaryColor,
  );

  ThemeColorOption get themeColor => _themeColor;

  set themeColor(ThemeColorOption value) {
    _themeColor = value;
    AppConf().primaryColor = value.title;
    notifyListeners();
  }
}
