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

  final Icon icon;

  final int count;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return MiuixPressable(
      onPressed: onTap,
      borderRadius: BorderRadius.circular(99),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 3),
        child: Row(
          spacing: 5,
          mainAxisSize: MainAxisSize.min,
          children: [
            if (loading)
              const SizedBox(
                width: 12,
                height: 12,
                child: MiuixCircularProgressIndicator(
                  size: 12,
                  strokeWidth: 1.5,
                ),
              )
            else
              icon,
            Text(
              '$count',
              style: context.miuixText.footnote2.copyWith(
                color: colors.onSurfaceVariantSummary,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
