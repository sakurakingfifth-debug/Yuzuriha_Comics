import 'package:flutter/widgets.dart';
import 'package:haka_comic/views/settings/widgets/menu_list_tile.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:dynamic_app_icon_flutter_plus/dynamic_app_icon_flutter_plus.dart';

class AppIcon extends StatefulWidget {
  const AppIcon({super.key});

  @override
  State<AppIcon> createState() => _AppIconState();
}

class _AppIconState extends State<AppIcon> {
  static const _modernIconName = 'IconModern';

  String? _icon;

  @override
  void initState() {
    super.initState();
    DynamicAppIconFlutterPlus.getAlternateIconName().then((currentIcon) {
      if (mounted) {
        setState(() => _icon = currentIcon);
      }
    });
  }

  Future<void> _select(String? name) async {
    if (name == _icon) return;
    await DynamicAppIconFlutterPlus.setAlternateIconName(name);
    if (mounted) {
      setState(() => _icon = name);
    }
  }

  @override
  Widget build(BuildContext context) {
    return MenuListTile<String?>.withValue(
      title: '应用图标',
      value: _icon == null ? '经典' : '现代',
      items: const [
        MiuixMenuOption<String?>(value: null, label: '经典'),
        MiuixMenuOption<String?>(value: _modernIconName, label: '现代'),
      ],
      onSelected: (name) {
        _select(name);
      },
    );
  }
}
