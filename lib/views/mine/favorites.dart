import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/mixin/batch_select.dart';
import 'package:haka_comic/mixin/pagination.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/router/aware_page_wrapper.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/comics/common_pagination_footer.dart';
import 'package:haka_comic/views/comics/common_tmi_list.dart';
import 'package:haka_comic/views/comics/page_selector.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';

final MiuixVectorIcon _kSelectAllIcon = MiuixIcons.extended.byName(
  'selectAll',
)!;
final MiuixVectorIcon _kInvertIcon = MiuixIcons.extended.byName('replace')!;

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

  Future<void> _showSortSheet() async {
    final selected = await showMiuixActionSheet<ComicSortType>(
      context: context,
      title: '排序',
      selected: _sortType,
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
    if (selected != null) _onSortChange(selected);
  }

  @override
  Widget build(BuildContext context) {
    return RouteAwarePageWrapper(
      builder: (context, completed) {
        final data = _handler.state.data;
        final comics = data?.comics.docs ?? [];
        final selecting = isSelecting;

        return MiuixPageScaffold(
          title: selecting ? '已选 ${selectedCids.length} 项' : '收藏漫画',
          automaticallyImplyLeading: !selecting,
          leadingOverride: selecting
              ? MiuixGlassIconButton(
                  onPressed: exitSelectionMode,
                  tooltip: '退出选择',
                  semanticLabel: '退出选择',
                  child: MiuixIcon(vector: AppIcons.close, size: 24),
                )
              : null,
          actions: selecting
              ? [
                  MiuixTopBarAction(
                    icon: _kSelectAllIcon,
                    tooltip: '全选',
                    semanticLabel: '全选',
                    onPressed: () => selectAll(comics),
                  ),
                  MiuixTopBarAction(
                    icon: _kInvertIcon,
                    tooltip: '反选',
                    semanticLabel: '反选',
                    onPressed: () => invertSelection(comics),
                  ),
                ]
              : [
                  MiuixTopBarAction(
                    icon: AppIcons.sort,
                    tooltip: '排序',
                    semanticLabel: '排序',
                    onPressed: _showSortSheet,
                  ),
                ],
          content: (context, padding) {
            final state = _handler.state;
            final listPadding = EdgeInsets.fromLTRB(
              padding.left + HkLayout.pageHorizontal,
              padding.top + 8,
              padding.right + HkLayout.pageHorizontal,
              padding.bottom + 24,
            );
            return Center(
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 840),
                child: Stack(
                  children: [
                    Positioned.fill(
                      child: switch (state) {
                        RequestState(:final data) when data != null =>
                          data.comics.docs.isEmpty &&
                                  !state.loading &&
                                  !selecting
                              ? ListView(
                                  padding: listPadding,
                                  children: [
                                    SizedBox(
                                      height: 300,
                                      child: MiuixStatusView(
                                        message: '还没有收藏漫画',
                                        icon: AppIcons.favorites,
                                      ),
                                    ),
                                  ],
                                )
                              : CommonTMIList(
                                  safeArea: false,
                                  padding: listPadding,
                                  comics: data.comics.docs,
                                  selectedCids: isSelecting
                                      ? selectedCids
                                      : null,
                                  onItemLongPress: (comic) {
                                    if (!isSelecting) {
                                      enterSelectionMode(comic.uid);
                                    }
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
                                  controller: pagination
                                      ? null
                                      : scrollController,
                                  footerBuilder: pagination
                                      ? null
                                      : (context) {
                                          final loading =
                                              _handler.state.loading;
                                          return CommonPaginationFooter(
                                            loading: loading,
                                          );
                                        },
                                ),
                        Error(:final error) => ListView(
                          padding: listPadding,
                          children: [
                            SizedBox(
                              height: 300,
                              child: MiuixStatusView(
                                title: '加载失败',
                                message: error.toString(),
                                icon: AppIcons.favorites,
                                actionLabel: '重新加载',
                                onAction: _handler.refresh,
                              ),
                            ),
                          ],
                        ),
                        _ => ListView(
                          padding: listPadding,
                          children: const [
                            SizedBox(height: 300, child: MiuixLoadingView()),
                          ],
                        ),
                      },
                    ),
                    if (isSelecting && selectedCids.isNotEmpty)
                      Positioned(
                        left: HkLayout.pageHorizontal,
                        right: HkLayout.pageHorizontal,
                        bottom: padding.bottom + 16,
                        child: MiuixPrimaryButton(
                          onPressed: isDownloading
                              ? null
                              : () => batchDownload(comics),
                          isLoading: isDownloading,
                          child: Text('批量下载(${selectedCids.length})'),
                        ),
                      ),
                  ],
                ),
              ),
            );
          },
        );
      },
    );
  }
}
