import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/config/app_config.dart';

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
      insideMargin: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
      onValueChange: (double value) {
        setState(() {
          _scale = value / 10;
          AppConf().scale = value / 10;
        });
      },
    );
  }
}
