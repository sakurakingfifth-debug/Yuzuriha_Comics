import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/base_page.dart';
import 'package:haka_comic/widgets/empty.dart';
import 'package:haka_comic/widgets/ui_image.dart';

const double _kPreviewHeight = 135;
const double _kComicItemWidth = 100;

/// Showcase-style preview section used by the Mine page for "最近浏览" and
/// "收藏漫画".
///
/// The blue-grey section title row is tappable and opens [route]; below it a
/// rounded card holds the horizontally scrolling poster preview.
class ComicSection extends StatelessWidget {
  const ComicSection({
    super.key,
    required this.title,
    required this.route,
    required this.isEmpty,
    required this.itemCount,
    required this.itemBuilder,
    required this.onRetry,
    this.icon,
    this.isLoading = false,
    this.error,
    this.count,
  });

  final String title;

  /// Kept for source compatibility with the old Material preview row; the
  /// redesigned text-first section does not render a leading icon.
  final IconData? icon;
  final String route;
  final bool isEmpty;
  final bool isLoading;
  final Object? error;
  final VoidCallback onRetry;
  final int itemCount;
  final Widget Function(BuildContext, int) itemBuilder;
  final int? count;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    return Column(
      mainAxisSize: MainAxisSize.min,
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        MiuixPressable(
          onPressed: () => context.push(route),
          borderRadius: BorderRadius.circular(12),
          child: Row(
            children: [
              Expanded(child: MiuixSectionTitle(title)),
              if (count != null)
                MiuixText(
                  '$count',
                  style: text.headline1.copyWith(
                    color: colors.onSurfaceVariantSummary,
                    fontWeight: FontWeight.w500,
                  ),
                ),
              const SizedBox(width: 2),
              Padding(
                padding: const EdgeInsets.only(right: 8),
                child: MiuixIcon(
                  vector: AppIcons.forward,
                  size: 20,
                  tint: colors.onSurfaceVariantActions,
                ),
              ),
            ],
          ),
        ),
        MiuixCard(
          cornerRadius: 16,
          onPressed: () => context.push(route),
          feedbackType: MiuixPressFeedbackType.sink,
          child: ClipRRect(
            borderRadius: BorderRadius.circular(16),
            child: Padding(
              padding: const EdgeInsets.fromLTRB(16, 12, 16, 16),
              child: SizedBox(
                height: _kPreviewHeight,
                child: BasePage(
                  isLoading: isLoading,
                  onRetry: onRetry,
                  error: error,
                  errorBuilder: (_) => Center(
                    child: Semantics(
                      label: '重新加载',
                      button: true,
                      child: MiuixIconButton(
                        onPressed: onRetry,
                        child: MiuixIcon(vector: AppIcons.refresh, size: 22),
                      ),
                    ),
                  ),
                  child: isEmpty
                      ? const Empty(
                          imageWidth: _kComicItemWidth,
                          height: double.infinity,
                        )
                      : _buildList(),
                ),
              ),
            ),
          ),
        ),
      ],
    );
  }

  Widget _buildList() {
    return ListView.separated(
      scrollDirection: Axis.horizontal,
      itemBuilder: itemBuilder,
      separatorBuilder: (_, _) => const SizedBox(width: 8),
      itemCount: itemCount,
    );
  }
}

class ComicItem extends StatelessWidget {
  const ComicItem({
    super.key,
    required this.url,
    required this.uid,
    this.cacheKey,
  });

  final String url;
  final String uid;
  final String? cacheKey;

  @override
  Widget build(BuildContext context) {
    return MiuixPressable(
      onPressed: () => context.push('/details/$uid'),
      borderRadius: BorderRadius.circular(12),
      child: SizedBox(
        width: _kComicItemWidth,
        child: UiImage(
          url: url,
          cacheKey: cacheKey,
          cacheWidth: 150,
          shape: .rectangle,
          borderRadius: BorderRadius.circular(12),
        ),
      ),
    );
  }
}
