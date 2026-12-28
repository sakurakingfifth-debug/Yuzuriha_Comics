import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/empty.dart';

class CommonPaginationFooter extends StatelessWidget {
  const CommonPaginationFooter({
    super.key,
    required this.loading,
    this.isPageBlocked = false,
    this.onLoadMore,
  });

  final bool loading;
  final bool isPageBlocked;
  final VoidCallback? onLoadMore;

  @override
  Widget build(BuildContext context) {
    return SliverToBoxAdapter(
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: 18),
        child: Center(
          child: loading
              ? const MiuixCircularProgressIndicator(size: 28, strokeWidth: 3)
              : ComicPagePrompt(
                  isPageBlocked: isPageBlocked,
                  onLoadMore: onLoadMore,
                  showEmpty: false,
                ),
        ),
      ),
    );
  }
}

class ComicPagePrompt extends StatelessWidget {
  const ComicPagePrompt({
    super.key,
    required this.isPageBlocked,
    this.onLoadMore,
    this.showEmpty = true,
  });

  final bool isPageBlocked;
  final VoidCallback? onLoadMore;
  final bool showEmpty;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final secondaryStyle = context.miuixText.body2.copyWith(
      color: colors.onSurfaceVariantSummary,
    );
    return Column(
      mainAxisSize: MainAxisSize.min,
      spacing: 12,
      children: [
        if (isPageBlocked)
          MiuixText('本页漫画已全部被屏蔽', style: secondaryStyle)
        else if (showEmpty)
          const Empty()
        else if (onLoadMore == null)
          MiuixText('没有更多数据了', style: secondaryStyle),
        if (onLoadMore != null)
          MiuixButton(
            onPressed: onLoadMore,
            colors: MiuixButtonDefaults.buttonColorsPrimary(context),
            cornerRadius: 16,
            minHeight: 52,
            insideMargin: const EdgeInsets.symmetric(
              horizontal: 24,
              vertical: 15,
            ),
            child: const Text('加载下一页'),
          ),
      ],
    );
  }
}
