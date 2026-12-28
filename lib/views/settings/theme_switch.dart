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
    // A rounded contour track keeps the selector visually inside the sheet:
    // the plain TabRow paints a square, full-bleed background that merges a
    // white selected chip into the white sheet and reads as clipped.
    return MiuixTabRowWithContour(
      tabs: ThemeModeOption.values.map((x) => x.title).toList(growable: false),
      selectedTabIndex: currentIndex,
      onTabSelected: (index) {
        context.themeModeReader.themeMode = ThemeModeOption.values[index];
      },
      height: 46,
      cornerRadius: 12,
      itemSpacing: 4,
      minWidth: 76,
      maxWidth: 100,
      colors: MiuixTabRowColors(
        backgroundColor: colors.surfaceContainerHigh,
        contentColor: colors.onSurfaceVariantSummary,
        selectedBackgroundColor: colors.surface,
        selectedContentColor: colors.onBackground,
      ),
    );
  }
}
