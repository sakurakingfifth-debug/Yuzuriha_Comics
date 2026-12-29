import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';

/// A Miuix preference row matching the v0.9.5 showcase Settings page.
///
/// * [MenuListTile.withAction] is a navigation row with the thin right
///   chevron; navigation rows may still show a trailing value.
/// * [MenuListTile.withValue] is a selector row. Tapping it opens an anchored
///   [MiuixOverlayDropdownPopup] — the same overlay dropdown used by the
///   showcase's Color Mode row — with no sheet title or cancel button. The
///   current value stays at the end of the row next to the up/down chevrons.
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

  /// Kept for source compatibility; the redesigned settings are text-first
  /// and do not render coloured leading icon badges.
  final IconData? icon;
  final List<MiuixMenuOption<T>>? items;
  final ValueChanged<T>? onSelected;
  final VoidCallback? onTap;
  final Widget? subtitle;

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

  Widget? _buildValue(BuildContext context) {
    if (value == null) return null;
    final colors = context.miuixColors;
    return ConstrainedBox(
      constraints: BoxConstraints(
        maxWidth: MediaQuery.sizeOf(context).width * 0.36,
      ),
      child: MiuixText(
        value!,
        maxLines: 1,
        overflow: TextOverflow.ellipsis,
        style: context.miuixText.headline1.copyWith(
          color: colors.onSurfaceVariantSummary,
          fontWeight: FontWeight.w500,
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final valueWidget = _buildValue(context);
    if (onTap != null) {
      return MiuixArrowPreference(
        title: title,
        summary: _summaryText,
        bottomAction: _bottomContent,
        endActions: valueWidget == null ? null : [valueWidget],
        insideMargin: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
        onClick: onTap,
      );
    }
    return _DropdownPreferenceRow<T>(
      title: title,
      value: value,
      summary: _summaryText,
      bottomAction: _bottomContent,
      options: items ?? <MiuixMenuOption<T>>[],
      onSelected: onSelected,
    );
  }
}

/// Selector row with a full-size (17sp) value and a nested [MiuixDropdown]
/// popup. This mirrors the showcase's `OverlayDropdownPreference` layout while
/// keeping the larger value typography from the v0.9.5 reference app.
class _DropdownPreferenceRow<T> extends StatefulWidget {
  const _DropdownPreferenceRow({
    required this.title,
    required this.value,
    required this.options,
    required this.onSelected,
    this.summary,
    this.bottomAction,
  });

  final String title;
  final String? value;
  final String? summary;
  final Widget? bottomAction;
  final List<MiuixMenuOption<T>> options;
  final ValueChanged<T>? onSelected;

  @override
  State<_DropdownPreferenceRow<T>> createState() =>
      _DropdownPreferenceRowState<T>();
}

class _DropdownPreferenceRowState<T> extends State<_DropdownPreferenceRow<T>> {
  final GlobalKey _anchorKey = GlobalKey();
  bool _expanded = false;
  Rect _anchorBounds = Rect.zero;

  bool get _enabled => widget.options.isNotEmpty;

  void _toggle() {
    if (!_enabled) return;
    if (_expanded) {
      setState(() => _expanded = false);
      return;
    }
    final box = _anchorKey.currentContext?.findRenderObject() as RenderBox?;
    if (box != null && box.hasSize) {
      _anchorBounds = box.localToGlobal(Offset.zero) & box.size;
    }
    setState(() => _expanded = true);
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    final valueWidget = widget.value == null
        ? null
        : ConstrainedBox(
            constraints: BoxConstraints(
              maxWidth: MediaQuery.sizeOf(context).width * 0.36,
            ),
            child: MiuixText(
              widget.value!,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: text.headline1.copyWith(
                color: colors.onSurfaceVariantSummary,
                fontWeight: FontWeight.w500,
              ),
            ),
          );

    final entry = MiuixDropdownEntry(
      items: [
        for (final option in widget.options)
          MiuixDropdownItem(
            text: option.label,
            enabled: option.enabled,
            selected: option.label == widget.value,
            onClick: () => widget.onSelected?.call(option.value),
          ),
      ],
    );

    final dropdown = _enabled
        ? MiuixOverlayDropdownPopup.entries(
            entries: [entry],
            show: _expanded,
            anchorBounds: _anchorBounds,
            onDismiss: () {
              if (mounted) setState(() => _expanded = false);
            },
            onDismissFinished: () {},
            maxHeight: 360,
            dropdownColors: MiuixDropdownDefaults.dropdownColors(context),
            collapseOnSelection: true,
          )
        : const SizedBox.shrink();

    final chevron = _UpDownChevron(
      color: _enabled
          ? colors.onSurfaceVariantActions
          : colors.disabledOnSurface,
    );

    return AnimatedContainer(
      duration: const Duration(milliseconds: 140),
      curve: Curves.easeOut,
      color: _expanded
          ? colors.onSurface.withValues(alpha: 0.06)
          : colors.onSurface.withValues(alpha: 0),
      child: KeyedSubtree(
        key: _anchorKey,
        child: MiuixPressable(
          onPressed: _enabled ? _toggle : null,
          enabled: _enabled,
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
                          widget.title,
                          style: text.headline1.copyWith(
                            fontWeight: FontWeight.w500,
                          ),
                        ),
                        if (widget.summary != null)
                          Padding(
                            padding: const EdgeInsets.only(top: 2),
                            child: MiuixText(
                              widget.summary!,
                              style: text.body2.copyWith(
                                color: colors.onSurfaceVariantSummary,
                              ),
                            ),
                          ),
                        ?widget.bottomAction,
                      ],
                    ),
                  ),
                  if (valueWidget != null) ...[
                    const SizedBox(width: 12),
                    valueWidget,
                  ],
                  const SizedBox(width: 8),
                  Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [chevron, dropdown],
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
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
