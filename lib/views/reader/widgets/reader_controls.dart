import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/reader/widgets/reader_tooltip.dart';

/// Thin Miuix vector icon set used by the reader chrome (showcase v0.9.5).
///
/// The reader previously used heavy Material glyphs; these come from the
/// official Miuix OS4 / extended icon families so the floating capsules match
/// the reference app's light, rounded line icons.
abstract final class ReaderIcons {
  static final MiuixVectorIcon back = AppIcons.back;
  static final MiuixVectorIcon tune = AppIcons.tune;
  static final MiuixVectorIcon close = AppIcons.close;
  static final MiuixVectorIcon lock = AppIcons.lock;
  static final MiuixVectorIcon unlock = MiuixIcons.os4.unlock;
  static final MiuixVectorIcon book = MiuixIcons.os4.book;
  static final MiuixVectorIcon chapters = MiuixIcons.os4.listView;
  static final MiuixVectorIcon timer = MiuixIcons.os4.timer;
  static final MiuixVectorIcon previous = MiuixIcons.os4.chevronBackward;
  static final MiuixVectorIcon next = MiuixIcons.os4.chevronForward;
  static final MiuixVectorIcon forward = MiuixIcons.os4.forward;
}

/// A 40dp round icon action used inside the reader's floating capsules.
///
/// Uses [MiuixPressable] (Miuix ripple/spring feedback) and [ReaderTooltip]
/// (Flutter [RawTooltip] + Miuix surface) so no legacy Material button or
/// tooltip is involved. Pass either [vector] for a Miuix glyph or [icon] for a
/// Material font glyph that is pinned by tests.
class ReaderIconButton extends StatelessWidget {
  const ReaderIconButton({
    super.key,
    required this.onPressed,
    this.vector,
    this.icon,
    this.tooltip,
    this.semanticLabel,
    this.size = 40,
    this.iconSize = 22,
    this.color,
    this.backgroundColor,
  }) : assert(
         (vector != null) ^ (icon != null),
         'ReaderIconButton needs exactly one of vector/icon',
       );

  final VoidCallback? onPressed;
  final MiuixVectorIcon? vector;
  final IconData? icon;
  final String? tooltip;
  final String? semanticLabel;
  final double size;
  final double iconSize;
  final Color? color;
  final Color? backgroundColor;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final enabled = onPressed != null;
    final foreground =
        color ?? (enabled ? colors.onSurface : colors.disabledOnSurface);
    final radius = size / 2;
    Widget button = MiuixPressable(
      onPressed: onPressed,
      enabled: enabled,
      borderRadius: BorderRadius.circular(radius),
      semanticLabel: semanticLabel ?? tooltip,
      child: Container(
        width: size,
        height: size,
        alignment: Alignment.center,
        decoration: backgroundColor == null
            ? null
            : BoxDecoration(
                color: backgroundColor,
                borderRadius: BorderRadius.circular(radius),
              ),
        child: vector != null
            ? MiuixIcon(vector: vector, size: iconSize, tint: foreground)
            : MiuixIcon(icon: icon, size: iconSize, tint: foreground),
      ),
    );
    final message = tooltip;
    if (message != null) {
      button = ReaderTooltip(message: message, child: button);
    }
    return button;
  }
}
