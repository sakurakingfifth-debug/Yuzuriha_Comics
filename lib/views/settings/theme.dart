import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:haka_comic/providers/theme_mode_provider.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/settings/theme_icon.dart';
import 'package:haka_comic/views/settings/theme_switch.dart';
import 'package:haka_comic/views/settings/widgets/menu_list_tile.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';

class Theme extends StatelessWidget {
  const Theme({super.key});

  @override
  Widget build(BuildContext context) {
    final themeMode = context.themeModeSelector((p) => p.themeMode);
    return MenuListTile.withAction(
      icon: Icons.contrast_outlined,
      title: '主题模式',
      value: themeMode.title,
      onTap: () {
        showMiuixBottomSheet<void>(
          context: context,
          title: '选择主题模式',
          builder: (sheetContext) {
            final colors = sheetContext.miuixColors;
            return SingleChildScrollView(
              padding: const EdgeInsets.fromLTRB(24, 8, 24, 24),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  const ThemeIcon(),
                  const SizedBox(height: 12),
                  MiuixText(
                    '选择System，亮暗模式会随着系统模式的变化而变化',
                    textAlign: TextAlign.center,
                    style: sheetContext.miuixText.body2.copyWith(
                      color: colors.onSurfaceVariantSummary,
                    ),
                  ),
                  const SizedBox(height: 20),
                  const ThemeSwitch(),
                ],
              ),
            );
          },
        );
      },
    );
  }
}
