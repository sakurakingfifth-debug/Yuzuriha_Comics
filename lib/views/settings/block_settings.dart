import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/settings/blacklist.dart';
import 'package:haka_comic/views/settings/settings_page_scaffold.dart';
import 'package:haka_comic/views/settings/tag_block.dart';
import 'package:haka_comic/views/settings/word_block.dart';

class BlockSettings extends StatefulWidget {
  const BlockSettings({super.key});

  @override
  State<BlockSettings> createState() => _BlockSettingsState();
}

class _BlockSettingsState extends State<BlockSettings> {
  static const _tabs = ['分类', '标签', '标题关键词'];

  int _index = 0;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return SettingsPageScaffold(
      title: '屏蔽',
      bottomContent: Padding(
        padding: const EdgeInsets.fromLTRB(12, 2, 12, 8),
        child: MiuixTabRow(
          tabs: _tabs,
          selectedTabIndex: _index,
          onTabSelected: (index) => setState(() => _index = index),
          colors: MiuixTabRowColors(
            backgroundColor: const Color(0x00000000),
            contentColor: colors.onSurfaceVariantSummary,
            selectedBackgroundColor: colors.surfaceContainer,
            selectedContentColor: colors.onBackground,
          ),
        ),
      ),
      content: (padding) => Padding(
        padding: EdgeInsets.only(
          top: padding.top,
          bottom: padding.bottom,
          left: padding.left,
          right: padding.right,
        ),
        child: IndexedStack(
          index: _index,
          children: const [
            Blacklist(embedded: true),
            TagBlock(embedded: true),
            WordBlock(embedded: true),
          ],
        ),
      ),
    );
  }
}
