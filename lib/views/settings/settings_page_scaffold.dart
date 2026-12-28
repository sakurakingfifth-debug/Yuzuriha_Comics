import 'package:flutter/widgets.dart';
import 'package:haka_comic/ui/miuix_kit.dart';

/// Shared padding for settings page lists:
/// 12dp horizontal, 8dp below the large title and 28dp at the bottom.
EdgeInsets settingsPagePadding(EdgeInsets padding) {
  return EdgeInsets.fromLTRB(
    HkLayout.pageHorizontal + padding.left,
    padding.top + 8,
    HkLayout.pageHorizontal + padding.right,
    padding.bottom + 28,
  );
}

/// Shared glass large-title page scaffold used by all settings sub-pages.
///
/// It wraps [MiuixPageScaffold]: a 32sp large title that collapses into a
/// centred glass title, progressive blur while scrolling and a glass back
/// button. Pages only build their body and apply the given [padding].
class SettingsPageScaffold extends StatelessWidget {
  const SettingsPageScaffold({
    super.key,
    required this.title,
    required this.content,
    this.subtitle = '',
    this.actions = const [],
    this.bottomContent,
    this.bottomBar,
  });

  final String title;
  final String subtitle;
  final List<Widget> actions;
  final Widget? bottomContent;
  final Widget? bottomBar;

  /// Receives the inset computed by [MiuixPageScaffold] (top bar plus the
  /// system bars). Apply the parts the page needs to its scrollable.
  final Widget Function(EdgeInsets padding) content;

  @override
  Widget build(BuildContext context) {
    return MiuixPageScaffold(
      title: title,
      subtitle: subtitle,
      actions: actions,
      bottomContent: bottomContent,
      bottomBar: bottomBar,
      content: (context, padding) => content(padding),
    );
  }
}
