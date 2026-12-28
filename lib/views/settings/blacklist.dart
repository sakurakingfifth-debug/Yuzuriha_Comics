import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/settings/settings_page_scaffold.dart';

/// 哔咔所有分类
const List<String> categories = [
  "嗶咔漢化",
  "全彩",
  "長篇",
  "同人",
  "短篇",
  "圓神領域",
  "碧藍幻想",
  "CG雜圖",
  "英語 ENG",
  "生肉",
  "純愛",
  "百合花園",
  "後宮閃光",
  "扶他樂園",
  "耽美花園",
  "偽娘哲學",
  "單行本",
  "姐姐系",
  "妹妹系",
  "性轉換",
  "SM",
  "足の恋",
  "人妻",
  "NTR",
  "強暴",
  "非人類",
  "艦隊收藏",
  "Love Live",
  "SAO 刀劍神域",
  "Fate",
  "東方",
  "WEBTOON",
  "禁書目錄",
  "歐美",
  "Cosplay",
  "重口地帶",
];

class Blacklist extends StatefulWidget {
  const Blacklist({super.key, this.embedded = false});

  /// Whether the grid is hosted inside the tabbed block settings page.
  final bool embedded;

  @override
  State<Blacklist> createState() => _BlacklistState();
}

class _BlacklistState extends State<Blacklist> {
  List<String> selectedCategories = List.from(AppConf().blacklist);

  @override
  Widget build(BuildContext context) {
    if (widget.embedded) {
      return _buildGrid(EdgeInsets.zero);
    }
    return SettingsPageScaffold(title: '分类', content: _buildGrid);
  }

  Widget _buildGrid(EdgeInsets padding) {
    return LayoutBuilder(
      builder: (context, constraints) {
        final crossAxisCount = (constraints.maxWidth / 180).floor().clamp(2, 6);

        return GridView.builder(
          padding: EdgeInsets.fromLTRB(
            16,
            padding.top + 12,
            16,
            padding.bottom + 24,
          ),
          itemCount: categories.length,
          gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
            crossAxisCount: crossAxisCount,
            mainAxisSpacing: 12,
            crossAxisSpacing: 12,
            mainAxisExtent: 72,
          ),
          itemBuilder: (context, index) {
            final item = categories[index];
            final selected = selectedCategories.contains(item);

            return _CategoryTile(
              title: item,
              selected: selected,
              onTap: () => _toggleCategory(item, !selected),
            );
          },
        );
      },
    );
  }

  void _toggleCategory(String item, bool selected) {
    setState(() {
      if (selected) {
        selectedCategories.add(item);
      } else {
        selectedCategories.remove(item);
      }
      AppConf().blacklist = List.from(selectedCategories);
    });
  }
}

class _CategoryTile extends StatelessWidget {
  const _CategoryTile({
    required this.title,
    required this.selected,
    required this.onTap,
  });

  final String title;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;

    return MiuixCard(
      cornerRadius: 14,
      onPressed: onTap,
      colors: MiuixCardColors(
        color: selected
            ? colors.tertiaryContainer
            : colors.surfaceContainerHigh,
        contentColor: selected ? colors.onTertiaryContainer : colors.onSurface,
      ),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
        child: Row(
          children: [
            Expanded(
              child: MiuixText(
                title,
                maxLines: 2,
                overflow: TextOverflow.ellipsis,
                style: context.miuixText.body1.copyWith(
                  color: selected
                      ? colors.onTertiaryContainer
                      : colors.onSurface,
                  fontWeight: FontWeight.w600,
                ),
              ),
            ),
            const SizedBox(width: 10),
            Icon(
              selected
                  ? Icons.check_circle_rounded
                  : Icons.radio_button_unchecked_rounded,
              color: selected ? colors.primary : colors.outline,
              size: 22,
            ),
          ],
        ),
      ),
    );
  }
}
