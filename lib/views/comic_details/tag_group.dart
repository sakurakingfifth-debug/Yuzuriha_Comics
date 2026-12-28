import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/providers/block_provider.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:provider/provider.dart';

class ComicTagGroup extends StatelessWidget {
  const ComicTagGroup({super.key, required this.data, required this.type});

  final Comic data;
  final String type; // '分类' or '标签'

  @override
  Widget build(BuildContext context) {
    final List<String> tags = type == '标签' ? data.tags : data.categories;
    if (tags.isEmpty) return const SizedBox.shrink();

    final colors = context.miuixColors;
    final text = context.miuixText;
    final paramKey = type == '标签' ? 't' : 'c';
    final isCategory = type == '分类';
    final background = isCategory
        ? colors.tertiaryContainer
        : colors.surfaceContainerHigh;
    final foreground = isCategory
        ? colors.onTertiaryContainer
        : colors.onSurfaceSecondary;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      spacing: 8,
      children: [
        MiuixText(
          type,
          style: text.footnote1.copyWith(
            color: colors.onBackgroundVariant,
            fontWeight: FontWeight.w700,
          ),
        ),
        Wrap(
          spacing: 8,
          runSpacing: 8,
          children: [
            for (final e in tags)
              MiuixPressable(
                borderRadius: BorderRadius.circular(10),
                onPressed: () => context.push('/comics?$paramKey=$e'),
                onLongPress: type == '标签'
                    ? () => _onTagLongPress(context, e)
                    : null,
                child: Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 12,
                    vertical: 6,
                  ),
                  decoration: BoxDecoration(
                    borderRadius: BorderRadius.circular(10),
                    color: background,
                  ),
                  child: MiuixText(
                    e,
                    style: text.footnote1.copyWith(
                      color: foreground,
                      fontWeight: FontWeight.w500,
                    ),
                  ),
                ),
              ),
          ],
        ),
      ],
    );
  }

  Future<void> _onTagLongPress(BuildContext context, String tag) async {
    final provider = context.read<BlockProvider>();
    final contains = provider.containsTag(tag);

    final confirmed = await showMiuixConfirmDialog(
      context: context,
      title: contains ? '取消屏蔽' : '屏蔽',
      message: contains ? '确定要取消对「$tag」的屏蔽吗？' : '确定要屏蔽「$tag」吗？',
    );
    if (!confirmed) return;

    contains ? provider.deleteTag(tag) : provider.insertTag(tag);
    Toast.show(message: contains ? '已取消屏蔽「$tag」' : '已屏蔽「$tag」');
  }
}
