import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/settings/blacklist.dart' as blacklist;

final allCategories = blacklist.categories;

typedef FilterCallback = void Function({
  required ComicSortType type,
  required Set<String> categories,
});

class FilterPanel extends StatefulWidget {
  const FilterPanel({
    super.key,
    required this.sortType,
    required this.categories,
    required this.onFilter,
  });

  final ComicSortType sortType;
  final Set<String> categories;
  final FilterCallback onFilter;

  @override
  State<FilterPanel> createState() => _FilterPanelState();
}

class _FilterPanelState extends State<FilterPanel> {
  late ComicSortType _sortType;
  late Set<String> _blockedCategories;
  late Set<String> _selectedCategories;

  @override
  void initState() {
    super.initState();
    _sortType = widget.sortType;
    _blockedCategories = AppConf().blacklist.toSet();
    _selectedCategories = widget.categories.difference(_blockedCategories);
  }

  bool get _hasChanges =>
      _sortType != widget.sortType ||
      !_sameCategories(_selectedCategories, widget.categories);

  void _setSortType(ComicSortType type) {
    if (_sortType == type) return;
    setState(() => _sortType = type);
  }

  void _toggleCategory(String category, bool selected) {
    setState(() {
      if (selected) {
        _selectedCategories.add(category);
      } else {
        _selectedCategories.remove(category);
      }
    });
  }

  void _clearCategories() {
    if (_selectedCategories.isEmpty) return;
    setState(_selectedCategories.clear);
  }

  void _apply() {
    widget.onFilter(type: _sortType, categories: Set.of(_selectedCategories));
    Navigator.of(context).pop();
  }

  @override
  Widget build(BuildContext context) {
    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        Flexible(
          child: SingleChildScrollView(
            padding: const EdgeInsets.fromLTRB(8, 2, 8, 6),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Padding(
                  padding: const EdgeInsets.fromLTRB(8, 4, 8, 0),
                  child: _FilterSummary(
                    sortTitle: _sortType.title,
                    selectedCount: _selectedCategories.length,
                  ),
                ),
                const SizedBox(height: 4),
                const MiuixSectionTitle('排序方式'),
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 8),
                  child: Wrap(
                    spacing: 8,
                    runSpacing: 8,
                    children: [
                      for (final type in ComicSortType.values)
                        _FilterPill(
                          label: type.title,
                          selected: _sortType == type,
                          onTap: () => _setSortType(type),
                        ),
                    ],
                  ),
                ),
                const SizedBox(height: 6),
                Row(
                  children: [
                    const Expanded(child: MiuixSectionTitle('限定分类')),
                    Padding(
                      padding: const EdgeInsets.only(right: 8),
                      child: MiuixTextButton(
                        '清空',
                        onPressed: _selectedCategories.isEmpty
                            ? null
                            : _clearCategories,
                        cornerRadius: 14,
                        minWidth: 52,
                        minHeight: 36,
                        insideMargin: const EdgeInsets.symmetric(
                          horizontal: 10,
                          vertical: 6,
                        ),
                        textStyle: context.miuixText.body2,
                      ),
                    ),
                  ],
                ),
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 8),
                  child: Wrap(
                    spacing: 8,
                    runSpacing: 8,
                    children: [
                      _FilterPill(
                        label: '不限分类',
                        selected: _selectedCategories.isEmpty,
                        onTap: _clearCategories,
                      ),
                      for (final category in allCategories)
                        if (!_blockedCategories.contains(category))
                          _FilterPill(
                            label: category,
                            selected: _selectedCategories.contains(category),
                            onTap: () => _toggleCategory(
                              category,
                              !_selectedCategories.contains(category),
                            ),
                          ),
                    ],
                  ),
                ),
                const SizedBox(height: 8),
              ],
            ),
          ),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 8, 16, 16),
          child: Row(
            children: [
              Expanded(
                child: MiuixButton(
                  onPressed: () => Navigator.of(context).pop(),
                  cornerRadius: 16,
                  minHeight: 52,
                  insideMargin: const EdgeInsets.symmetric(
                    horizontal: 16,
                    vertical: 15,
                  ),
                  child: const Text('取消'),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: MiuixButton(
                  onPressed: _hasChanges ? _apply : null,
                  colors: MiuixButtonDefaults.buttonColorsPrimary(context),
                  cornerRadius: 16,
                  minHeight: 52,
                  insideMargin: const EdgeInsets.symmetric(
                    horizontal: 16,
                    vertical: 15,
                  ),
                  child: const Text('应用'),
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }
}

bool _sameCategories(Set<String> a, Set<String> b) {
  return a.length == b.length && a.containsAll(b);
}

class _FilterSummary extends StatelessWidget {
  const _FilterSummary({required this.sortTitle, required this.selectedCount});

  final String sortTitle;
  final int selectedCount;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final categoryText = selectedCount == 0 ? '不限分类' : '$selectedCount 个分类';

    return MiuixCard(
      cornerRadius: HkLayout.cardRadius,
      colors: MiuixCardColors(
        color: colors.tertiaryContainer,
        contentColor: colors.onTertiaryContainer,
      ),
      insideMargin: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
      child: Row(
        children: [
          MiuixIcon(
            vector: AppIcons.filter,
            size: 20,
            tint: colors.onTertiaryContainer,
          ),
          const SizedBox(width: 10),
          Expanded(
            child: MiuixText(
              '$sortTitle · $categoryText',
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: context.miuixText.headline2.copyWith(
                color: colors.onTertiaryContainer,
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _FilterPill extends StatelessWidget {
  const _FilterPill({
    required this.label,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final foreground = selected ? colors.onTertiaryContainer : colors.onSurface;

    return MiuixPressable(
      onPressed: onTap,
      borderRadius: BorderRadius.circular(14),
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 9),
        decoration: BoxDecoration(
          color: selected
              ? colors.tertiaryContainer
              : colors.surfaceContainerHigh,
          borderRadius: BorderRadius.circular(14),
        ),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          spacing: 5,
          children: [
            if (selected)
              MiuixIcon(vector: AppIcons.check, size: 16, tint: foreground),
            MiuixText(
              label,
              style: context.miuixText.body2.copyWith(
                color: foreground,
                fontWeight: selected ? FontWeight.w600 : FontWeight.w500,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
