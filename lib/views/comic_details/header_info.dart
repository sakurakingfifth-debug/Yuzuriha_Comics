import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/comic_details/icon_text.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:haka_comic/widgets/ui_image.dart';
import 'package:material_ui/material_ui.dart' show SelectionArea;

class ComicHeaderInfo extends StatelessWidget {
  const ComicHeaderInfo({super.key, required this.data});

  final Comic data;

  @override
  Widget build(BuildContext context) {
    final text = context.miuixText;
    return MiuixCard(
      cornerRadius: HkLayout.cardRadius,
      insideMargin: const EdgeInsets.all(16),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        spacing: 14,
        children: [
          UiImage(
            borderRadius: BorderRadius.circular(12.0),
            shape: BoxShape.rectangle,
            url: data.thumb.url,
            cacheKey: data.thumb.cacheKey,
            height: 170,
            width: 120,
            cacheWidth: 120,
            filterQuality: FilterQuality.medium,
          ),
          Expanded(
            child: Column(
              spacing: 8,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                SelectionArea(
                  child: MiuixText(
                    data.title,
                    style: text.title4.copyWith(fontWeight: FontWeight.w600),
                    maxLines: 4,
                    overflow: TextOverflow.ellipsis,
                  ),
                ),
                if (data.author?.isNotEmpty == true)
                  _InfoRow(
                    onTap: () => context.push('/comics?a=${data.author}'),
                    data: data.author!,
                    icon: AppIcons.contacts,
                  ),
                if (data.chineseTeam.isNotEmpty == true)
                  _InfoRow(
                    onTap: () => context.push('/comics?ct=${data.chineseTeam}'),
                    data: data.chineseTeam,
                    icon: AppIcons.translate,
                  ),
                Wrap(
                  spacing: 12,
                  runSpacing: 6,
                  children: [
                    IconText(
                      icon: AppIcons.favorites,
                      text: formatNumber(data.totalLikes),
                    ),
                    IconText(
                      icon: MiuixIcons.os4.show,
                      text: formatNumber(data.totalViews),
                    ),
                    IconText(
                      icon: AppIcons.image,
                      text: formatNumber(data.pagesCount),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _InfoRow extends StatelessWidget {
  const _InfoRow({required this.data, this.onTap, required this.icon});

  final String data;
  final VoidCallback? onTap;
  final MiuixVectorIcon icon;

  Future<void> _copyData() async {
    await Clipboard.setData(ClipboardData(text: data));
    Toast.show(message: '已复制');
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    return Row(
      children: [
        Flexible(
          child: MiuixPressable(
            onPressed: onTap,
            borderRadius: BorderRadius.circular(8),
            child: Padding(
              padding: const EdgeInsets.symmetric(vertical: 2),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                spacing: 6,
                children: [
                  MiuixIcon(
                    vector: icon,
                    size: 16,
                    tint: colors.onSurfaceVariantSummary,
                  ),
                  Flexible(
                    child: MiuixText(
                      data,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: text.body2.copyWith(
                        color: colors.onSurfaceSecondary,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
        const SizedBox(width: 2),
        MiuixPressable(
          onPressed: _copyData,
          semanticLabel: '复制',
          borderRadius: BorderRadius.circular(8),
          child: Padding(
            padding: const EdgeInsets.all(4),
            child: MiuixIcon(
              vector: AppIcons.copy,
              size: 16,
              tint: colors.onSurfaceVariantActions,
            ),
          ),
        ),
      ],
    );
  }
}
