import 'package:flutter/widgets.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/views/settings/widgets/menu_list_tile.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';

enum ComicBlockMode {
  simple('简洁'),
  detailed('详细');

  final String displayName;

  const ComicBlockMode(this.displayName);

  static ComicBlockMode fromDisplayName(String? displayName) {
    return ComicBlockMode.values.firstWhere(
      (mode) => mode.displayName == displayName,
      orElse: () => detailed,
    );
  }
}

class BrowseMode extends StatefulWidget {
  const BrowseMode({super.key});

  @override
  State<BrowseMode> createState() => _BrowseModeState();
}

class _BrowseModeState extends State<BrowseMode> {
  ComicBlockMode _mode = AppConf().comicBlockMode;

  @override
  Widget build(BuildContext context) {
    return MenuListTile.withValue(
      icon: Icons.view_day_outlined,
      title: '漫画块',
      value: _mode.displayName,
      subtitle: const Text('选择列表中漫画块的显示模式'),
      items: ComicBlockMode.values
          .map(
            (mode) => MiuixMenuOption<ComicBlockMode>(
              value: mode,
              label: mode.displayName,
            ),
          )
          .toList(),
      onSelected: (value) {
        setState(() {
          _mode = value;
          AppConf().comicBlockMode = value;
        });
      },
    );
  }
}
