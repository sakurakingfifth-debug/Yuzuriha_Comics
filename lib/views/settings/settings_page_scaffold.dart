import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:material_ui/material_ui.dart' show Icon, IconData, Icons;
import 'package:haka_comic/utils/extension.dart';

/// Back button shown in settings top bars when the route can be popped.
Widget? settingsBackButton(BuildContext context) {
  if (!Navigator.of(context).canPop()) return null;
  return Semantics(
    label: '返回',
    button: true,
    child: MiuixIconButton(
      onPressed: () => Navigator.of(context).maybePop(),
      child: const Icon(Icons.chevron_left_rounded, size: 26),
    ),
  );
}

/// The rounded icon badge used as a leading element in settings rows.
class SettingsIconBadge extends StatelessWidget {
  const SettingsIconBadge(this.icon, {super.key});

  final IconData icon;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return Container(
      width: 32,
      height: 32,
      alignment: Alignment.center,
      decoration: BoxDecoration(
        color: colors.tertiaryContainer,
        borderRadius: BorderRadius.circular(10),
      ),
      child: Icon(icon, size: 19, color: colors.onTertiaryContainer),
    );
  }
}

/// Shared Miuix scaffold for settings pages.
///
/// The [content] builder receives the inset computed by [MiuixScaffold]
/// (top bar height plus the system bars). Pages must apply the parts they need
/// themselves so that the body can also draw behind the top bar.
class SettingsPageScaffold extends StatelessWidget {
  const SettingsPageScaffold({
    super.key,
    required this.title,
    required this.content,
    this.actions,
    this.bottomContent,
  });

  final String title;
  final List<Widget>? actions;
  final Widget? bottomContent;
  final Widget Function(EdgeInsets padding) content;

  @override
  Widget build(BuildContext context) {
    return MiuixScaffold(
      topBar: MiuixSmallTopAppBar(
        title: title,
        navigationIcon: settingsBackButton(context),
        actions: actions,
        bottomContent: bottomContent,
      ),
      content: content,
    );
  }
}
