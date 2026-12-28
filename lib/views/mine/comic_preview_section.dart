import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/base_page.dart';
import 'package:haka_comic/widgets/empty.dart';
import 'package:haka_comic/widgets/tag.dart';
import 'package:haka_comic/widgets/ui_image.dart';
import 'package:material_ui/material_ui.dart' show Icon, IconData, Icons;

const double _kPreviewHeight = 135;
const double _kComicItemWidth = 100;

class ComicSection extends StatelessWidget {
  const ComicSection({
    super.key,
    required this.title,
    required this.icon,
    required this.route,
    required this.isEmpty,
    required this.itemCount,
    required this.itemBuilder,
    required this.onRetry,
    this.isLoading = false,
    this.error,
    this.count,
  });

  final String title;
  final IconData icon;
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
    return MiuixPressable(
      onPressed: () => context.push(route),
      borderRadius: BorderRadius.circular(20),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          MiuixArrowPreference(
            title: title,
            startAction: Icon(
              icon,
              size: 22,
              color: colors.onSurfaceVariantSummary,
            ),
            endActions: [if (count != null) Tag(tag: count.toString())],
            insideMargin: const EdgeInsets.symmetric(
              horizontal: 14,
              vertical: 10,
            ),
          ),
          Padding(
            padding: const EdgeInsets.fromLTRB(10, 0, 10, 13),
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
                      child: const Icon(Icons.refresh, size: 22),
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
        ],
      ),
    );
  }

  Widget _buildList() {
    return ListView.separated(
      scrollDirection: Axis.horizontal,
      itemBuilder: itemBuilder,
      separatorBuilder: (_, _) => const SizedBox(width: 5),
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
      borderRadius: BorderRadius.circular(10),
      child: SizedBox(
        width: _kComicItemWidth,
        child: UiImage(
          url: url,
          cacheKey: cacheKey,
          cacheWidth: 150,
          shape: .rectangle,
          borderRadius: BorderRadius.circular(8),
        ),
      ),
    );
  }
}
