import 'package:flutter/widgets.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/network/utils.dart';
import 'package:haka_comic/views/settings/widgets/menu_list_tile.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';

class ChangeImageQuality extends StatefulWidget {
  const ChangeImageQuality({super.key});

  @override
  State<ChangeImageQuality> createState() => _ChangeImageQualityState();
}

class _ChangeImageQualityState extends State<ChangeImageQuality> {
  ImageQuality _imageQuality = AppConf().imageQuality;

  @override
  Widget build(BuildContext context) {
    return MenuListTile.withValue(
      icon: Icons.image_outlined,
      title: '图片质量',
      value: _imageQuality.displayName,
      items: ImageQuality.values
          .map(
            (imageQuality) => MiuixMenuOption<ImageQuality>(
              value: imageQuality,
              label: imageQuality.displayName,
            ),
          )
          .toList(),
      onSelected: (value) => setState(() {
        _imageQuality = value;
        AppConf().imageQuality = value;
      }),
    );
  }
}
