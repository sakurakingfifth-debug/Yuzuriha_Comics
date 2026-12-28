import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/tag.dart';
import 'package:haka_comic/widgets/ui_image.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;

class ListItem extends StatelessWidget {
  const ListItem({
    super.key,
    required this.doc,
    this.onItemSelected,
    this.onSecondaryTapUp,
    this.isSelected = false,
    this.isSelecting = false,
  });

  static const Color _finishedBackground = Color(0xCC4CAF50);
  static const Color _finishedForeground = Color(0xFFFFFFFF);
  static const Color _likeColor = Color(0xFFFF5252);
  static const Color _viewColor = Color(0xFFFFC107);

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
          Positioned(
            top: 0,
            right: 0,
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 2),
              decoration: const BoxDecoration(
                color: _finishedBackground,
                borderRadius: BorderRadius.only(
                  topRight: Radius.circular(12),
                  bottomLeft: Radius.circular(12),
                ),
              ),
              child: MiuixText(
                '完结',
                style: context.miuixText.footnote2.copyWith(
                  color: _finishedForeground,
                ),
              ),
            ),
          ),
      ],
    );
  }

  Widget _buildCategories(List<String> categories) {
    return SingleChildScrollView(
      child: Wrap(
        spacing: 3,
        runSpacing: 3,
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

    return MiuixPressable(
      onPressed: onTap,
      borderRadius: BorderRadius.circular(12),
      feedbackType: MiuixPressFeedbackType.sink,
      sinkAmount: 0.98,
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 5, horizontal: 10),
        decoration: isSelected
            ? BoxDecoration(
                color: colors.tertiaryContainer.withValues(alpha: 0.65),
                borderRadius: BorderRadius.circular(12),
              )
            : null,
        child: Row(
          spacing: 8,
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
                spacing: 3,
                mainAxisAlignment: MainAxisAlignment.start,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  MiuixText(
                    item is Doc
                        ? '[${item.pagesCount}P]${item.title}'
                        : item.title,
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: text.subtitle.copyWith(color: colors.onSurface),
                  ),
                  MiuixText(
                    item.author,
                    style: text.footnote1.copyWith(color: colors.primary),
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                  ),
                  Expanded(child: _buildCategories(item.categories)),
                  Row(
                    children: [
                      const Icon(
                        Icons.favorite_rounded,
                        size: 14,
                        color: _likeColor,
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
                        const Icon(
                          Icons.visibility,
                          size: 14,
                          color: _viewColor,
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
