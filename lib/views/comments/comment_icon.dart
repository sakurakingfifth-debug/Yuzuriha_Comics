import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';

class CommentIcon extends StatelessWidget {
  const CommentIcon({
    super.key,
    this.onTap,
    this.loading = false,
    required this.icon,
    required this.count,
  });

  final VoidCallback? onTap;

  final bool loading;

  final Widget icon;

  final int count;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return MiuixPressable(
      onPressed: onTap,
      borderRadius: BorderRadius.circular(99),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
        child: Row(
          spacing: 5,
          mainAxisSize: MainAxisSize.min,
          children: [
            if (loading)
              const SizedBox(
                width: 14,
                height: 14,
                child: MiuixCircularProgressIndicator(
                  size: 14,
                  strokeWidth: 1.6,
                ),
              )
            else
              icon,
            MiuixText(
              '$count',
              style: context.miuixText.footnote1.copyWith(
                color: colors.onSurfaceVariantSummary,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
