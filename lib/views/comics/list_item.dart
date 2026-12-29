import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/tag.dart';
import 'package:haka_comic/widgets/ui_image.dart';

/// Small green "完结" ribbon shown on finished comics.
class FinishedBadge extends StatelessWidget {
  const FinishedBadge({super.key});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
      decoration: BoxDecoration(
        color: const Color(0xFF34C759),
        borderRadius: BorderRadius.circular(10),
      ),
      child: MiuixText(
        '完结',
        style: context.miuixText.footnote2.copyWith(
          color: const Color(0xFFFFFFFF),
          fontWeight: FontWeight.w600,
        ),
      ),
    );
  }
}

class ListItem extends StatelessWidget {
  const ListItem({
    super.key,
    required this.doc,
    this.onItemSelected,
    this.onSecondaryTapUp,
    this.isSelected = false,
    this.isSelecting = false,
  });

  static const Color _likeColor = Color(0xFFFF3B30);

  final ComicBase doc;
  final void Function(dynamic, ComicBase)? onItemSelected;
  final ValueChanged<Offset>? onSecondaryTapUp;
  final bool isSelected;
  final bool isSelecting;

  @override
  Widget build(BuildContext context) {
    final item = doc;

    Widget child = _buildContent(context, item);

    if (onSecondaryTapUp != null) {
      child = GestureDetector(
        behavior: HitTestBehavior.translucent,
        onSecondaryTapUp: (details) =>
            onSecondaryTapUp!(details.globalPosition),
        child: child,
      );
    }

    return Stack(
      children: [
        Positioned.fill(child: child),

        if (item.finished)
          const Positioned(top: 10, right: 10, child: FinishedBadge()),
      ],
    );
  }

  Widget _buildCategories(BuildContext context, List<String> categories) {
    return SingleChildScrollView(
      child: Wrap(
        spacing: 4,
        runSpacing: 4,
        children: categories.map((e) => Tag(tag: e)).toList(),
      ),
    );
  }

  Widget _buildContent(BuildContext context, ComicBase item) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    final onTap = isSelecting
        ? () => onItemSelected?.call(null, item)
        : () => context.push('/details/${item.uid}');

    return MiuixCard(
      cornerRadius: HkLayout.cardRadius,
      onPressed: onTap,
      feedbackType: MiuixPressFeedbackType.sink,
      colors: isSelected
          ? MiuixCardColors(
              color: colors.tertiaryContainer,
              contentColor: colors.onTertiaryContainer,
            )
          : null,
      insideMargin: EdgeInsets.zero,
      child: Padding(
        padding: const EdgeInsets.all(10),
        child: Row(
          spacing: 10,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            AspectRatio(
              aspectRatio: 90 / 130,
              child: UiImage(
                url: doc.thumb.url,
                cacheKey: doc.thumb.cacheKey,
                cacheWidth: 180,
                shape: .rectangle,
                borderRadius: BorderRadius.circular(12),
              ),
            ),
            Expanded(
              child: Column(
                spacing: 4,
                mainAxisAlignment: MainAxisAlignment.start,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  MiuixText(
                    item is Doc
                        ? '[${item.pagesCount}P]${item.title}'
                        : item.title,
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: text.headline1.copyWith(
                      fontWeight: FontWeight.w600,
                      color: colors.onSurface,
                    ),
                  ),
                  MiuixText(
                    item.author,
                    style: text.footnote1.copyWith(color: colors.primary),
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                  ),
                  Expanded(child: _buildCategories(context, item.categories)),
                  Row(
                    children: [
                      MiuixIcon(
                        vector: AppIcons.favoritesFill,
                        size: 14,
                        tint: _likeColor,
                      ),
                      const SizedBox(width: 4),
                      MiuixText(
                        formatNumber(item.totalLikes ?? item.likesCount),
                        style: text.footnote2.copyWith(
                          color: colors.onSurfaceVariantSummary,
                        ),
                      ),
                      if (item.totalViews != null) ...[
                        const SizedBox(width: 10),
                        MiuixIcon(
                          vector: MiuixIcons.os4.show,
                          size: 15,
                          tint: colors.onSurfaceVariantSummary,
                        ),
                        const SizedBox(width: 4),
                        MiuixText(
                          formatNumber(item.totalViews!),
                          style: text.footnote2.copyWith(
                            color: colors.onSurfaceVariantSummary,
                          ),
                        ),
                      ],
                    ],
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}
