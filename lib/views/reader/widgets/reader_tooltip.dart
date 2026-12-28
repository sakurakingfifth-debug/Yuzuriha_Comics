import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';

/// Miuix 风格的工具提示，构建在 Flutter 基础组件 [RawTooltip] 之上。
///
/// 不依赖旧的悬浮提示组件：悬浮/长按提示本身由 [MiuixSurface] 与
/// [MiuixText] 绘制，同时保留 [RawTooltip.semanticsTooltip] 以提供无障碍语义。
class ReaderTooltip extends StatelessWidget {
  const ReaderTooltip({super.key, required this.message, required this.child});

  final String message;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final style = context.miuixText.footnote1.copyWith(
      color: colors.secondaryVariant,
      fontWeight: FontWeight.w500,
    );
    return RawTooltip(
      semanticsTooltip: message,
      tooltipBuilder: (context, animation) {
        return FadeTransition(
          opacity: animation,
          child: MiuixSurface(
            color: colors.onSecondaryVariant,
            contentColor: colors.secondaryVariant,
            cornerRadius: 12,
            shadowElevation: 8,
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
              child: MiuixText(message, style: style),
            ),
          ),
        );
      },
      child: child,
    );
  }
}
