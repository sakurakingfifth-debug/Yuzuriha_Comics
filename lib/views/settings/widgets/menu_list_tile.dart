import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';

/// A Miuix arrow-preference row used across the settings pages.
///
/// `.withValue` opens a Miuix action sheet instead of a Material popup menu;
/// `.withAction` behaves like a regular HyperOS navigation row.
class MenuListTile<T> extends StatelessWidget {
  const MenuListTile.withValue({
    super.key,
    this.icon,
    required this.title,
    required this.value,
    required this.items,
    this.onSelected,
    this.subtitle,
  }) : onTap = null;

  const MenuListTile.withAction({
    super.key,
    this.icon,
    required this.title,
    required this.onTap,
    this.value,
    this.subtitle,
  }) : items = null,
       onSelected = null;

  final String title;
  final String? value;
  final IconData? icon;
  final List<MiuixMenuOption<T>>? items;
  final ValueChanged<T>? onSelected;
  final VoidCallback? onTap;
  final Widget? subtitle;

  Widget? _leading(BuildContext context) {
    if (icon == null) return null;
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

  String? get _summaryText {
    final s = subtitle;
    if (s is Text) return s.data;
    return null;
  }

  Widget? get _bottomContent {
    final s = subtitle;
    if (s == null || s is Text) return null;
    return Padding(padding: const EdgeInsets.only(top: 4), child: s);
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final valueText = value == null
        ? null
        : ConstrainedBox(
            constraints: BoxConstraints(
              maxWidth: MediaQuery.sizeOf(context).width * 0.34,
            ),
            child: MiuixText(
              value!,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: context.miuixText.body2.copyWith(
                color: colors.onSurfaceVariantSummary,
              ),
            ),
          );
    return MiuixArrowPreference(
      title: title,
      summary: _summaryText,
      startAction: _leading(context),
      bottomAction: _bottomContent,
      endActions: valueText == null ? null : [valueText],
      insideMargin: const EdgeInsets.symmetric(horizontal: 16, vertical: 13),
      onClick: onTap ?? () => _showMenu(context),
    );
  }

  Future<void> _showMenu(BuildContext context) async {
    final selected = await showMiuixActionSheet<T>(
      context: context,
      title: title,
      options: items ?? const [],
      selected: items
          ?.firstWhere(
            (option) => option.label == value,
            orElse: () => items!.first,
          )
          .value,
    );
    if (selected != null) {
      onSelected?.call(selected);
    }
  }
}
