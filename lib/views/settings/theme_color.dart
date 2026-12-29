import 'package:flutter/widgets.dart';
import 'package:haka_comic/providers/theme_color_provider.dart';
import 'package:haka_comic/views/settings/widgets/menu_list_tile.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';

class ThemeColor extends StatelessWidget {
  const ThemeColor({super.key});

  @override
  Widget build(BuildContext context) {
    final themeColor = context.themeColorSelector((p) => p.themeColor);
    return MenuListTile<ThemeColorOption>.withValue(
      title: '主题颜色',
      value: themeColor.title,
      items: [
        for (final option in ThemeColorOption.values)
          MiuixMenuOption<ThemeColorOption>(value: option, label: option.title),
      ],
      onSelected: (option) => context.themeColorReader.themeColor = option,
    );
  }
}
