import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/settings/blacklist.dart' as blacklist;
import 'package:material_ui/material_ui.dart' show Icon, IconData, Icons;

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
            padding: const EdgeInsets.fromLTRB(20, 4, 20, 4),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                _FilterSummary(
                  sortTitle: _sortType.title,
                  selectedCount: _selectedCategories.length,
                ),
                const SizedBox(height: 20),
                const _SectionHeader(icon: Icons.sort_rounded, title: '排序方式'),
                const SizedBox(height: 10),
                Wrap(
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
                const SizedBox(height: 22),
                _SectionHeader(
                  icon: Icons.category_outlined,
                  title: '限定分类',
                  trailing: MiuixTextButton(
                    '清空',
                    onPressed: _selectedCategories.isEmpty
                        ? null
                        : _clearCategories,
                    minWidth: 48,
                    minHeight: 34,
                    insideMargin: const EdgeInsets.symmetric(
                      horizontal: 12,
                      vertical: 5,
                    ),
                    textStyle: context.miuixText.body2,
                  ),
                ),
                const SizedBox(height: 10),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    _FilterPill(
                      label: '不限分类',
                      selected: _selectedCategories.isEmpty,
                      icon: Icons.all_inclusive_rounded,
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
              ],
            ),
          ),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(20, 10, 20, 16),
          child: Row(
            children: [
              Expanded(
                child: MiuixTextButton(
                  '取消',
                  onPressed: () => Navigator.of(context).pop(),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: MiuixButton(
                  onPressed: _hasChanges ? _apply : null,
                  colors: MiuixButtonDefaults.buttonColorsPrimary(context),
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
      cornerRadius: 16,
      colors: MiuixCardColors(
        color: colors.tertiaryContainer,
        contentColor: colors.onTertiaryContainer,
      ),
      insideMargin: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
      child: Row(
        children: [
          Icon(
            Icons.filter_alt_rounded,
            size: 20,
            color: colors.onTertiaryContainer,
          ),
          const SizedBox(width: 12),
          Expanded(
            child: MiuixText(
              '$sortTitle · $categoryText',
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: context.miuixText.headline2.copyWith(
                color: colors.onTertiaryContainer,
                fontWeight: FontWeight.w700,
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _SectionHeader extends StatelessWidget {
  const _SectionHeader({
    required this.icon,
    required this.title,
    this.trailing,
  });

  final IconData icon;
  final String title;
  final Widget? trailing;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;

    return Row(
      children: [
        Icon(icon, size: 20, color: colors.primary),
        const SizedBox(width: 8),
        Expanded(
          child: MiuixText(
            title,
            style: context.miuixText.headline2.copyWith(
              fontWeight: FontWeight.w700,
              color: colors.onSurface,
            ),
          ),
        ),
        ?trailing,
      ],
    );
  }
}

class _FilterPill extends StatelessWidget {
  const _FilterPill({
    required this.label,
    required this.selected,
    required this.onTap,
    this.icon,
  });

  final String label;
  final bool selected;
  final VoidCallback onTap;
  final IconData? icon;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final foreground = selected ? colors.onTertiaryContainer : colors.onSurface;

    return MiuixPressable(
      onPressed: onTap,
      borderRadius: BorderRadius.circular(12),
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
        decoration: BoxDecoration(
          color: selected
              ? colors.tertiaryContainer
              : colors.surfaceContainerHighest,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(
            color: selected ? colors.primary : colors.dividerLine,
          ),
        ),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          spacing: 5,
          children: [
            if (icon != null) Icon(icon, size: 16, color: foreground),
            if (selected)
              Icon(Icons.check_rounded, size: 16, color: foreground),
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
