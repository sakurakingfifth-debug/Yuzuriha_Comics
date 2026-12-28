import 'dart:math';

import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;
import 'package:haka_comic/providers/theme_color_provider.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/settings/widgets/menu_list_tile.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';

class ThemeColor extends StatelessWidget {
  const ThemeColor({super.key});

  @override
  Widget build(BuildContext context) {
    final themeColor = context.themeColorSelector((p) => p.themeColor);
    return MenuListTile.withAction(
      title: '主题颜色',
      value: themeColor.title,
      icon: Icons.color_lens_outlined,
      onTap: () => _showColorSheet(context, themeColor),
    );
  }

  Future<void> _showColorSheet(
    BuildContext context,
    ThemeColorOption current,
  ) async {
    final reader = context.themeColorReader;
    final selectedTitle = await showMiuixBottomSheet<String>(
      context: context,
      title: '主题颜色',
      builder: (sheetContext) => _ThemeColorSheet(currentTitle: current.title),
    );
    if (selectedTitle != null) {
      reader.themeColor = ThemeColorOption.fromTitle(selectedTitle);
    }
  }
}

class _ThemeColorSheet extends StatelessWidget {
  const _ThemeColorSheet({required this.currentTitle});

  final String currentTitle;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final options = ThemeColorOption.values;
    return SingleChildScrollView(
      padding: const EdgeInsets.fromLTRB(12, 8, 12, 12),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          MiuixCard(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                for (var i = 0; i < options.length; i++) ...[
                  if (i > 0)
                    Padding(
                      padding: const EdgeInsets.only(left: 16),
                      child: MiuixHorizontalDivider(color: colors.dividerLine),
                    ),
                  MiuixBasicComponent(
                    title: options[i].title,
                    startAction: _ColorSwatch(option: options[i]),
                    endActions: [
                      if (options[i].title == currentTitle)
                        Icon(
                          Icons.check_rounded,
                          size: 20,
                          color: colors.primary,
                        ),
                    ],
                    insideMargin: const EdgeInsets.symmetric(
                      horizontal: 16,
                      vertical: 12,
                    ),
                    onClick: () => Navigator.of(context).pop(options[i].title),
                  ),
                ],
              ],
            ),
          ),
          const SizedBox(height: 10),
          MiuixButton(
            onPressed: () => Navigator.of(context).pop(),
            minWidth: double.infinity,
            insideMargin: const EdgeInsets.symmetric(vertical: 13),
            child: const Text('取消'),
          ),
        ],
      ),
    );
  }
}

class _ColorSwatch extends StatelessWidget {
  const _ColorSwatch({required this.option});

  final ThemeColorOption option;

  @override
  Widget build(BuildContext context) {
    const size = 22.0;
    if (option == ThemeColorOption.system) {
      final palette = ThemeColorOption.values
          .where((element) => element.title != 'System')
          .map((e) => e.color)
          .toList();
      return Container(
        width: size,
        height: size,
        decoration: BoxDecoration(
          gradient: SweepGradient(
            colors: palette,
            stops: _generateStops(palette.length),
            center: Alignment.center,
            startAngle: 0,
            endAngle: 2 * pi,
            tileMode: TileMode.clamp,
          ),
          shape: BoxShape.circle,
        ),
        child: const Center(
          child: Icon(Icons.settings, size: 13, color: Color(0xFFFFFFFF)),
        ),
      );
    }
    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(color: option.color, shape: BoxShape.circle),
    );
  }

  List<double> _generateStops(int count) {
    if (count <= 1) return const [0];
    final stops = <double>[];
    for (var i = 0; i < count; i++) {
      stops.add(i / (count - 1));
    }
    return stops;
  }
}
