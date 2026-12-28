import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/views/settings/settings_page_scaffold.dart';

class Auth extends StatefulWidget {
  const Auth({super.key});

  @override
  State<Auth> createState() => _AuthState();
}

class _AuthState extends State<Auth> {
  bool _needAuth = AppConf().needAuth;

  @override
  Widget build(BuildContext context) {
    return MiuixSwitchPreference(
      title: '身份验证',
      summary: '开启后需要验证才能访问应用',
      value: _needAuth,
      startAction: const SettingsIconBadge(Icons.security_outlined),
      insideMargin: const EdgeInsets.symmetric(horizontal: 16, vertical: 13),
      onChanged: (value) {
        setState(() {
          _needAuth = value;
          AppConf().needAuth = value;
        });
      },
    );
  }
}
