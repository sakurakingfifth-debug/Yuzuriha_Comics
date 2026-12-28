import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/views/settings/settings_page_scaffold.dart';

class ComicBlockScale extends StatefulWidget {
  const ComicBlockScale({super.key});

  @override
  State<ComicBlockScale> createState() => _ComicBlockScaleState();
}

class _ComicBlockScaleState extends State<ComicBlockScale> {
  double _scale = AppConf().scale;

  @override
  Widget build(BuildContext context) {
    return MiuixSliderPreference(
      title: '简洁漫画块大小',
      value: _scale * 10,
      min: 5,
      max: 20,
      steps: 15,
      valueText: '$_scale',
      startAction: const SettingsIconBadge(Icons.grid_3x3_outlined),
      insideMargin: const EdgeInsets.symmetric(horizontal: 16, vertical: 13),
      onValueChange: (double value) {
        setState(() {
          _scale = value / 10;
          AppConf().scale = value / 10;
        });
      },
    );
  }
}
