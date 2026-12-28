import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/providers/search_provider.dart';
import 'package:haka_comic/router/aware_page_wrapper.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/search/filter_panel.dart';
import 'package:haka_comic/views/search/hot_search_words.dart';
import 'package:haka_comic/views/search/search_history.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;
import 'package:provider/provider.dart';

class Search extends StatefulWidget {
  const Search({super.key});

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
    final List<String> history = context.watch<SearchProvider>().history;
    return RouteAwarePageWrapper(
      builder: (context, completed) {
        return MiuixScaffold(
          topBar: MiuixSmallTopAppBar(
            title: '搜索',
            navigationIcon: Navigator.of(context).canPop()
                ? MiuixIconButton(
                    onPressed: () => context.pop(),
                    child: const Icon(Icons.chevron_left_rounded, size: 26),
                  )
                : null,
            actions: [
              MiuixIconButton(
                onPressed: _buildFilterPanel,
                child: const Icon(Icons.filter_list),
              ),
            ],
          ),
          content: (padding) => Padding(
            padding: EdgeInsets.fromLTRB(
              10,
              padding.top + 8,
              10,
              padding.bottom + 8,
            ),
            child: MediaQuery.removePadding(
              context: context,
              removeTop: true,
              removeBottom: true,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  _buildSearchField(context),
                  const SizedBox(height: 14),
                  Expanded(
                    child: SingleChildScrollView(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        spacing: history.isEmpty ? 0 : 20,
                        children: [
                          SearchHistory(onSearch: _openSearchComics),
                          HotSearchWords(
                            isRouteAnimationCompleted: completed,
                            onSearch: _openSearchComics,
                          ),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        );
      },
    );
  }

  Widget _buildSearchField(BuildContext context) {
    final colors = context.miuixColors;
    return MiuixTextField(
      controller: _searchController,
      label: '搜索',
      useLabelAsPlaceholder: true,
      singleLine: true,
      textInputAction: TextInputAction.search,
      insideMargin: const EdgeInsets.symmetric(vertical: 4),
      leadingIcon: Padding(
        padding: const EdgeInsets.only(left: 12),
        child: Icon(
          Icons.search_rounded,
          size: 20,
          color: colors.onSurfaceVariantSummary,
        ),
      ),
      trailingIcon: MiuixIconButton(
        onPressed: () {
          if (_searchController.text.isEmpty) {
            context.pop();
          } else {
            _searchController.clear();
          }
        },
        minWidth: 36,
        minHeight: 36,
        child: const Icon(Icons.close, size: 20),
      ),
      onSubmitted: (value) {
        if (value.isNotEmpty) {
          context.read<SearchProvider>().add(value);
          _openSearchComics(value);
        }
      },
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
