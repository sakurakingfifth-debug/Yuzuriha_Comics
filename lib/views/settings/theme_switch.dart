import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/providers/theme_mode_provider.dart';
import 'package:haka_comic/utils/extension.dart';

/// Miuix segmented selector for the app's light/dark/system theme mode.
class ThemeSwitch extends StatelessWidget {
  const ThemeSwitch({super.key});

  @override
  Widget build(BuildContext context) {
    final themeMode = context.themeModeSelector((p) => p.themeMode);
    final currentIndex = switch (themeMode) {
      ThemeModeOption.system => 0,
      ThemeModeOption.light => 1,
      ThemeModeOption.dark => 2,
    };
    final colors = context.miuixColors;
    return MiuixTabRow(
      tabs: ThemeModeOption.values.map((x) => x.title).toList(growable: false),
      selectedTabIndex: currentIndex,
      onTabSelected: (index) {
        context.themeModeReader.themeMode = ThemeModeOption.values[index];
      },
      colors: MiuixTabRowColors(
        backgroundColor: colors.secondaryContainer,
        contentColor: colors.onSurfaceVariantSummary,
        selectedBackgroundColor: colors.surface,
        selectedContentColor: colors.onBackground,
      ),
    );
  }
}
