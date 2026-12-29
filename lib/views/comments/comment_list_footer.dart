import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';

class CommentListFooter extends StatelessWidget {
  const CommentListFooter({super.key, required this.loading});

  final bool loading;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 16),
      child: Center(
        child: loading
            ? const MiuixCircularProgressIndicator(size: 28, strokeWidth: 3)
            : MiuixText(
                '没有更多数据了',
                style: context.miuixText.footnote1.copyWith(
                  color: context.miuixColors.onSurfaceVariantSummary,
                ),
              ),
      ),
    );
  }
}
