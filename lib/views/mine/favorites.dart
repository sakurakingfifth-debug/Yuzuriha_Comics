import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/mixin/batch_select.dart';
import 'package:haka_comic/mixin/pagination.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/router/aware_page_wrapper.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/comics/common_pagination_footer.dart';
import 'package:haka_comic/views/comics/common_tmi_list.dart';
import 'package:haka_comic/views/comics/page_selector.dart';
import 'package:haka_comic/widgets/error_page.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;

class Favorites extends StatefulWidget {
  const Favorites({super.key});

  @override
  State<Favorites> createState() => _FavoritesState();
}

class _FavoritesState extends State<Favorites>
    with RequestMixin, PaginationMixin, BatchSelectMixin {
  int _page = 1;
  ComicSortType _sortType = ComicSortType.dd;

  late final _handler = fetchFavoriteComics.useRequest(
    defaultParams: UserFavoritePayload(page: _page, sort: _sortType),
    onSuccess: (data, _) {
      Log.i('Fetch favorite comics success', data.toString());
    },
    onError: (e, _) {
      Log.e('Fetch favorite comics error', error: e);
    },
    reducer: pagination
        ? null
        : (prev, current) {
            if (prev == null) return current;
            return current.copyWith.comics(
              docs: [...prev.comics.docs, ...current.comics.docs],
            );
          },
  );

  @override
  List<RequestHandler> registerHandler() => [_handler];

  @override
  Future<void> loadMore() async {
    final pages = _handler.state.data?.comics.pages ?? 1;
    if (_page >= pages) return;
    await _onPageChange(_page + 1);
  }

  Future<void> _onPageChange(int page) async {
    setState(() {
      _page = page;
      isSelecting = false;
      selectedCids = {};
    });
    await _handler.run(UserFavoritePayload(page: page, sort: _sortType));
  }

  void _onSortChange(ComicSortType sortType) {
    if (sortType == _sortType) return;
    setState(() {
      _page = 1;
      _sortType = sortType;
      isSelecting = false;
      selectedCids = {};
    });
    _handler.mutate(ComicsResponse.empty);
    _handler.run(UserFavoritePayload(page: 1, sort: sortType));
  }

  @override
  Widget build(BuildContext context) {
    return RouteAwarePageWrapper(
      builder: (context, completed) {
        final data = _handler.state.data;
        final comics = data?.comics.docs ?? [];

        return MiuixScaffold(
          topBar: isSelecting
              ? _SelectionAppBar(
                  count: selectedCids.length,
                  onExit: exitSelectionMode,
                  onSelectAll: () => selectAll(comics),
                  onInvert: () => invertSelection(comics),
                )
              : _NormalAppBar(
                  sortType: _sortType,
                  isDownloading: isDownloading,
                  onSortChange: _onSortChange,
                ),
          content: (padding) {
            return Padding(
              padding: padding,
              child: Stack(
                children: [
                  switch (_handler.state) {
                    RequestState(:final data) when data != null =>
                      CommonTMIList(
                        comics: data.comics.docs,
                        selectedCids: isSelecting ? selectedCids : null,
                        onItemLongPress: (comic) {
                          if (!isSelecting) enterSelectionMode(comic.uid);
                        },
                        onItemSelected: isSelecting
                            ? (_, comic) => toggleItem(comic.uid)
                            : null,
                        pageSelectorBuilder: pagination
                            ? (context) {
                                return PageSelector(
                                  currentPage: _page,
                                  pages: data.comics.pages,
                                  onPageChange: isDownloading
                                      ? (_) async {}
                                      : _onPageChange,
                                );
                              }
                            : null,
                        controller: pagination ? null : scrollController,
                        footerBuilder: pagination
                            ? null
                            : (context) {
                                final loading = _handler.state.loading;
                                return CommonPaginationFooter(loading: loading);
                              },
                      ),
                    Error(:final error) => ErrorPage(
                      errorMessage: error.toString(),
                      onRetry: _handler.refresh,
                    ),
                    _ => const Center(child: MiuixCircularProgressIndicator()),
                  },
                  if (isSelecting && selectedCids.isNotEmpty)
                    Positioned(
                      bottom: 16,
                      left: 16,
                      right: 16,
                      child: MiuixButton(
                        onPressed: isDownloading
                            ? null
                            : () => batchDownload(comics),
                        colors: MiuixButtonDefaults.buttonColorsPrimary(
                          context,
                        ),
                        child: isDownloading
                            ? const SizedBox(
                                height: 20,
                                width: 20,
                                child: MiuixCircularProgressIndicator(
                                  strokeWidth: 2,
                                ),
                              )
                            : Text('批量下载(${selectedCids.length})'),
                      ),
                    ),
                ],
              ),
            );
          },
        );
      },
    );
  }
}

class _SelectionAppBar extends StatelessWidget {
  const _SelectionAppBar({
    required this.count,
    required this.onExit,
    required this.onSelectAll,
    required this.onInvert,
  });

  final int count;
  final VoidCallback onExit;
  final VoidCallback onSelectAll;
  final VoidCallback onInvert;

  @override
  Widget build(BuildContext context) {
    return MiuixSmallTopAppBar(
      title: '已选 $count 项',
      navigationIcon: Semantics(
        label: '退出选择',
        button: true,
        child: MiuixIconButton(
          onPressed: onExit,
          child: const Icon(Icons.close, size: 24),
        ),
      ),
      actions: [
        Semantics(
          label: '全选',
          button: true,
          child: MiuixIconButton(
            onPressed: onSelectAll,
            child: const Icon(Icons.select_all, size: 22),
          ),
        ),
        Semantics(
          label: '反选',
          button: true,
          child: MiuixIconButton(
            onPressed: onInvert,
            child: const Icon(Icons.repeat, size: 22),
          ),
        ),
      ],
    );
  }
}

class _NormalAppBar extends StatelessWidget {
  const _NormalAppBar({
    required this.sortType,
    required this.isDownloading,
    required this.onSortChange,
  });

  final ComicSortType sortType;
  final bool isDownloading;
  final void Function(ComicSortType) onSortChange;

  Future<void> _showSortSheet(BuildContext context) async {
    final selected = await showMiuixActionSheet<ComicSortType>(
      context: context,
      title: '排序',
      selected: sortType,
      options: [
        MiuixMenuOption(
          value: ComicSortType.dd,
          label: '新到旧',
          enabled: !isDownloading,
        ),
        MiuixMenuOption(
          value: ComicSortType.da,
          label: '旧到新',
          enabled: !isDownloading,
        ),
      ],
    );
    if (selected != null) onSortChange(selected);
  }

  @override
  Widget build(BuildContext context) {
    return MiuixSmallTopAppBar(
      title: '收藏漫画',
      navigationIcon: Navigator.of(context).canPop()
          ? Semantics(
              label: '返回',
              button: true,
              child: MiuixIconButton(
                onPressed: () => Navigator.of(context).maybePop(),
                child: const Icon(Icons.chevron_left_rounded, size: 26),
              ),
            )
          : null,
      actions: [
        Semantics(
          label: '排序',
          button: true,
          child: MiuixIconButton(
            onPressed: () => _showSortSheet(context),
            child: const Icon(Icons.sort, size: 22),
          ),
        ),
      ],
    );
  }
}
