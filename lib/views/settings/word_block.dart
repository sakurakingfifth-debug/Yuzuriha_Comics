import 'package:flutter/widgets.dart';
import 'package:haka_comic/providers/block_provider.dart';
import 'package:haka_comic/views/settings/block_list_page.dart';
import 'package:haka_comic/views/settings/settings_page_scaffold.dart';
import 'package:provider/provider.dart';

class WordBlock extends StatelessWidget {
  const WordBlock({super.key, this.embedded = false});

  /// Whether the list is hosted inside the tabbed block settings page.
  final bool embedded;

  @override
  Widget build(BuildContext context) {
    final blockedWords = context.select<BlockProvider, List<String>>(
      (p) => p.blockedWords,
    );
    final provider = context.read<BlockProvider>();

    final page = BlockListPage(
      items: blockedWords,
      addDialogTitle: '添加关键词',
      inputHintText: '输入关键词（2~20个字符）',
      lengthErrorMessage: '关键词长度应为2~20个字符',
      onInsert: provider.insertWord,
      onDelete: provider.deleteWord,
    );
    if (embedded) return page;
    return SettingsPageScaffold(
      title: '标题关键词',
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
