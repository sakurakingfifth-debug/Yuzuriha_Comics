import 'package:flutter/widgets.dart';
import 'package:haka_comic/providers/block_provider.dart';
import 'package:haka_comic/views/settings/block_list_page.dart';
import 'package:haka_comic/views/settings/settings_page_scaffold.dart';
import 'package:provider/provider.dart';

class TagBlock extends StatelessWidget {
  const TagBlock({super.key, this.embedded = false});

  /// Whether the list is hosted inside the tabbed block settings page.
  final bool embedded;

  @override
  Widget build(BuildContext context) {
    final blockedTags = context.select<BlockProvider, List<String>>(
      (p) => p.blockedTags,
    );
    final provider = context.read<BlockProvider>();

    final page = BlockListPage(
      items: blockedTags,
      addDialogTitle: '添加标签',
      inputHintText: '输入标签（2~20个字符）',
      lengthErrorMessage: '标签长度应为2~20个字符',
      onInsert: provider.insertTag,
      onDelete: provider.deleteTag,
    );
    if (embedded) return page;
    return SettingsPageScaffold(
      title: '标签',
      content: (padding) => Padding(
        padding: EdgeInsets.only(
          top: padding.top + 8,
          bottom: padding.bottom + 12,
          left: padding.left,
          right: padding.right,
        ),
        child: page,
      ),
    );
  }
}
