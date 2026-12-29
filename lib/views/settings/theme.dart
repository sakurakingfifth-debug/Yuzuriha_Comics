import 'package:flutter/widgets.dart';
import 'package:haka_comic/providers/theme_mode_provider.dart';
import 'package:haka_comic/views/settings/widgets/menu_list_tile.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';

class Theme extends StatelessWidget {
  const Theme({super.key});

  @override
  Widget build(BuildContext context) {
    final themeMode = context.themeModeSelector((p) => p.themeMode);
    return MenuListTile<ThemeModeOption>.withValue(
      title: '主题模式',
      value: themeMode.title,
      items: [
        for (final mode in ThemeModeOption.values)
          MiuixMenuOption<ThemeModeOption>(value: mode, label: mode.title),
      ],
      onSelected: (mode) => context.themeModeReader.themeMode = mode,
    );
  }
}
