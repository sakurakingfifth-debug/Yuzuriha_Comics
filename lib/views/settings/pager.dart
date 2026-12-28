import 'package:flutter/widgets.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/views/settings/widgets/menu_list_tile.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';

class Pager extends StatefulWidget {
  const Pager({super.key});

  @override
  State<Pager> createState() => _PagerState();
}

class _PagerState extends State<Pager> {
  bool _pagination = AppConf().pagination;
  final maps = {'分页': true, '连续': false};

  @override
  Widget build(BuildContext context) {
    return MenuListTile.withValue(
      icon: Icons.unfold_more_outlined,
      title: '分页模式',
      value: _pagination ? '分页' : '连续',
      subtitle: const Text('设置列表是无限滚动还是分页加载'),
      items: maps.entries
          .map(
            (entry) =>
                MiuixMenuOption<bool>(value: entry.value, label: entry.key),
          )
          .toList(),
      onSelected: (value) {
        setState(() {
          _pagination = value;
          AppConf().pagination = value;
        });
      },
    );
  }
}
