import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';

/// A Miuix preference row matching the showcase Settings page.
///
/// The showcase uses clean text-first rows: no coloured leading icon badges,
/// 17sp medium/semibold titles, 17sp grey current values, and either a thin
/// right chevron (navigation) or the up/down chevron pair (selection).
class MenuListTile<T> extends StatelessWidget {
  const MenuListTile.withValue({
    super.key,
    this.icon,
    required this.title,
    required this.value,
    required this.items,
    this.onSelected,
    this.subtitle,
  }) : onTap = null,
       selection = false;

  const MenuListTile.withAction({
    super.key,
    this.icon,
    required this.title,
    required this.onTap,
    this.value,
    this.subtitle,
    this.selection = false,
  }) : items = null,
       onSelected = null;

  final String title;
  final String? value;

  /// Kept for source compatibility; the redesigned settings do not render
  /// coloured leading icon badges (the showcase is text-first).
  final IconData? icon;
  final List<MiuixMenuOption<T>>? items;
  final ValueChanged<T>? onSelected;
  final VoidCallback? onTap;
  final Widget? subtitle;

  /// Use the stacked up/down chevrons of a Miuix selector preference instead
  /// of the navigation chevron. The showcase uses it for rows whose value is
  /// chosen from a sheet (theme mode, accent colour, app icon, …).
  final bool selection;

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
    final text = context.miuixText;
    final valueWidget = value == null
        ? null
        : ConstrainedBox(
            constraints: BoxConstraints(
              maxWidth: MediaQuery.sizeOf(context).width * 0.36,
            ),
            child: MiuixText(
              value!,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: text.headline1.copyWith(
                color: colors.onSurfaceVariantSummary,
                fontWeight: FontWeight.w500,
              ),
            ),
          );

    if (onTap != null) {
      if (selection) {
        return _buildCustomRow(
          context,
          valueWidget: valueWidget,
          trailing: _UpDownChevron(
            color: context.miuixColors.onSurfaceVariantActions,
          ),
          onTap: onTap!,
        );
      }
      return MiuixArrowPreference(
        title: title,
        summary: _summaryText,
        bottomAction: _bottomContent,
        endActions: valueWidget == null ? null : [valueWidget],
        insideMargin: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
        onClick: onTap,
      );
    }

    return _buildCustomRow(
      context,
      valueWidget: valueWidget,
      trailing: _UpDownChevron(
        color: context.miuixColors.onSurfaceVariantActions,
      ),
      onTap: () => _showMenu(context),
    );
  }

  Widget _buildCustomRow(
    BuildContext context, {
    required Widget? valueWidget,
    required Widget trailing,
    required VoidCallback onTap,
  }) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    return MiuixPressable(
      onPressed: onTap,
      child: ConstrainedBox(
        constraints: const BoxConstraints(minHeight: 56),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
          child: Row(
            children: [
              Expanded(
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    MiuixText(
                      title,
                      style: text.headline1.copyWith(
                        fontWeight: FontWeight.w500,
                      ),
                    ),
                    if (_summaryText != null)
                      Padding(
                        padding: const EdgeInsets.only(top: 2),
                        child: MiuixText(
                          _summaryText!,
                          style: text.body2.copyWith(
                            color: colors.onSurfaceVariantSummary,
                          ),
                        ),
                      ),
                    ?_bottomContent,
                  ],
                ),
              ),
              if (valueWidget != null) ...[
                const SizedBox(width: 12),
                valueWidget,
              ],
              const SizedBox(width: 8),
              trailing,
            ],
          ),
        ),
      ),
    );
  }

  Future<void> _showMenu(BuildContext context) async {
    final options = items ?? <MiuixMenuOption<T>>[];
    if (options.isEmpty) return;
    T? selectedValue;
    for (final option in options) {
      if (option.label == value) {
        selectedValue = option.value;
        break;
      }
    }
    final selected = await showMiuixActionSheet<T>(
      context: context,
      title: title,
      options: options,
      selected: selectedValue,
    );
    if (selected != null) {
      onSelected?.call(selected);
    }
  }
}

/// The stacked up/down chevrons used by Miuix dropdown/spinner preferences.
class _UpDownChevron extends StatelessWidget {
  const _UpDownChevron({required this.color});

  final Color color;

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: 12,
      height: 18,
      child: CustomPaint(painter: _UpDownPainter(color)),
    );
  }
}

class _UpDownPainter extends CustomPainter {
  const _UpDownPainter(this.color);

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.6
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round;
    final cx = size.width / 2;
    final top = Path()
      ..moveTo(cx - 4, 6.2)
      ..lineTo(cx, 2.2)
      ..lineTo(cx + 4, 6.2);
    final bottom = Path()
      ..moveTo(cx - 4, size.height - 6.2)
      ..lineTo(cx, size.height - 2.2)
      ..lineTo(cx + 4, size.height - 6.2);
    canvas.drawPath(top, paint);
    canvas.drawPath(bottom, paint);
  }

  @override
  bool shouldRepaint(_UpDownPainter oldDelegate) => oldDelegate.color != color;
}
