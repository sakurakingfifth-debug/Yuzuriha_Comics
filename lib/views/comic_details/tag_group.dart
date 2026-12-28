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

    return Wrap(
      spacing: 6,
      runSpacing: 6,
      children: [
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(10),
            color: colors.errorContainer,
          ),
          child: Text(
            '$type : ',
            style: text.footnote1.copyWith(
              color: colors.onErrorContainer,
              fontWeight: FontWeight.bold,
            ),
          ),
        ),
        ...tags.map(
          (e) => MiuixPressable(
            borderRadius: BorderRadius.circular(10),
            onPressed: () => context.push('/comics?$paramKey=$e'),
            onLongPress: type == '标签'
                ? () => _onTagLongPress(context, e)
                : null,
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
              decoration: BoxDecoration(
                borderRadius: BorderRadius.circular(10),
                color: colors.tertiaryContainer,
              ),
              child: Text(
                e,
                style: text.footnote1.copyWith(
                  color: colors.onTertiaryContainer,
                ),
              ),
            ),
          ),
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
