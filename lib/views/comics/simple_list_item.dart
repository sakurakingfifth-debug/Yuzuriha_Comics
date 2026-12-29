import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/comics/list_item.dart';
import 'package:haka_comic/widgets/ui_image.dart';

class SimpleListItem extends StatelessWidget {
  const SimpleListItem({
    super.key,
    required this.doc,
    this.onItemSelected,
    this.onSecondaryTapUp,
    this.isSelected = false,
    this.isSelecting = false,
  });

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

  Widget _buildContent(BuildContext context, ComicBase item) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    final onTap = isSelecting
        ? () => onItemSelected?.call(null, item)
        : () => context.push('/details/${item.uid}');

    return MiuixPressable(
      onPressed: onTap,
      borderRadius: BorderRadius.circular(HkLayout.cardRadius),
      feedbackType: MiuixPressFeedbackType.sink,
      sinkAmount: 0.98,
      child: Container(
        padding: const EdgeInsets.all(3),
        decoration: isSelected
            ? BoxDecoration(
                color: colors.tertiaryContainer.withValues(alpha: 0.65),
                borderRadius: BorderRadius.circular(HkLayout.cardRadius),
              )
            : null,
        child: SingleChildScrollView(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            spacing: 6,
            children: [
              AspectRatio(
                aspectRatio: 1 / 1.4,
                child: MiuixCard(
                  cornerRadius: HkLayout.cardRadius,
                  insideMargin: EdgeInsets.zero,
                  child: ClipRRect(
                    borderRadius: BorderRadius.circular(HkLayout.cardRadius),
                    child: UiImage(
                      url: doc.thumb.url,
                      cacheKey: doc.thumb.cacheKey,
                      cacheWidth: 140,
                      shape: .rectangle,
                    ),
                  ),
                ),
              ),
              MiuixText(
                item.title,
                style: text.body2.copyWith(
                  fontWeight: FontWeight.w600,
                  color: colors.onSurface,
                ),
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                textAlign: TextAlign.center,
              ),
            ],
          ),
        ),
      ),
    );
  }
}
