import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/providers/search_provider.dart';
import 'package:haka_comic/router/aware_page_wrapper.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/search/filter_panel.dart';
import 'package:haka_comic/views/search/hot_search_words.dart';
import 'package:haka_comic/views/search/miuix_search_field.dart';
import 'package:haka_comic/views/search/search_history.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:provider/provider.dart';

class Search extends StatefulWidget {
  const Search({
    super.key,
    this.embedded = false,
    this.padding = EdgeInsets.zero,
  });

  /// When true the page skips its own scaffold and fills the parent shell's
  /// tab slot (Home's "搜索" tab). The home glass top bar supplies the safe
  /// area through [padding]; the body never adds `context.top` again.
  final bool embedded;

  /// Insets supplied by the embedding shell. `padding.top` already contains
  /// the top bar height, so the list starts right below the large title.
  final EdgeInsets padding;

  @override
  State<Search> createState() => _SearchState();
}

class _SearchState extends State<Search> {
  final TextEditingController _searchController = TextEditingController();
  ComicSortType _sortType = ComicSortType.dd;
  Set<String> _categories = {};
  bool isRouteAnimationCompleted = false;

  @override
  void dispose() {
    _searchController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return RouteAwarePageWrapper(
      builder: (context, completed) {
        if (widget.embedded) {
          return _buildBody(context, widget.padding, completed);
        }
        return MiuixPageScaffold(
          title: '搜索',
          subtitle: '查找漫画、作者与标签',
          content: (context, scaffoldPadding) => _buildBody(
            context,
            EdgeInsets.fromLTRB(
              scaffoldPadding.left + widget.padding.left,
              scaffoldPadding.top + widget.padding.top,
              scaffoldPadding.right + widget.padding.right,
              scaffoldPadding.bottom + widget.padding.bottom,
            ),
            completed,
          ),
        );
      },
    );
  }

  Widget _buildBody(BuildContext context, EdgeInsets padding, bool completed) {
    return Center(
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 840),
        child: ListView(
          key: const PageStorageKey('search-list'),
          padding: EdgeInsets.fromLTRB(
            padding.left + HkLayout.pageHorizontal,
            padding.top + 8,
            padding.right + HkLayout.pageHorizontal,
            padding.bottom + 24,
          ),
          children: [
            _buildSearchRow(context),
            const SizedBox(height: 4),
            SearchHistory(onSearch: _openSearchComics),
            HotSearchWords(
              isRouteAnimationCompleted: completed,
              onSearch: _openSearchComics,
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildSearchRow(BuildContext context) {
    final colors = context.miuixColors;
    final filtering = _sortType != ComicSortType.dd || _categories.isNotEmpty;
    return Row(
      children: [
        Expanded(
          child: HakaSearchField(
            controller: _searchController,
            label: '搜索',
            onSubmitted: (value) {
              if (value.isNotEmpty) {
                context.read<SearchProvider>().add(value);
                _openSearchComics(value);
              }
            },
          ),
        ),
        const SizedBox(width: 10),
        Semantics(
          label: '筛选',
          button: true,
          child: MiuixIconButton(
            onPressed: _buildFilterPanel,
            minWidth: 48,
            minHeight: 48,
            cornerRadius: 24,
            backgroundColor: filtering
                ? colors.primary
                : colors.surfaceContainerHigh,
            child: MiuixIcon(
              vector: AppIcons.filter,
              size: 22,
              tint: filtering ? colors.onPrimary : colors.onSurface,
            ),
          ),
        ),
      ],
    );
  }

  void _buildFilterPanel() {
    showMiuixBottomSheet<void>(
      context: context,
      title: '筛选',
      maxWidth: 560,
      builder: (_) => FilterPanel(
        sortType: _sortType,
        categories: _categories,
        onFilter: _onFilter,
      ),
    );
  }

  void _onFilter({
    required Set<String> categories,
    required ComicSortType type,
  }) {
    setState(() {
      _sortType = type;
      _categories = Set.of(categories);
    });
  }

  void _openSearchComics(String keyword) {
    context.push(_buildSearchComicsLocation(keyword));
  }

  String _buildSearchComicsLocation(String keyword) {
    return Uri(
      path: '/search_comics',
      queryParameters: {
        'keyword': keyword,
        'sort': _sortType.name,
        if (_categories.isNotEmpty) 'categories': _categories.toList(),
      },
    ).toString();
  }
}
